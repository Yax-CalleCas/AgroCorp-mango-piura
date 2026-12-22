package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.BloqueoCuentaDto;
import com.mango.agricultura.dto.CrearUsuarioRequestDto;
import com.mango.agricultura.dto.DashboardDto;
import com.mango.agricultura.dto.UsuarioAdminDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.CalificacionRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Operaciones administrativas sobre usuarios y métricas del negocio.
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    /** Umbral a partir del cual se considera stock bajo en el dashboard. */
    private static final BigDecimal STOCK_BAJO = new BigDecimal("10");

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoQuimicoRepository productoRepository;
    private final CalificacionRepository calificacionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioAdminDto> listarUsuarios(String rol, Boolean activo) {
        String rolFiltro = StringUtils.hasText(rol) ? rol.trim().toUpperCase() : null;
        return usuarioRepository.buscarParaAdmin(rolFiltro, activo).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public UsuarioAdminDto crearUsuario(CrearUsuarioRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Ya existe un usuario con el correo " + email,
                    HttpStatus.CONFLICT, "EMAIL_DUPLICADO");
        }

        Rol rol = rolRepository.findByNombreIgnoreCase(request.getRol().trim())
                .orElseThrow(() -> new BusinessException("El rol " + request.getRol() + " no existe",
                        HttpStatus.BAD_REQUEST, "ROL_INEXISTENTE"));

        String telefono = StringUtils.hasText(request.getTelefono())
                ? request.getTelefono().trim()
                : null;

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .telefono(telefono)
                .activo(request.getActivo() == null || request.getActivo())
                .rol(rol)
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build();

        return toDto(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioAdminDto cambiarRol(Integer usuarioId, String nombreRol) {
        if (!StringUtils.hasText(nombreRol)) {
            throw new BusinessException("Debe indicar el rol a asignar",
                    HttpStatus.BAD_REQUEST, "ROL_REQUERIDO");
        }

        Usuario usuario = buscarUsuario(usuarioId);

        // Protección: un admin no puede quitarse a sí mismo el rol ADMIN.
        if (usuarioId.equals(SecurityUtils.getUsuarioId())
                && !"ADMIN".equalsIgnoreCase(nombreRol.trim())) {
            throw new BusinessException("No puede cambiar su propio rol de administrador",
                    HttpStatus.CONFLICT, "AUTO_DEGRADACION");
        }

        Rol rol = rolRepository.findByNombreIgnoreCase(nombreRol.trim())
                .orElseThrow(() -> new BusinessException("El rol " + nombreRol + " no existe",
                        HttpStatus.BAD_REQUEST, "ROL_INEXISTENTE"));

        usuario.setRol(rol);
        return toDto(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioAdminDto cambiarEstado(Integer usuarioId, boolean activo) {
        Usuario usuario = buscarUsuario(usuarioId);

        if (usuarioId.equals(SecurityUtils.getUsuarioId()) && !activo) {
            throw new BusinessException("No puede desactivar su propia cuenta",
                    HttpStatus.CONFLICT, "AUTO_DESACTIVACION");
        }

        usuario.setActivo(activo);
        return toDto(usuarioRepository.save(usuario));
    }

    /**
     * BR-P23: las ventas solo suman pedidos con pago COMPLETADO (o
     * REEMBOLSADO por cancelación posterior) y estado PAGADO..ENTREGADO.
     * Un PENDIENTE, RECHAZADO, EXPIRADO o CANCELADO nunca suma.
     */
    @Override
    @Transactional(readOnly = true)
    public DashboardDto dashboard() {
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (Object[] fila : pedidoRepository.contarPorEstado()) {
            porEstado.put(String.valueOf(fila[0]), ((Number) fila[1]).longValue());
        }

        BigDecimal ventas = pedidoRepository.sumarVentas();
        Double promedio = calificacionRepository.promedioGeneral();

        return DashboardDto.builder()
                .totalUsuarios(usuarioRepository.count())
                .totalProductos(productoRepository.count())
                .totalPedidos(pedidoRepository.count())
                .pedidosPendientes(pedidoRepository.countByEstadoPedidoIgnoreCase("PENDIENTE"))
                .ventasTotales(ventas != null ? ventas : BigDecimal.ZERO)
                .promedioCalificaciones(promedio != null ? Math.round(promedio * 10.0) / 10.0 : 0.0)
                .pedidosPorEstado(porEstado)
                .productosStockBajo(productoRepository.findByStockLessThanEqual(STOCK_BAJO).size())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public BloqueoCuentaDto estadoBloqueo(Integer usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        return toBloqueo(usuario);
    }

    private Usuario buscarUsuario(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }

    private BloqueoCuentaDto toBloqueo(Usuario usuario) {
        boolean bloqueado = usuario.getBloqueadoHasta() != null
                && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now());

        return BloqueoCuentaDto.builder()
                .usuarioId(usuario.getId())
                .email(usuario.getEmail())
                .nombre(usuario.getNombre())
                .intentosFallidos(usuario.getIntentosFallidos())
                .nivelBloqueo((int) usuario.getNivelBloqueo())
                .bloqueado(bloqueado)
                .bloqueadoHasta(usuario.getBloqueadoHasta())
                .reintentarEnSegundos(bloqueado
                        ? Math.max(1, Duration.between(LocalDateTime.now(),
                                usuario.getBloqueadoHasta()).toSeconds())
                        : null)
                .ultimoLogin(usuario.getUltimoLogin())
                .build();
    }

    private UsuarioAdminDto toDto(Usuario usuario) {
        return UsuarioAdminDto.builder()
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .telefono(usuario.getTelefono())
                .imagenPerfil(usuario.getImagenPerfil())
                .activo(usuario.getActivo())
                .rol(usuario.getRol() != null ? usuario.getRol().getNombre() : null)
                .fechaRegistro(usuario.getFechaRegistro())
                .intentosFallidos(usuario.getIntentosFallidos())
                .nivelBloqueo((int) usuario.getNivelBloqueo())
                .bloqueadoHasta(usuario.getBloqueadoHasta())
                .build();
    }
}
