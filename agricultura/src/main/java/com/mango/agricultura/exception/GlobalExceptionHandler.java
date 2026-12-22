package com.mango.agricultura.exception;

import com.mango.agricultura.config.CorrelationIdFilter;
import com.mango.agricultura.service.impl.CredencialesInvalidasException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce excepciones a respuestas HTTP homogéneas (ErrorResponseDto).
 *
 * Todo 5xx se loguea con método, URI, correlationId y stacktrace completo
 * (hallazgo d de la auditoría).
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponseDto> handleCredencialesInvalidas(
            CredencialesInvalidasException ex, HttpServletRequest request) {
        ErrorResponseDto body = base(HttpStatus.UNAUTHORIZED, ex.getMessage(), request)
                .motivo(ex.getMotivo())
                .intentosRestantes(ex.getIntentosRestantes())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(PagoRechazadoException.class)
    public ResponseEntity<ErrorResponseDto> handlePagoRechazado(PagoRechazadoException ex,
                                                                HttpServletRequest request) {
        ErrorResponseDto body = base(HttpStatus.CONFLICT, ex.getMessage(), request)
                .motivo(ex.getMotivo())
                .montoEsperado(ex.getMontoEsperado())
                .montoRecibido(ex.getMontoRecibido())
                .moneda(ex.getMoneda())
                .pedidoId(ex.getPedidoId())
                .accionSugerida(ex.getAccionSugerida())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(CuentaBloqueadaException.class)
    public ResponseEntity<ErrorResponseDto> handleBloqueo(CuentaBloqueadaException ex,
                                                          HttpServletRequest request) {
        ErrorResponseDto body = base(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), request)
                .motivo(ex.getMotivo())
                .reintentarEnSegundos(ex.getReintentarEnSegundos())
                .bloqueadoHasta(ex.getBloqueadoHasta())
                .nivel(ex.getNivel())
                .build();
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getReintentarEnSegundos()))
                .body(body);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDto> handleBusiness(BusinessException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getMessage(), request, null, ex.getMotivo());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDto> handleOptimistic(OptimisticLockingFailureException ex,
                                                              HttpServletRequest request) {
        log.warn("Conflicto de concurrencia en {} {}", request.getMethod(), request.getRequestURI());
        return build(HttpStatus.CONFLICT,
                "La operación entró en conflicto con otra modificación simultánea. Inténtalo de nuevo.",
                request, null, "CONFLICTO_CONCURRENCIA");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidation(MethodArgumentNotValidException ex,
                                                             HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "La petición contiene datos inválidos", request, errors,
                "VALIDACION");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleUnreadable(HttpMessageNotReadableException ex,
                                                             HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es válido o está mal formado",
                request, null, "CUERPO_INVALIDO");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDto> handleMissingParam(MissingServletRequestParameterException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "Falta el parámetro obligatorio: " + ex.getParameterName(),
                request, null, "PARAMETRO_FALTANTE");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un formato inválido",
                request, null, "PARAMETRO_INVALIDO");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponseDto> handleMaxUpload(MaxUploadSizeExceededException ex,
                                                            HttpServletRequest request) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE,
                "La imagen supera el tamaño máximo permitido (5 MB).",
                request, null, "ARCHIVO_DEMASIADO_GRANDE");
    }

    /**
     * Ruta inexistente: antes caía en el manejador genérico y devolvía 500,
     * lo que ocultaba errores de integración (por ejemplo un endpoint que
     * todavía no está desplegado).
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleNoEncontrado(NoResourceFoundException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND,
                "El recurso solicitado no existe.",
                request, null, "NO_ENCONTRADO");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDto> handleMetodoNoSoportado(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "El método HTTP " + ex.getMethod() + " no está permitido en esta ruta.",
                request, null, "METODO_NO_PERMITIDO");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDto> handleTipoNoSoportado(
            HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "El tipo de contenido enviado no es compatible con esta operación.",
                request, null, "TIPO_NO_SOPORTADO");
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ErrorResponseDto> handleMultipart(Exception ex, HttpServletRequest request) {
        log.warn("Petición multipart inválida en {} {}: {}", request.getMethod(),
                request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST,
                "La petición de archivo está incompleta o mal formada.",
                request, null, "MULTIPART_INVALIDO");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDto> handleIntegrity(DataIntegrityViolationException ex,
                                                            HttpServletRequest request) {
        String causa = ex.getMostSpecificCause().getMessage();
        log.warn("Violación de integridad en {} {}: {}", request.getMethod(),
                request.getRequestURI(), causa);

        // H09: la carrera del código de operación (índice único funcional
        // uk_pago_codigo_operacion_ci) se traduce a un 409 de negocio, no al
        // genérico CONFLICTO_DATOS.
        if (esCodigoOperacionDuplicado(causa)) {
            return build(HttpStatus.CONFLICT,
                    "El código de operación ya fue registrado en otro pago.",
                    request, null, "CODIGO_DUPLICADO");
        }

        return build(HttpStatus.CONFLICT, "La operación viola una restricción de integridad de datos",
                request, null, "CONFLICTO_DATOS");
    }

    /** Detecta la violación del índice único de pagos.codigo_operacion. */
    private boolean esCodigoOperacionDuplicado(String causa) {
        if (causa == null) {
            return false;
        }
        String texto = causa.toLowerCase(java.util.Locale.ROOT);
        return texto.contains("uk_pago_codigo_operacion_ci")
                || (texto.contains("codigo_operacion")
                        && (texto.contains("unique") || texto.contains("duplicate")));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDto> handleAccessDenied(AccessDeniedException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "No tiene permisos para realizar esta operación",
                request, null, "SIN_PERMISOS");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDto> handleAuthentication(AuthenticationException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Credenciales inválidas o sesión expirada",
                request, null, "NO_AUTENTICADO");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleGeneric(Exception ex, HttpServletRequest request) {
        String correlationId = correlationId(request);

        // Trazabilidad obligatoria de todo 500 (hallazgo d).
        log.error("Error no controlado [correlationId={}] {} {} -> {}",
                correlationId, request.getMethod(), request.getRequestURI(),
                ex.getClass().getName(), ex);

        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor",
                request, null, "ERROR_INTERNO");
    }

    private ResponseEntity<ErrorResponseDto> build(HttpStatus status, String message,
                                                   HttpServletRequest request,
                                                   Map<String, String> fieldErrors,
                                                   String motivo) {
        return ResponseEntity.status(status)
                .body(base(status, message, request)
                        .motivo(motivo)
                        .fieldErrors(fieldErrors)
                        .build());
    }

    private ErrorResponseDto.ErrorResponseDtoBuilder base(HttpStatus status, String message,
                                                          HttpServletRequest request) {
        return ErrorResponseDto.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .correlationId(correlationId(request));
    }

    private String correlationId(HttpServletRequest request) {
        String desdeMdc = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (desdeMdc != null && !desdeMdc.isBlank()) {
            return desdeMdc;
        }
        String desdeHeader = request.getHeader(CorrelationIdFilter.HEADER);
        return desdeHeader != null && !desdeHeader.isBlank() ? desdeHeader : null;
    }
}
