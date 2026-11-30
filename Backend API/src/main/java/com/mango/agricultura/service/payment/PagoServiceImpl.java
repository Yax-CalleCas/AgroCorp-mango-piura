package com.mango.agricultura.service.payment;

import com.mango.agricultura.config.PagoProperties;
import com.mango.agricultura.dto.AprobarPagoRequestDto;
import com.mango.agricultura.dto.ConfirmarTiendaRequestDto;
import com.mango.agricultura.dto.PagoConfirmarRequestDto;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoIntencionRequestDto;
import com.mango.agricultura.dto.PagoIntencionResponseDto;
import com.mango.agricultura.dto.PagoRequestDto;
import com.mango.agricultura.dto.RechazarPagoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.exception.QrExpiradoException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.mapper.PedidoMapper;
import com.mango.agricultura.model.EstadoPago;
import com.mango.agricultura.model.ModalidadPago;
import com.mango.agricultura.model.MotivoRechazo;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.PagoEvento;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.repository.PagoEventoRepository;
import com.mango.agricultura.repository.PagoRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.qr.QrGeneratorService;
import com.mango.agricultura.service.qr.QrPayloadBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/**
 * Implementación de las reglas de pago BR-P01..BR-P26.
 *
 * Principios:
 *  - El servidor es la única fuente de verdad de montos (BR-P02).
 *  - Un pago solo se COMPLETA con verificación APROBADA (BR-P11/P19).
 *  - El pedido se bloquea con PESSIMISTIC_WRITE antes de decidir (BR-P16).
 *  - Todo cambio de estado deja evento inmutable y outbox (BR-P18/BR-M09).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PagoServiceImpl implements PagoService {

    private static final String MONEDA_PEN = "PEN";
    private static final String ROL_CAJERO = "CAJERO";

    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final PagoEventoRepository eventoRepository;
    private final PedidoMapper pedidoMapper;
    private final PagoValidator pagoValidator;
    private final PaymentVerificationProvider verificationProvider;
    private final QrPayloadBuilder qrPayloadBuilder;
    private final QrGeneratorService qrGenerator;
    private final PagoProperties pagoProperties;
    private final PagoEventoService eventoService;
    private final ContextoPeticionFactory contextoFactory;

    // ==================================================================
    // 1. Intención de pago
    // ==================================================================

    @Override
    @Transactional
    public PagoIntencionResponseDto crearIntencion(Integer pedidoId, PagoIntencionRequestDto request) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));

        validarPropietario(pedido);

        String modalidad = normalizarModalidad(request.getModalidadPago());

        if (!"PENDIENTE".equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new BusinessException(
                    "Solo se puede iniciar el pago de un pedido PENDIENTE. Estado actual: "
                            + pedido.getEstadoPedido(), HttpStatus.CONFLICT, "ORDEN_INVALIDA");
        }

        // BR-P05: si ya existe un pago activo, se reutiliza (idempotencia del
        // endpoint) salvo que el QR haya vencido y se pida regenerar.
        // RECHAZADO y EXPIRADO NO son activos: permiten un intento nuevo.
        Pago activo = pagoRepository.findActivoPorPedido(pedidoId).orElse(null);

        if (activo != null && EstadoPago.COMPLETADO.equalsIgnoreCase(activo.getEstadoPago())) {
            throw new BusinessException("El pedido ya tiene un pago COMPLETADO.",
                    HttpStatus.CONFLICT, "PAGO_YA_COMPLETADO");
        }

        if (activo != null && EstadoPago.EN_VERIFICACION.equalsIgnoreCase(activo.getEstadoPago())) {
            // El comprobante ya fue declarado: no se regenera el QR.
            return construirRespuesta(pedido, activo);
        }

        if (activo != null && EstadoPago.PENDIENTE.equalsIgnoreCase(activo.getEstadoPago())
                && activo.getQrExpiraEn() != null
                && activo.getQrExpiraEn().isAfter(LocalDateTime.now())
                && modalidad.equals(activo.getMetodoPago())) {
            return construirRespuesta(pedido, activo);
        }

        // Regenerar invalida el token anterior (un solo uso, BR-P07).
        // Si el pago previo ya es RECHAZADO o EXPIRADO no hay nada que expirar:
        // se conserva como historial y se crea un intento nuevo.
        if (activo != null && EstadoPago.PENDIENTE.equalsIgnoreCase(activo.getEstadoPago())) {
            expirarAnterior(activo);
        }

        Pago pago = crearPago(pedido, modalidad, request.getProveedor());
        pagoRepository.save(pago);

        pedido.setModalidadPago(modalidad);
        if (ModalidadPago.PAGO_EN_TIENDA.equals(modalidad)) {
            // BR-P12: el pedido sigue PENDIENTE; no se marca pagado.
            pago.setProveedor("CAJA");
            pago.setEstadoPago(EstadoPago.PENDIENTE);
            pagoRepository.save(pago);
        }
        pedidoRepository.save(pedido);

        eventoService.registrar(pago, null, EstadoPago.PENDIENTE, pago.getMontoEsperado(),
                "INTENCION_CREADA", contextoFactory.actual());

        log.info("Intención de pago {} creada para pedido {} ({}), monto {} {}",
                pago.getId(), pedido.getId(), modalidad,
                pago.getMontoEsperado(), pago.getMoneda());

        return construirRespuesta(pedido, pago);
    }

    private Pago crearPago(Pedido pedido, String modalidad, String proveedor) {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime expira = ahora.plusMinutes(pagoProperties.getQr().getExpiracionMinutos());
        String referencia = generarReferencia();
        String token = UUID.randomUUID().toString().replace("-", "");

        Pago pago = Pago.builder()
                .pedido(pedido)
                .metodoPago(modalidad)
                .proveedor(normalizarProveedor(modalidad, proveedor))
                .monto(pedido.getTotal())
                .montoEsperado(pedido.getTotal())
                .moneda(MONEDA_PEN)
                .estadoPago(EstadoPago.PENDIENTE)
                .referenciaQr(referencia)
                .qrTokenHash(hash(token))
                .qrExpiraEn(expira)
                .build();

        // El payload se calcula con la entidad ya rellenada.
        pago.setQrPayload(qrPayloadBuilder.construir(pedido, pago));
        return pago;
    }

    // ==================================================================
    // 2. Declaración del cliente
    // ==================================================================

    /**
     * El cliente declara que ya transfirió.
     *
     * noRollbackFor es imprescindible: cuando el pago se rechaza se lanza una
     * excepción para responder 409, pero el estado RECHAZADO y su evento DEBEN
     * persistir (BR-P13/P18). Sin esto, Spring haría rollback y el pago quedaría
     * PENDIENTE, permitiendo reintentos sobre un estado inconsistente.
     */
    @Override
    @Transactional(noRollbackFor = PagoRechazadoException.class)
    public PagoDto confirmarDeclaracion(Integer pedidoId, PagoConfirmarRequestDto request) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));

        validarPropietario(pedido);

        Pago pago = pagoRepository.findActivoPorPedidoForUpdate(pedidoId)
                .orElseThrow(() -> new BusinessException(
                        "El pedido no tiene una intención de pago vigente. Genera el QR primero.",
                        HttpStatus.CONFLICT, "SIN_INTENCION"));

        if (ModalidadPago.PAGO_EN_TIENDA.equals(pago.getMetodoPago())) {
            throw new BusinessException(
                    "Este pedido se paga en tienda: no requiere declaración de transferencia.",
                    HttpStatus.CONFLICT, "MODALIDAD_INVALIDA");
        }

        // Regla única: valida pedido, moneda, monto exacto, referencia y QR.
        // Si alguna comprobación falla, el pago debe quedar RECHAZADO y la
        // excepción (sin rollback) responde 409 conservando ese estado.
        try {
            pagoValidator.validarDeclaracion(pedido, pago, request.getReferenciaQr(),
                    request.getMontoDeclarado(), MONEDA_PEN, request.getCodigoOperacion());
        } catch (PagoRechazadoException ex) {
            registrarRechazo(pago, pago.getEstadoPago(), ex.getMotivo(), ex.getMessage(),
                    request.getMontoDeclarado());
            throw ex;
        }

        // Idempotencia: si el mismo código ya está en este pago, se devuelve sin duplicar.
        if (request.getCodigoOperacion() != null
                && request.getCodigoOperacion().equalsIgnoreCase(pago.getCodigoOperacion())
                && EstadoPago.EN_VERIFICACION.equalsIgnoreCase(pago.getEstadoPago())) {
            return pedidoMapper.toDto(pago, eventos(pago.getId()));
        }

        pago.setMontoRecibido(request.getMontoDeclarado());
        pago.setCodigoOperacion(request.getCodigoOperacion());

        // BR-P19: fail-closed. El proveedor manual devuelve PENDIENTE y el pago
        // queda EN_VERIFICACION; solo un APROBADO explícito lo completa.
        ResultadoVerificacion resultado = verificationProvider.verificar(
                new SolicitudVerificacion(pago.getId(), pedido.getId(), pago.getReferenciaQr(),
                        pago.getCodigoOperacion(), pago.getMontoEsperado(),
                        pago.getMontoRecibido(), pago.getMoneda(), pago.getProveedor()));

        String anterior = pago.getEstadoPago();

        if (resultado.estado() == ResultadoVerificacion.Estado.RECHAZADO) {
            registrarRechazo(pago, anterior, resultado.motivo(), resultado.mensaje(),
                    request.getMontoDeclarado());
            throw new PagoRechazadoException(resultado.motivo(), resultado.mensaje(),
                    pedido.getTotal(), request.getMontoDeclarado(), pago.getMoneda(), pedido.getId());
        }

        if (resultado.estado() == ResultadoVerificacion.Estado.APROBADO) {
            completarPago(pedido, pago, resultado, "VERIFICACION_PROVEEDOR");
            return pedidoMapper.toDto(pago, eventos(pago.getId()));
        }

        // PENDIENTE → EN_VERIFICACION, el pedido NO cambia de estado.
        pago.setEstadoPago(EstadoPago.EN_VERIFICACION);
        pago.setObservacion(resultado.mensaje());
        pagoRepository.save(pago);

        eventoService.registrar(pago, anterior, EstadoPago.EN_VERIFICACION,
                pago.getMontoRecibido(), "COMPROBANTE_DECLARADO", contextoFactory.actual());

        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    // ==================================================================
    // 3. Consulta y QR
    // ==================================================================

    @Override
    @Transactional(readOnly = true)
    public PagoDto obtenerEstado(Integer pedidoId) {
        Pedido pedido = pedidoRepository.findByIdConPagos(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));
        validarPropietario(pedido);

        Pago pago = pagoRepository.findActivoPorPedido(pedidoId)
                .or(() -> pagoRepository.findFirstByPedidoIdOrderByIdDesc(pedidoId))
                .orElseThrow(() -> new ResourceNotFoundException("Pago del pedido", pedidoId));

        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerQrPng(Integer pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));
        validarPropietario(pedido);

        Pago pago = pagoRepository.findActivoPorPedido(pedidoId)
                .orElseThrow(() -> new BusinessException(
                        "El pedido no tiene una intención de pago vigente.",
                        HttpStatus.NOT_FOUND, "SIN_INTENCION"));

        if (!EstadoPago.PENDIENTE.equalsIgnoreCase(pago.getEstadoPago())) {
            throw new BusinessException("El QR solo está disponible para un pago PENDIENTE.",
                    HttpStatus.CONFLICT, "ESTADO_PAGO_INVALIDO");
        }

        if (pago.getQrExpiraEn() == null || !pago.getQrExpiraEn().isAfter(LocalDateTime.now())) {
            throw new QrExpiradoException("El QR expiró. Regenera uno nuevo para continuar.");
        }

        return qrGenerator.generarPng(pago.getQrPayload());
    }

    // ==================================================================
    // 4. Conciliación administrativa
    // ==================================================================

    @Override
    @Transactional
    public PagoDto aprobar(Integer pagoId, AprobarPagoRequestDto request) {
        requireRolAdminOCajero();

        Pago pago = pagoRepository.findByIdForUpdate(pagoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago", pagoId));
        Pedido pedido = pedidoRepository.findByIdForUpdate(pago.getPedido().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pago.getPedido().getId()));

        requirePropietarioPago(pedido);

        String codigo = StringUtils.hasText(request.getCodigoOperacion())
                ? request.getCodigoOperacion().trim() : pago.getCodigoOperacion();

        pagoValidator.validarAprobacion(pedido, pago, request.getMontoRecibido(), codigo);

        pago.setMontoRecibido(request.getMontoRecibido());
        pago.setCodigoOperacion(codigo);
        if (StringUtils.hasText(request.getObservacion())) {
            pago.setObservacion(truncar(request.getObservacion(), 255));
        }

        ResultadoVerificacion resultado = ResultadoVerificacion.aprobado(
                codigo, request.getMontoRecibido(), pago.getMoneda(), "CONCILIACION_MANUAL");

        completarPago(pedido, pago, resultado, "APROBACION_ADMIN");
        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    @Override
    @Transactional
    public PagoDto rechazar(Integer pagoId, RechazarPagoRequestDto request) {
        requireRolAdminOCajero();

        Pago pago = pagoRepository.findByIdForUpdate(pagoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago", pagoId));
        Pedido pedido = pago.getPedido();

        if (EstadoPago.COMPLETADO.equalsIgnoreCase(pago.getEstadoPago())) {
            throw new BusinessException(
                    "Un pago COMPLETADO no se rechaza: debe cancelarse el pedido para reembolsar.",
                    HttpStatus.CONFLICT, "PAGO_COMPLETADO");
        }
        if (!EstadoPago.EN_VERIFICACION.equalsIgnoreCase(pago.getEstadoPago())
                && !EstadoPago.PENDIENTE.equalsIgnoreCase(pago.getEstadoPago())) {
            throw new BusinessException("El pago ya está en estado terminal: " + pago.getEstadoPago(),
                    HttpStatus.CONFLICT, "ESTADO_PAGO_INVALIDO");
        }

        String motivo = StringUtils.hasText(request.getMotivo())
                ? request.getMotivo().trim().toUpperCase(Locale.ROOT)
                : MotivoRechazo.NO_VERIFICABLE;

        String anterior = pago.getEstadoPago();
        pago.setEstadoPago(EstadoPago.RECHAZADO);
        pago.setMotivoRechazo(motivo);
        pago.setObservacion(truncar(request.getObservacion(), 255));
        pago.setVerificadoPor(usuarioActualId());
        pago.setVerificadoEn(LocalDateTime.now());
        pagoRepository.save(pago);

        eventoService.registrar(pago, anterior, EstadoPago.RECHAZADO, pago.getMontoRecibido(),
                motivo, contextoFactory.actual());

        // BR-P26: el rechazo NO reembolsa ni devuelve stock por sí solo.
        // El pedido sigue PENDIENTE y el cliente puede reintentar.
        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    @Override
    @Transactional
    public PagoDto confirmarCobroTienda(Integer pedidoId, ConfirmarTiendaRequestDto request) {
        requireRolAdminOCajero();

        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));

        if (!ModalidadPago.PAGO_EN_TIENDA.equalsIgnoreCase(pedido.getModalidadPago())) {
            throw new BusinessException("El pedido no fue registrado como PAGO_EN_TIENDA.",
                    HttpStatus.CONFLICT, "MODALIDAD_INVALIDA");
        }

        Pago pago = pagoRepository.findActivoPorPedidoForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago del pedido", pedidoId));

        pagoValidator.validarAprobacion(pedido, pago, pedido.getTotal(), null);

        pago.setMontoRecibido(pedido.getTotal());
        pago.setCodigoOperacion("CAJA-" + pedidoId + "-" + System.currentTimeMillis());
        if (StringUtils.hasText(request != null ? request.getObservacion() : null)) {
            pago.setObservacion(truncar(request.getObservacion(), 255));
        }

        completarPago(pedido, pago,
                ResultadoVerificacion.aprobado(pago.getCodigoOperacion(), pedido.getTotal(),
                        MONEDA_PEN, "CAJA"),
                "COBRO_EN_TIENDA");

        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    // ==================================================================
    // 5. Reembolso por cancelación (BR-P17)
    // ==================================================================

    @Override
    @Transactional
    public void reembolsarPorCancelacion(Pedido pedido, ContextoPeticion contexto) {
        Pago pago = pagoRepository.findActivoPorPedidoForUpdate(pedido.getId()).orElse(null);
        if (pago == null) {
            return;
        }
        if (EstadoPago.REEMBOLSADO.equalsIgnoreCase(pago.getEstadoPago())) {
            return; // idempotente
        }
        if (!EstadoPago.COMPLETADO.equalsIgnoreCase(pago.getEstadoPago())) {
            return; // solo se reembolsa lo cobrado
        }

        String anterior = pago.getEstadoPago();
        pago.setEstadoPago(EstadoPago.REEMBOLSADO);
        pago.setVerificadoPor(contexto.actorId());
        pago.setVerificadoEn(LocalDateTime.now());
        pagoRepository.save(pago);

        eventoService.registrar(pago, anterior, EstadoPago.REEMBOLSADO, pago.getMontoRecibido(),
                "CANCELACION_PEDIDO", contexto);
    }

    // ==================================================================
    // 6. Jobs
    // ==================================================================

    @Override
    @Transactional
    public boolean expirarSiCorresponde(Pago pago) {
        if (!EstadoPago.PENDIENTE.equalsIgnoreCase(pago.getEstadoPago())
                && !EstadoPago.EN_VERIFICACION.equalsIgnoreCase(pago.getEstadoPago())) {
            return false;
        }
        if (pago.getQrExpiraEn() != null && pago.getQrExpiraEn().isAfter(LocalDateTime.now())) {
            return false;
        }

        String anterior = pago.getEstadoPago();
        pago.setEstadoPago(EstadoPago.EXPIRADO);
        pago.setMotivoRechazo(MotivoRechazo.QR_EXPIRADO);
        pagoRepository.save(pago);

        eventoService.registrar(pago, anterior, EstadoPago.EXPIRADO, pago.getMontoEsperado(),
                MotivoRechazo.QR_EXPIRADO, ContextoPeticion.sistema());
        return true;
    }

    // ==================================================================
    // 7. Webhook (idempotente por transactionId)
    // ==================================================================

    @Override
    @Transactional(noRollbackFor = PagoRechazadoException.class)
    public PagoDto confirmarDesdeWebhook(String referenciaQr, String transactionId,
                                         BigDecimal monto, String moneda) {
        Pago pago = pagoRepository.findByReferenciaQr(referenciaQr)
                .orElseThrow(() -> new ResourceNotFoundException("Pago con referencia", 0));

        // Idempotencia: si el transactionId ya está registrado en otro pago, no
        // se duplica el efecto.
        pagoRepository.findByCodigoOperacionIgnoreCase(transactionId)
                .filter(otro -> !otro.getId().equals(pago.getId()))
                .ifPresent(otro -> {
                    throw new PagoRechazadoException(MotivoRechazo.CODIGO_DUPLICADO,
                            "El transactionId ya fue procesado.", pago.getMontoEsperado(),
                            monto, MONEDA_PEN, pago.getPedido().getId());
                });

        if (EstadoPago.COMPLETADO.equalsIgnoreCase(pago.getEstadoPago())) {
            return pedidoMapper.toDto(pago, eventos(pago.getId()));
        }

        Pedido pedido = pedidoRepository.findByIdForUpdate(pago.getPedido().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pago.getPedido().getId()));

        if (monto == null || monto.compareTo(pedido.getTotal()) != 0) {
            throw new PagoRechazadoException(MotivoRechazo.MONTO_NO_COINCIDE,
                    "El monto del webhook no coincide con el total del pedido.",
                    pedido.getTotal(), monto, MONEDA_PEN, pedido.getId());
        }
        if (moneda != null && !MONEDA_PEN.equalsIgnoreCase(moneda)) {
            throw new PagoRechazadoException(MotivoRechazo.MONEDA_INVALIDA,
                    "Solo se aceptan pagos en PEN.", pedido.getTotal(), monto, moneda, pedido.getId());
        }

        pago.setMontoRecibido(monto);
        pago.setCodigoOperacion(transactionId);

        completarPago(pedido, pago,
                ResultadoVerificacion.aprobado(transactionId, monto, MONEDA_PEN, transactionId),
                "WEBHOOK_BANCO");

        return pedidoMapper.toDto(pago, eventos(pago.getId()));
    }

    // ==================================================================
    // 8. Wrappers @Deprecated
    // ==================================================================

    @Override
    @Deprecated(since = "2026-11", forRemoval = false)
    @Transactional
    public PagoDto crearIntencionLegacy(Integer pedidoId, PagoRequestDto request) {
        // Un ADMIN puede registrar el pago a nombre del cliente; un CLIENTE solo el suyo.
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));
        validarPropietario(pedido);

        PagoIntencionRequestDto nuevo = PagoIntencionRequestDto.builder()
                .modalidadPago(traducirMetodoLegacy(request.getMetodoPago()))
                .build();

        PagoIntencionResponseDto respuesta = crearIntencion(pedidoId, nuevo);
        return pedidoMapper.toDto(pagoRepository.findById(respuesta.getPagoId()).orElseThrow());
    }

    @Override
    @Deprecated(since = "2026-11", forRemoval = false)
    @Transactional
    public PagoDto confirmarLegacy(Integer pedidoId, String codigoOperacion) {
        requireRolAdminOCajero();

        Pago pago = pagoRepository.findActivoPorPedidoForUpdate(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pago del pedido", pedidoId));

        AprobarPagoRequestDto request = AprobarPagoRequestDto.builder()
                .codigoOperacion(codigoOperacion != null ? codigoOperacion : pago.getCodigoOperacion())
                .montoRecibido(pago.getMontoEsperado())
                .build();

        return aprobar(pago.getId(), request);
    }

    private String traducirMetodoLegacy(String metodo) {
        if (metodo == null) {
            throw new BusinessException("El método de pago es obligatorio",
                    HttpStatus.BAD_REQUEST, "MODALIDAD_INVALIDA");
        }
        return switch (metodo.trim().toUpperCase(Locale.ROOT)) {
            case "PAGO_EFECTIVO", "EFECTIVO", "PAGO_EN_TIENDA" -> ModalidadPago.PAGO_EN_TIENDA;
            case "YAPE", "PLIN", "TRANSFERENCIA", "TARJETA", "TRANSFERENCIA_QR" ->
                    ModalidadPago.TRANSFERENCIA_QR;
            default -> throw new BusinessException(
                    "Método de pago no admitido. Usa TRANSFERENCIA_QR o PAGO_EN_TIENDA.",
                    HttpStatus.BAD_REQUEST, "MODALIDAD_INVALIDA");
        };
    }

    // ==================================================================
    // Internos
    // ==================================================================

    /** BR-P11: único punto que marca PAGADO, y solo con evidencia APROBADA. */
    private void completarPago(Pedido pedido, Pago pago, ResultadoVerificacion resultado,
                               String motivo) {
        String anterior = pago.getEstadoPago();

        pago.setEstadoPago(EstadoPago.COMPLETADO);
        pago.setMontoRecibido(resultado.montoRecibido() != null
                ? resultado.montoRecibido() : pago.getMontoRecibido());
        pago.setVerificadoPor(usuarioActualId());
        pago.setVerificadoEn(LocalDateTime.now());
        pago.setMotivoRechazo(null);
        pagoRepository.save(pago);

        pedido.setEstadoPedido("PAGADO");
        pedidoRepository.save(pedido);

        eventoService.registrar(pago, anterior, EstadoPago.COMPLETADO,
                pago.getMontoRecibido(), motivo, contextoFactory.actual());
    }

    private void expirarAnterior(Pago pago) {
        String anterior = pago.getEstadoPago();
        pago.setEstadoPago(EstadoPago.EXPIRADO);
        pago.setMotivoRechazo(MotivoRechazo.QR_EXPIRADO);
        pagoRepository.save(pago);
        eventoService.registrar(pago, anterior, EstadoPago.EXPIRADO, pago.getMontoEsperado(),
                "REGENERACION_QR", contextoFactory.actual());
    }

    /** Marca RECHAZADO y deja el evento; el llamador decide si lanza o no. */
    private void registrarRechazo(Pago pago, String estadoAnterior, String motivo,
                                  String observacion, BigDecimal monto) {
        pago.setEstadoPago(EstadoPago.RECHAZADO);
        pago.setMotivoRechazo(motivo);
        pago.setObservacion(truncar(observacion, 255));
        pagoRepository.save(pago);
        eventoService.registrar(pago, estadoAnterior, EstadoPago.RECHAZADO, monto, motivo,
                contextoFactory.actual());
    }

    private PagoIntencionResponseDto construirRespuesta(Pedido pedido, Pago pago) {
        boolean esTienda = ModalidadPago.PAGO_EN_TIENDA.equalsIgnoreCase(pago.getMetodoPago());

        PagoIntencionResponseDto.PedidoResumenDto resumen =
                PagoIntencionResponseDto.PedidoResumenDto.builder()
                        .id(pedido.getId())
                        .estadoPedido(pedido.getEstadoPedido())
                        .subtotal(pedido.getSubtotal())
                        .igv(pedido.getIgv())
                        .total(pedido.getTotal())
                        .build();

        PagoIntencionResponseDto.PagoIntencionResponseDtoBuilder builder =
                PagoIntencionResponseDto.builder()
                        .pagoId(pago.getId())
                        .modalidadPago(pago.getMetodoPago())
                        .estadoPago(pago.getEstadoPago())
                        .montoEsperado(pago.getMontoEsperado())
                        .moneda(pago.getMoneda())
                        .pedido(resumen);

        if (esTienda) {
            return builder
                    .instrucciones("Acércate a caja para pagar. Tu pedido permanecerá NO PAGADO "
                            + "hasta que el cajero confirme el cobro.")
                    .build();
        }

        String payload = pago.getQrPayload() != null
                ? pago.getQrPayload() : qrPayloadBuilder.construir(pedido, pago);
        String imagen = qrGenerator.generarBase64(payload);

        return builder
                .qr(PagoIntencionResponseDto.QrDto.builder()
                        .imagenBase64(imagen)
                        .payload(payload)
                        .referencia(pago.getReferenciaQr())
                        .expiraEn(pago.getQrExpiraEn())
                        .build())
                .build();
    }

    private String normalizarModalidad(String valor) {
        if (!StringUtils.hasText(valor)) {
            throw new BusinessException("La modalidad de pago es obligatoria",
                    HttpStatus.BAD_REQUEST, "MODALIDAD_INVALIDA");
        }
        String normalizada = valor.trim().toUpperCase(Locale.ROOT);
        if (!ModalidadPago.esValida(normalizada)) {
            throw new BusinessException(
                    "Modalidad de pago no admitida. Solo TRANSFERENCIA_QR o PAGO_EN_TIENDA.",
                    HttpStatus.BAD_REQUEST, "MODALIDAD_INVALIDA");
        }
        return normalizada;
    }

    private String normalizarProveedor(String modalidad, String proveedor) {
        if (ModalidadPago.PAGO_EN_TIENDA.equals(modalidad)) {
            return "CAJA";
        }
        if (!StringUtils.hasText(proveedor)) {
            return "BANCO";
        }
        String normalizado = proveedor.trim().toUpperCase(Locale.ROOT);
        return switch (normalizado) {
            case "BANCO", "YAPE", "PLIN", "TARJETA" -> normalizado;
            default -> "BANCO";
        };
    }

    private String generarReferencia() {
        return "QR-" + System.currentTimeMillis() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String hash(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo hashear el token del QR", ex);
        }
    }

    private java.util.List<PagoEvento> eventos(Integer pagoId) {
        return eventoRepository.findByPagoIdOrderByCreadoEnAsc(pagoId);
    }

    private void validarPropietario(Pedido pedido) {
        if (SecurityUtils.isAdmin()) {
            return;
        }
        Integer autenticadoId = SecurityUtils.getUsuarioId();
        if (autenticadoId == null || !pedido.getCliente().getId().equals(autenticadoId)) {
            throw new BusinessException("No tiene acceso a este pedido.",
                    HttpStatus.FORBIDDEN, "SIN_PERMISOS");
        }
    }

    private void requireRolAdminOCajero() {
        String rol = SecurityUtils.getRol();
        if (!"ADMIN".equalsIgnoreCase(rol) && !ROL_CAJERO.equalsIgnoreCase(rol)) {
            throw new BusinessException("Solo un administrador o cajero puede conciliar pagos.",
                    HttpStatus.FORBIDDEN, "SIN_PERMISOS");
        }
    }

    /**
     * En aprobación/rechazo el pedido puede ser de otro cliente, pero un
     * CAJERO solo debe conciliar pagos EN_VERIFICACION y nunca completar uno
     * sin evidencia. El ADMIN ya pasó el control de rol.
     */
    private void requirePropietarioPago(Pedido pedido) {
        if (!ROL_CAJERO.equalsIgnoreCase(SecurityUtils.getRol())) {
            return;
        }
        if (EstadoPago.COMPLETADO.equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new BusinessException("El pago ya está completado.",
                    HttpStatus.CONFLICT, "PAGO_COMPLETADO");
        }
    }

    private Integer usuarioActualId() {
        return SecurityUtils.getUsuarioId();
    }

    private String truncar(String texto, int maximo) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }

    /** Segundos restantes hasta el vencimiento del QR (0 si ya venció). */
    public long segundosRestantes(Pago pago) {
        if (pago.getQrExpiraEn() == null) {
            return 0;
        }
        long segundos = Duration.between(LocalDateTime.now(), pago.getQrExpiraEn()).toSeconds();
        return Math.max(0, segundos);
    }
}
