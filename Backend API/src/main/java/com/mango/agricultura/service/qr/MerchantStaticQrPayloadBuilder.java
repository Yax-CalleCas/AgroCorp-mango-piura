package com.mango.agricultura.service.qr;

import com.mango.agricultura.config.PagoProperties;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.Pedido;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * QR estático del comercio para bancos que no ofrecen QR dinámico.
 *
 * El QR contiene solo la cuenta/CCI del comercio; el monto exacto se muestra
 * aparte en la pantalla y el cliente debe transferirlo manualmente. El pago
 * siempre queda EN_VERIFICACION hasta que un humano vea el abono.
 */
@Component
@ConditionalOnProperty(name = "app.pago.qr.builder", havingValue = "MERCHANT_STATIC")
@RequiredArgsConstructor
public class MerchantStaticQrPayloadBuilder implements QrPayloadBuilder {

    private final PagoProperties pagoProperties;

    @Override
    public String construir(Pedido pedido, Pago pago) {
        PagoProperties.Qr qr = pagoProperties.getQr();
        BigDecimal monto = pago.getMontoEsperado().setScale(2, RoundingMode.HALF_UP);

        return "BANCO|" + qr.getMerchantName()
                + "|CTA:" + qr.getMerchantAccount()
                + "|CCI:" + qr.getMerchantCci()
                + "|MONEDA:" + pago.getMoneda()
                + "|MONTO:" + monto.toPlainString()
                + "|REF:" + pago.getReferenciaQr()
                + "|PEDIDO:" + pedido.getId();
    }

    @Override
    public String nombre() {
        return "MERCHANT_STATIC";
    }

    @Override
    public boolean esDinamico() {
        return false;
    }
}
