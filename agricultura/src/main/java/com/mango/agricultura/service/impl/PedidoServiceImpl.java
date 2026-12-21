package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.PedidoProperties;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoRequestDto;
import com.mango.agricultura.dto.PedidoDto;
import com.mango.agricultura.dto.PedidoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.mapper.PedidoMapper;
import com.mango.agricultura.model.DetallePedido;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.model.ProductoPresentacion;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.PedidoService;
import com.mango.agricultura.service.StockService;
import com.mango.agricultura.service.messaging.EventoEnvelope;
import com.mango.agricultura.service.messaging.OutboxService;
import com.mango.agricultura.service.payment.PagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ciclo de vida del pedido.
 *
 * Reglas:
 *  - El cliente siempre sale del JWT; solo ADMIN puede indicar otro cliente.
 *  - El stock se bloquea con PESSIMISTIC_WRITE y se descuenta en unidad base.
 *  - subtotal = Σ(precio × cantidad), IGV = subtotal × tasa, total = subtotal + IGV.
 *  - Al cancelar se devuelve el stock UNA sola vez y se reembolsa el pago
 *    COMPLETADO (BR-P17).
 *  - Un pedido solo pasa a PAGADO si tiene un pago COMPLETADO (BR-P11).
 *  - Un pedido con pago RECHAZADO no puede avanzar de estado (BR-P24).
 */
@Service
@RequiredArgsConstructor
public class PedidoServiceImpl implements PedidoService {

    private static final int ESCALA = 2;
    private static final int ESCALA_STOCK = 3;

    /** BR-P: transiciones permitidas del ciclo de vida. */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            "PENDIENTE", Set.of("PAGADO", "CANCELADO"),
            "PAGADO", Set.of("EN_PROCESO", "CANCELADO"),
            "EN_PROCESO", Set.of("ENVIADO", "CANCELADO"),
            "ENVIADO", Set.of("ENTREGADO"),
            "ENTREGADO", Set.of(),
            "CANCELADO", Set.of());

    private final PedidoRepository pedidoRepository;
    private final ProductoQuimicoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PedidoMapper pedidoMapper;
    private final PedidoProperties pedidoProperties;
    private final StockService stockService;
    private final OutboxService outboxService;
    private final PagoService pagoService;

    @Override
    @Transactional
    public PedidoDto registrar(PedidoRequestDto request) {
        Usuario cliente = resolverCliente(request.getClienteId());

        List<DetallePedido> detalles = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        Pedido pedido = Pedido.builder()
                .cliente(cliente)
                .estadoPedido("PENDIENTE")
                .subtotal(BigDecimal.ZERO)
                .igv(BigDecimal.ZERO)
                .total(BigDecimal.ZERO)
                .detalles(detalles)
                .expiraEn(LocalDateTime.now().plusHours(pedidoProperties.getExpiracionHoras()))
                .stockDevuelto(false)
                .build();

        for (PedidoRequestDto.ItemPedidoRequestDto item : request.getItems()) {
            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new BusinessException("La cantidad debe ser mayor a cero",
                        HttpStatus.BAD_REQUEST, "CANTIDAD_INVALIDA");
            }

            ProductoQuimico producto = productoRepository.findById(item.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto químico",
                            item.getProductoId()));

            ProductoPresentacion presentacion = resolverPresentacion(producto,
                    item.getPresentacionId());

            // Stock en unidad base: cantidad (presentaciones) × factor.
            BigDecimal factor = stockService.descontar(producto.getId(), item.getCantidad(),
                    presentacion != null ? presentacion.getFactorBase() : null);
            BigDecimal cantidadBase = stockService.cantidadBase(item.getCantidad(), factor);

            BigDecimal precioBase = presentacion != null
                    ? presentacion.getPrecio() : producto.getPrecio();
            BigDecimal precioUnitario = precioBase.setScale(ESCALA, RoundingMode.HALF_UP);
            BigDecimal lineaSubtotal = precioUnitario
                    .multiply(BigDecimal.valueOf(item.getCantidad()))
                    .setScale(ESCALA, RoundingMode.HALF_UP);

            detalles.add(DetallePedido.builder()
                    .pedido(pedido)
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .precioUnitario(precioUnitario)
                    .subtotal(lineaSubtotal)
                    .nombreProductoSnapshot(producto.getNombre())
                    .unidadMedidaSnapshot(producto.getUnidadMedida())
                    .presentacionSnapshot(presentacion != null
                            ? presentacion.getNombre() : producto.getPresentacion())
                    .unidadesPorPresentacion(cantidadBase.divide(
                            BigDecimal.valueOf(item.getCantidad()), ESCALA_STOCK, RoundingMode.HALF_UP))
                    .build());

            subtotal = subtotal.add(lineaSubtotal);
        }

        BigDecimal igv = subtotal.multiply(pedidoProperties.getIgv())
                .setScale(ESCALA, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(igv).setScale(ESCALA, RoundingMode.HALF_UP);

        pedido.setSubtotal(subtotal.setScale(ESCALA, RoundingMode.HALF_UP));
        pedido.setIgv(igv);
        pedido.setTotal(total);

        return pedidoMapper.toDto(pedidoRepository.save(pedido));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoDto> listar() {
        Integer usuarioId = requireUsuarioId();

        List<Pedido> pedidos = SecurityUtils.isAdmin()
                ? pedidoRepository.findAllConDetalles()
                : pedidoRepository.findByClienteIdConDetalles(usuarioId);

        return pedidos.stream().map(pedidoMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoDto obtenerPorId(Integer id) {
        Pedido pedido = buscarPedidoConDetalles(id);
        validarPropietario(pedido);
        return pedidoMapper.toDto(pedido);
    }

    /**
     * Cambia el estado del pedido.
     * Un CLIENTE solo puede cancelar su propio pedido en estado PENDIENTE;
     * cualquier otra transición es exclusiva de ADMIN.
     */
    @Override
    @Transactional
    public PedidoDto cambiarEstado(Integer id, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", id));
        validarPropietario(pedido);

        String estadoNormalizado = nuevoEstado == null ? "" : nuevoEstado.trim().toUpperCase();
        String actual = pedido.getEstadoPedido().toUpperCase();

        if (!TRANSICIONES.getOrDefault(actual, Set.of()).contains(estadoNormalizado)) {
            throw new BusinessException("Transición de estado no permitida: " + actual
                    + " -> " + estadoNormalizado, HttpStatus.CONFLICT, "TRANSICION_INVALIDA");
        }

        boolean cancelacionPropia = "CANCELADO".equals(estadoNormalizado)
                && "PENDIENTE".equals(actual)
                && !SecurityUtils.isAdmin();

        if (!SecurityUtils.isAdmin() && !cancelacionPropia) {
            throw new BusinessException("Solo un administrador puede gestionar los estados del pedido",
                    HttpStatus.FORBIDDEN, "SIN_PERMISOS");
        }

        // BR-P11: PAGADO solo con un pago COMPLETADO.
        if ("PAGADO".equals(estadoNormalizado)) {
            validarPagoCompletado(pedido);
        }

        // BR-P24: un pago RECHAZADO no permite avanzar el pedido.
        if (!"CANCELADO".equals(estadoNormalizado) && "PENDIENTE".equals(actual)) {
            validarSinPagoRechazado(pedido);
        }

        if ("CANCELADO".equals(estadoNormalizado)) {
            devolverStockUnaVez(pedido);
            pagoService.reembolsarPorCancelacion(pedido, contexto());
            pedido.setCanceladoEn(LocalDateTime.now());
            publicarCancelacion(pedido);
        }

        pedido.setEstadoPedido(estadoNormalizado);
        return pedidoMapper.toDto(pedidoRepository.save(pedido));
    }

    // ------------------------------------------------------------------
    // Wrappers @Deprecated (sección 11)
    // ------------------------------------------------------------------

    @Override
    @Deprecated(since = "2026-11", forRemoval = false)
    @Transactional
    public PagoDto registrarPago(Integer pedidoId, PagoRequestDto request) {
        return pagoService.crearIntencionLegacy(pedidoId, request);
    }

    @Override
    @Deprecated(since = "2026-11", forRemoval = false)
    @Transactional
    public PagoDto confirmarPago(Integer pedidoId, String codigoOperacion) {
        return pagoService.confirmarLegacy(pedidoId, codigoOperacion);
    }

    // ------------------------------------------------------------------
    // Reglas internas
    // ------------------------------------------------------------------

    /** Valida que la presentación elegida pertenezca al producto y esté activa. */
    private ProductoPresentacion resolverPresentacion(ProductoQuimico producto,
                                                      Integer presentacionId) {
        if (presentacionId == null) {
            return null; // compatibilidad: presentación heredada del producto
        }
        if (producto.getPresentaciones() == null) {
            throw new BusinessException(
                    "El producto '" + producto.getNombre() + "' no tiene presentaciones registradas.",
                    HttpStatus.CONFLICT, "PRESENTACION_INVALIDA");
        }
        return producto.getPresentaciones().stream()
                .filter(p -> presentacionId.equals(p.getId())
                        && !Boolean.FALSE.equals(p.getActivo()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "La presentación seleccionada no está disponible para '"
                                + producto.getNombre() + "'.",
                        HttpStatus.CONFLICT, "PRESENTACION_INVALIDA"));
    }

    /** BR-P20 / BR-P17: devolución idempotente con la fila del pedido bloqueada. */    private void devolverStockUnaVez(Pedido pedido) {
        if (pedido.isStockDevuelto()) {
            return; // ya devuelto: segunda cancelación no duplica inventario
        }
        if (pedido.getDetalles() == null) {
            pedido.setStockDevuelto(true);
            return;
        }
        for (DetallePedido detalle : pedido.getDetalles()) {
            stockService.devolver(detalle.getProducto().getId(), detalle.getCantidad(),
                    detalle.getUnidadesPorPresentacion());
        }
        pedido.setStockDevuelto(true);
    }

    private void validarPagoCompletado(Pedido pedido) {
        boolean completado = pedido.getPagos() != null && pedido.getPagos().stream()
                .anyMatch(p -> "COMPLETADO".equalsIgnoreCase(p.getEstadoPago()));
        if (!completado) {
            throw new BusinessException(
                    "El pedido no puede marcarse PAGADO: no tiene un pago COMPLETADO verificado.",
                    HttpStatus.CONFLICT, "PAGO_NO_COMPLETADO");
        }
    }

    private void validarSinPagoRechazado(Pedido pedido) {
        boolean rechazado = pedido.getPagos() != null && pedido.getPagos().stream()
                .anyMatch(p -> "RECHAZADO".equalsIgnoreCase(p.getEstadoPago()));
        boolean completado = pedido.getPagos() != null && pedido.getPagos().stream()
                .anyMatch(p -> "COMPLETADO".equalsIgnoreCase(p.getEstadoPago()));

        if (rechazado && !completado) {
            throw new BusinessException(
                    "El pedido tiene un pago RECHAZADO: debe regularizarse el pago antes de avanzar.",
                    HttpStatus.CONFLICT, "PAGO_RECHAZADO");
        }
    }

    private void publicarCancelacion(Pedido pedido) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("pedidoId", pedido.getId());
        payload.put("estadoPedido", "CANCELADO");
        payload.put("total", pedido.getTotal());
        outboxService.encolar("PEDIDO", String.valueOf(pedido.getId()),
                EventoEnvelope.Tipo.PEDIDO_CANCELADO, null, payload);
    }

    /** El admin puede crear pedidos a nombre de otro usuario; el cliente solo para sí mismo. */
    private Usuario resolverCliente(Integer clienteIdSolicitado) {
        Integer autenticadoId = requireUsuarioId();

        Integer objetivoId = SecurityUtils.isAdmin() && clienteIdSolicitado != null
                ? clienteIdSolicitado : autenticadoId;

        return usuarioRepository.findById(objetivoId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario cliente", objetivoId));
    }

    private Integer requireUsuarioId() {
        Integer id = SecurityUtils.getUsuarioId();
        if (id == null) {
            throw new BusinessException("No hay un usuario autenticado", HttpStatus.UNAUTHORIZED,
                    "NO_AUTENTICADO");
        }
        return id;
    }

    private Pedido buscarPedidoConDetalles(Integer id) {
        return pedidoRepository.findByIdConPagos(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", id));
    }

    /** Un cliente solo puede operar sobre sus propios pedidos. */
    private void validarPropietario(Pedido pedido) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        Integer autenticadoId = SecurityUtils.getUsuarioId();
        if (autenticadoId == null || !pedido.getCliente().getId().equals(autenticadoId)) {
            throw new BusinessException("No tiene acceso a este pedido", HttpStatus.FORBIDDEN,
                    "SIN_PERMISOS");
        }
    }

    /** Contexto de auditoría del usuario autenticado. */
    public static com.mango.agricultura.service.payment.ContextoPeticion contexto() {
        com.mango.agricultura.security.UsuarioPrincipal principal =
                SecurityUtils.getUsuarioActual();
        return new com.mango.agricultura.service.payment.ContextoPeticion(
                principal != null ? principal.getId() : null,
                principal != null ? principal.getRol() : "SISTEMA",
                null, null);
    }
}
