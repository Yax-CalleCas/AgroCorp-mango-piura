package com.mango.agricultura.service.payment;

import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.model.MotivoRechazo;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.repository.PagoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Reglas BR-P03, P04, P05, P13, P15 y estados del pedido.
 * Todas sin Spring: el validador es lógica pura + repositorio.
 */
class PagoValidatorTest {

    private PagoRepository pagoRepository;
    private PagoValidator validator;
    private Pedido pedido;
    private Pago pago;

    @BeforeEach
    void setUp() {
        pagoRepository = mock(PagoRepository.class);
        when(pagoRepository.findByCodigoOperacionIgnoreCase(anyString()))
                .thenReturn(Optional.empty());
        validator = new PagoValidator(pagoRepository);

        pedido = Pedido.builder()
                .id(1042)
                .estadoPedido("PENDIENTE")
                .subtotal(new BigDecimal("200.00"))
                .igv(new BigDecimal("36.00"))
                .total(new BigDecimal("236.00"))
                .build();

        pago = Pago.builder()
                .id(50)
                .pedido(pedido)
                .metodoPago("TRANSFERENCIA_QR")
                .montoEsperado(new BigDecimal("236.00"))
                .moneda("PEN")
                .estadoPago("PENDIENTE")
                .referenciaQr("QR-1")
                .qrExpiraEn(LocalDateTime.now().plusMinutes(10))
                .build();
    }

    @Test
    @DisplayName("BR-P03: monto menor que el total → MONTO_NO_COINCIDE")
    void montoMenorRechazado() {
        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("235.00"), "PEN", "OP-1"))
                .isInstanceOf(PagoRechazadoException.class)
                .satisfies(ex -> {
                    PagoRechazadoException rechazo = (PagoRechazadoException) ex;
                    assertThat(rechazo.getMotivo()).isEqualTo(MotivoRechazo.MONTO_NO_COINCIDE);
                    assertThat(rechazo.getMontoEsperado()).isEqualByComparingTo("236.00");
                    assertThat(rechazo.getMontoRecibido()).isEqualByComparingTo("235.00");
                });
    }

    @Test
    @DisplayName("BR-P03: monto mayor que el total → MONTO_NO_COINCIDE (sin tolerancia)")
    void montoMayorRechazado() {
        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.01"), "PEN", "OP-2"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.MONTO_NO_COINCIDE);
    }

    @Test
    @DisplayName("BR-P03: monto exacto con distinta escala (236.0 vs 236.00) se acepta")
    void montoExactoAceptadoPorCompareTo() {
        assertThatCode(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.0"), "PEN", "OP-3"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BR-P04: moneda distinta de PEN → MONEDA_INVALIDA")
    void monedaDistintaRechazada() {
        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "USD", "OP-4"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.MONEDA_INVALIDA);
    }

    @Test
    @DisplayName("BR-P07: QR expirado → QR_EXPIRADO")
    void qrExpiradoRechazado() {
        pago.setQrExpiraEn(LocalDateTime.now().minusSeconds(1));

        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-5"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.QR_EXPIRADO);
    }

    @Test
    @DisplayName("BR-P15: codigoOperacion duplicado en otro pago → CODIGO_DUPLICADO")
    void codigoDuplicadoRechazado() {
        Pago otro = Pago.builder().id(99).build();
        when(pagoRepository.findByCodigoOperacionIgnoreCase("OP-DUP"))
                .thenReturn(Optional.of(otro));

        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-DUP"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.CODIGO_DUPLICADO);
    }

    @Test
    @DisplayName("BR-P15: reintentar con el MISMO código en el mismo pago es idempotente")
    void mismoCodigoEnMismoPagoEsIdempotente() {
        when(pagoRepository.findByCodigoOperacionIgnoreCase("OP-6"))
                .thenReturn(Optional.of(pago));

        assertThatCode(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-6"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BR-P09: pedido PAGADO no admite nuevos pagos")
    void pedidoPagadoRechazado() {
        pedido.setEstadoPedido("PAGADO");

        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-7"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.ORDEN_INVALIDA);
    }

    @Test
    @DisplayName("BR-P10: pedido CANCELADO no admite pagos")
    void pedidoCanceladoRechazado() {
        pedido.setEstadoPedido("CANCELADO");

        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-8"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.ORDEN_INVALIDA);
    }

    @Test
    @DisplayName("BR-P10: pedido ENTREGADO no admite pagos")
    void pedidoEntregadoRechazado() {
        pedido.setEstadoPedido("ENTREGADO");

        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-1",
                new BigDecimal("236.00"), "PEN", "OP-9"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.ORDEN_INVALIDA);
    }

    @Test
    @DisplayName("BR-P06: referencia de QR de otro pago → REFERENCIA_INVALIDA")
    void referenciaInvalidaRechazada() {
        assertThatThrownBy(() -> validator.validarDeclaracion(pedido, pago, "QR-OTRO",
                new BigDecimal("236.00"), "PEN", "OP-10"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.REFERENCIA_INVALIDA);
    }

    // ------------------------------------------------------------------
    // N5: solo se aprueban pagos EN_VERIFICACION o PENDIENTE de caja
    // ------------------------------------------------------------------

    @Test
    @DisplayName("N5: aprueba un pago EN_VERIFICACION con monto exacto en PEN")
    void apruebaPagoEnVerificacion() {
        pago.setEstadoPago("EN_VERIFICACION");

        assertThatCode(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("236.00"), "OP-OK"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("N5: rechaza aprobar un pago PENDIENTE de transferencia sin comprobante declarado")
    void rechazaAprobarPendienteQr() {
        pago.setEstadoPago("PENDIENTE");
        pago.setMetodoPago("TRANSFERENCIA_QR");

        assertThatThrownBy(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("236.00"), "OP-11"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.ESTADO_PAGO_INVALIDO);
    }

    @Test
    @DisplayName("N3/N5: acepta aprobar un pago PENDIENTE de caja mientras el pedido esté vigente")
    void aceptaAprobarPendienteCajaVigente() {
        pago.setEstadoPago("PENDIENTE");
        pago.setMetodoPago("PAGO_EN_TIENDA");
        pedido.setExpiraEn(LocalDateTime.now().plusHours(2));

        assertThatCode(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("236.00"), null))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("N3/N5: rechaza aprobar caja si el pedido ya expiró")
    void rechazaAprobarCajaDePedidoExpirado() {
        pago.setEstadoPago("PENDIENTE");
        pago.setMetodoPago("PAGO_EN_TIENDA");
        pedido.setExpiraEn(LocalDateTime.now().minusMinutes(1));

        assertThatThrownBy(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("236.00"), null))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.ESTADO_PAGO_INVALIDO);
    }

    @Test
    @DisplayName("N5: rechaza aprobar un pago ya COMPLETADO, RECHAZADO o EXPIRADO")
    void rechazaAprobarEstadosTerminales() {
        for (String estado : new String[]{"COMPLETADO", "RECHAZADO", "EXPIRADO", "REEMBOLSADO"}) {
            pago.setEstadoPago(estado);

            assertThatThrownBy(() -> validator.validarAprobacion(pedido, pago,
                    new BigDecimal("236.00"), "OP-12"))
                    .as("estado %s", estado)
                    .isInstanceOf(PagoRechazadoException.class)
                    .extracting("motivo").isEqualTo(MotivoRechazo.ESTADO_PAGO_INVALIDO);
        }
    }

    @Test
    @DisplayName("N5: la aprobación exige moneda PEN (no nula)")
    void aprobacionExigeMonedaPen() {
        pago.setEstadoPago("EN_VERIFICACION");
        pago.setMoneda(null);

        assertThatThrownBy(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("236.00"), "OP-13"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.MONEDA_INVALIDA);
    }

    @Test
    @DisplayName("N5: la aprobación exige monto recibido exacto")
    void aprobacionExigeMontoExacto() {
        pago.setEstadoPago("EN_VERIFICACION");

        assertThatThrownBy(() -> validator.validarAprobacion(pedido, pago,
                new BigDecimal("235.99"), "OP-14"))
                .isInstanceOf(PagoRechazadoException.class)
                .extracting("motivo").isEqualTo(MotivoRechazo.MONTO_NO_COINCIDE);
    }
}
