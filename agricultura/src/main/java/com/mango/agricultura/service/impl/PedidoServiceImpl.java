package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.PedidoProperties;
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
import com.mango.agricultura.service.payment.ContextoPeticion;
import com.mango.agricultura.service.payment.PagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Ciclo de vida del pedido.
 *
 * Reglas:
 *  - El cliente siempre sale del JWT; solo ADMIN puede indicar otro cliente.
 *  - N9: máximo de pedidos PENDIENTES por cliente; la reserva por QR es corta.
 *  - N10: modo de entrega, dirección, costo de envío y comprobante (boleta o
 *    factura) se validan en el servidor.
 *  - N11: líneas repetidas se fusionan y los productos se bloquean en orden
 *    ascendente de id para evitar interbloqueos.
 *  - subtotal = Σ(precio × cantidad), IGV = subtotal × tasa,
 *    total = subtotal + IGV + costoEnvio.
 *  - Al cancelar se devuelve el stock UNA sola vez y se reembolsa/regulariza
 *    el pago activo (BR-P17, N6).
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

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("El pedido debe contener al menos un producto químico",
                    HttpStatus.BAD_REQUEST, "PEDIDO_VACIO");
        }

        // N9: tope de pedidos PENDIENTES por cliente.
        long pendientes = pedidoRepository.countByClienteIdAndEstadoPedidoIgnoreCase(
                cliente.getId(), "PENDIENTE");
        if (pendientes >= pedidoProperties.getMaxPendientesPorCliente()) {
            throw new BusinessException(
                    "Alcanzaste el máximo de " + pedidoProperties.getMaxPendientesPorCliente()
                            + " pedidos pendientes. Paga o cancela uno antes de crear otro.",
                    HttpStatus.CONFLICT, "LIMITE_PEDIDOS_PENDIENTES");
        }

        // N10: validar datos de entrega y comprobante antes de tocar stock.
        DatosEntrega datos = validarEntregaYComprobante(request);

        // N11: fusionar líneas repetidas (mismo producto + presentación) y
        // ordenar por productoId para bloquear filas siempre en el mismo orden.
        List<PedidoRequestDto.ItemPedidoRequestDto> items = fusionarYOrdenar(request.getItems());

        List<DetallePedido> detalles = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        LocalDateTime ahora = LocalDateTime.now();

        Pedido pedido = Pedido.builder()
                .cliente(cliente)
                .estadoPedido("PENDIENTE")
                .subtotal(BigDecimal.ZERO)
                .igv(BigDecimal.ZERO)
                .total(BigDecimal.ZERO)
                .detalles(detalles)
                .expiraEn(ahora.plusHours(pedidoProperties.getExpiracionHoras()))
                .modoEntrega(datos.modoEntrega())
                .direccionEntrega(datos.direccionEntrega())
                .costoEnvio(datos.costoEnvio())
                .tipoComprobante(datos.tipoComprobante())
                .documentoReceptor(datos.documentoReceptor())
                .razonSocial(datos.razonSocial())
                .stockDevuelto(false)
                .build();

        for (PedidoRequestDto.ItemPedidoRequestDto item : items) {
            // H19: el producto se bloquea ANTES de calcular precio o stock; así
            // la entidad gestionada no queda desactualizada frente a otra venta
            // concurrente (StockService vuelve a bloquear la misma fila en la
            // misma transacción sin coste adicional).
            ProductoQuimico producto = productoRepository.findByIdForUpdate(item.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto químico",
                            item.getProductoId()));

            ProductoPresentacion presentacion = resolverPresentacion(producto,
                    item.getPresentacionId());

            // Stock en unidad base: cantidad (presentaciones) × factor.
            BigDecimal factor = stockService.descontar(producto.getId(), item.getCantidad(),
                    presentacion.getFactorBase());
            BigDecimal cantidadBase = stockService.cantidadBase(item.getCantidad(), factor);

            // H01: el precio SIEMPRE sale de la presentación elegida. No existe
            // fallback al precio heredado del producto.
            BigDecimal precioUnitario = presentacion.getPrecio().setScale(ESCALA, RoundingMode.HALF_UP);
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
                    .presentacionSnapshot(presentacion.getNombre())
                    .unidadesPorPresentacion(cantidadBase.divide(
                            BigDecimal.valueOf(item.getCantidad()), ESCALA_STOCK, RoundingMode.HALF_UP))
                    .build());

            subtotal = subtotal.add(lineaSubtotal);
        }

        BigDecimal subtotalFinal = subtotal.setScale(ESCALA, RoundingMode.HALF_UP);
        BigDecimal igv = subtotalFinal.multiply(pedidoProperties.getIgv())
                .setScale(ESCALA, RoundingMode.HALF_UP);
        BigDecimal total = subtotalFinal.add(igv).add(datos.costoEnvio())
                .setScale(ESCALA, RoundingMode.HALF_UP);

        pedido.setSubtotal(subtotalFinal);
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
     * Un CLIENTE solo puede cancelar su propio pedido en estado PENDIENTE
     * (y no si tiene una transferencia en verificación, N6); cualquier otra
     * transición es exclusiva de ADMIN.
     */
    @Override
    @Transactional
    public PedidoDto cambiarEstado(Integer id, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", id));
        validarPropietario(pedido);

        String estadoNormalizado = nuevoEstado == null ? "" : nuevoEstado.trim().toUpperCase(Locale.ROOT);
        String actual = pedido.getEstadoPedido().toUpperCase(Locale.ROOT);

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

        // N6: el cliente no puede cancelar mientras su transferencia espera
        // revisión humana. Un ADMIN sí puede, y el pago queda registrado como
        // rechazado para devolución (ver reembolsarPorCancelacion).
        if (cancelacionPropia && "CANCELADO".equals(estadoNormalizado)
                && pagoService.tienePagoEnVerificacion(pedido.getId())) {
            throw new BusinessException(
                    "No puedes cancelar el pedido: tienes una transferencia en verificación. "
                            + "Espera la revisión del pago o contacta con soporte.",
                    HttpStatus.CONFLICT, "PAGO_EN_VERIFICACION");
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
            cancelarPedido(pedido, contexto());
        }

        pedido.setEstadoPedido(estadoNormalizado);
        return pedidoMapper.toDto(pedidoRepository.save(pedido));
    }

    /**
     * N1: cancelación por sistema (job de expiración). Sin control de
     * propietario y en su propia transacción para que un fallo aislado no
     * marque como rollback-only el lote completo.
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PedidoDto cancelarPorSistema(Integer id) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(id).orElse(null);
        if (pedido == null || !"PENDIENTE".equalsIgnoreCase(pedido.getEstadoPedido())) {
            return null;
        }
        if (pedido.isStockDevuelto()) {
            return null;
        }
        LocalDateTime ahora = LocalDateTime.now();
        if (pedido.getExpiraEn() == null || pedido.getExpiraEn().isAfter(ahora)) {
            return null;
        }
        // N2: nunca cancelar automáticamente un pedido con transferencia en
        // verificación (el cliente ya pagó y espera conciliación humana).
        if (pagoService.tienePagoEnVerificacion(id)) {
            return null;
        }

        cancelarPedido(pedido, ContextoPeticion.sistema());
        pedido.setEstadoPedido("CANCELADO");
        return pedidoMapper.toDto(pedidoRepository.save(pedido));
    }

    private void cancelarPedido(Pedido pedido, ContextoPeticion contexto) {
        devolverStockUnaVez(pedido);
        pagoService.reembolsarPorCancelacion(pedido, contexto);
        pedido.setCanceladoEn(LocalDateTime.now());
        publicarCancelacion(pedido);
    }

    // ------------------------------------------------------------------
    // Reglas internas
    // ------------------------------------------------------------------

    /** N10: valida modo de entrega, dirección y comprobante. */
    private DatosEntrega validarEntregaYComprobante(PedidoRequestDto request) {
        String modo = request.getModoEntrega() == null ? ""
                : request.getModoEntrega().trim().toUpperCase(Locale.ROOT);
        if (!"RECOJO".equals(modo) && !"ENVIO".equals(modo)) {
            throw new BusinessException(
                    "El modo de entrega es obligatorio: RECOJO o ENVIO.",
                    HttpStatus.BAD_REQUEST, "DATOS_ENTREGA_INVALIDOS");
        }

        String direccion = null;
        BigDecimal costoEnvio = BigDecimal.ZERO.setScale(ESCALA, RoundingMode.HALF_UP);
        if ("ENVIO".equals(modo)) {
            if (!StringUtils.hasText(request.getDireccionEntrega())) {
                throw new BusinessException(
                        "La dirección de entrega es obligatoria cuando el modo es ENVIO.",
                        HttpStatus.BAD_REQUEST, "DATOS_ENTREGA_INVALIDOS");
            }
            direccion = request.getDireccionEntrega().trim();
            if (direccion.length() > 255) {
                throw new BusinessException("La dirección de entrega no puede superar 255 caracteres.",
                        HttpStatus.BAD_REQUEST, "DATOS_ENTREGA_INVALIDOS");
            }
            BigDecimal configurado = pedidoProperties.getCostoEnvio() != null
                    ? pedidoProperties.getCostoEnvio() : BigDecimal.ZERO;
            costoEnvio = configurado.max(BigDecimal.ZERO).setScale(ESCALA, RoundingMode.HALF_UP);
        }

        String tipo = request.getTipoComprobante() == null ? ""
                : request.getTipoComprobante().trim().toUpperCase(Locale.ROOT);
        String documento = request.getDocumentoReceptor() == null
                ? "" : request.getDocumentoReceptor().trim();
        String razonSocial = null;

        if ("BOLETA".equals(tipo)) {
            if (!documento.matches("\\d{8}")) {
                throw new BusinessException(
                        "La boleta requiere un DNI de 8 dígitos en documentoReceptor.",
                        HttpStatus.BAD_REQUEST, "COMPROBANTE_INVALIDO");
            }
        } else if ("FACTURA".equals(tipo)) {
            if (!documento.matches("\\d{11}")) {
                throw new BusinessException(
                        "La factura requiere un RUC de 11 dígitos en documentoReceptor.",
                        HttpStatus.BAD_REQUEST, "COMPROBANTE_INVALIDO");
            }
            if (!StringUtils.hasText(request.getRazonSocial())) {
                throw new BusinessException(
                        "La factura requiere la razón social del receptor.",
                        HttpStatus.BAD_REQUEST, "COMPROBANTE_INVALIDO");
            }
            razonSocial = request.getRazonSocial().trim();
            if (razonSocial.length() > 200) {
                throw new BusinessException(
                        "La razón social no puede superar 200 caracteres.",
                        HttpStatus.BAD_REQUEST, "COMPROBANTE_INVALIDO");
            }
        } else {
            throw new BusinessException(
                    "El tipo de comprobante es obligatorio: BOLETA o FACTURA.",
                    HttpStatus.BAD_REQUEST, "COMPROBANTE_INVALIDO");
        }

        return new DatosEntrega(modo, direccion, costoEnvio, tipo, documento, razonSocial);
    }

    /**
     * N11: fusiona líneas con el mismo (productoId, presentacionId) sumando
     * cantidades y ordena por productoId para un orden de bloqueo estable.
     */
    private List<PedidoRequestDto.ItemPedidoRequestDto> fusionarYOrdenar(
            List<PedidoRequestDto.ItemPedidoRequestDto> items) {

        Map<String, PedidoRequestDto.ItemPedidoRequestDto> fusionados = new LinkedHashMap<>();
        for (PedidoRequestDto.ItemPedidoRequestDto item : items) {
            if (item == null || item.getProductoId() == null) {
                throw new BusinessException("Cada línea debe indicar el producto.",
                        HttpStatus.BAD_REQUEST, "ITEM_INVALIDO");
            }
            if (item.getCantidad() == null || item.getCantidad() <= 0) {
                throw new BusinessException("La cantidad debe ser mayor a cero",
                        HttpStatus.BAD_REQUEST, "CANTIDAD_INVALIDA");
            }
            if (item.getPresentacionId() == null) {
                throw new BusinessException(
                        "Cada línea debe indicar la presentación del producto.",
                        HttpStatus.BAD_REQUEST, "PRESENTACION_INVALIDA");
            }
            // H01: solo se fusiona dentro de la MISMA presentación; nunca se
            // agrupa una línea "sin presentación" con otra.
            String clave = item.getProductoId() + ":" + item.getPresentacionId();
            fusionados.merge(clave,
                    new PedidoRequestDto.ItemPedidoRequestDto(item.getProductoId(),
                            item.getCantidad(), item.getPresentacionId()),
                    (a, b) -> new PedidoRequestDto.ItemPedidoRequestDto(
                            a.getProductoId(),
                            Math.addExact(a.getCantidad(), b.getCantidad()),
                            a.getPresentacionId()));
        }

        List<PedidoRequestDto.ItemPedidoRequestDto> resultado = new ArrayList<>(fusionados.values());
        resultado.sort(Comparator
                .comparing(PedidoRequestDto.ItemPedidoRequestDto::getProductoId)
                .thenComparing(PedidoRequestDto.ItemPedidoRequestDto::getPresentacionId));
        return resultado;
    }

    private record DatosEntrega(
            String modoEntrega,
            String direccionEntrega,
            BigDecimal costoEnvio,
            String tipoComprobante,
            String documentoReceptor,
            String razonSocial) {
    }

    /** Valida que la presentación (obligatoria) pertenezca al producto y esté activa. */
    private ProductoPresentacion resolverPresentacion(ProductoQuimico producto,
                                                      Integer presentacionId) {
        if (presentacionId == null) {
            // H01: sin presentación no hay precio válido.
            throw new BusinessException(
                    "Debes elegir una presentación del producto '" + producto.getNombre() + "'.",
                    HttpStatus.BAD_REQUEST, "PRESENTACION_INVALIDA");
        }
        if (producto.getPresentaciones() == null || producto.getPresentaciones().isEmpty()) {
            throw new BusinessException(
                    "El producto '" + producto.getNombre() + "' no tiene presentaciones registradas.",
                    HttpStatus.BAD_REQUEST, "PRESENTACION_INVALIDA");
        }
        return producto.getPresentaciones().stream()
                .filter(p -> presentacionId.equals(p.getId())
                        && !Boolean.FALSE.equals(p.getActivo()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "La presentación seleccionada no está disponible para '"
                                + producto.getNombre() + "'.",
                        HttpStatus.BAD_REQUEST, "PRESENTACION_INVALIDA"));
    }

    /** BR-P20 / BR-P17: devolución idempotente con la fila del pedido bloqueada. */
    private void devolverStockUnaVez(Pedido pedido) {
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
        // H08: no se hace JOIN FETCH de dos bolsas (detalles + pagos) en una
        // sola consulta; la colección de pagos se resuelve de forma diferida
        // dentro de la misma transacción al mapear el DTO.
        return pedidoRepository.findByIdConDetalles(id)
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
    public static ContextoPeticion contexto() {
        com.mango.agricultura.security.UsuarioPrincipal principal =
                SecurityUtils.getUsuarioActual();
        return new ContextoPeticion(
                principal != null ? principal.getId() : null,
                principal != null ? principal.getRol() : "SISTEMA",
                null, null);
    }
}
