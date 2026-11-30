package com.mango.agricultura.service.qr;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.mango.agricultura.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Map;

/**
 * Genera la imagen PNG del QR (512x512, corrección M) y su representación
 * Base64 para incrustarla en JSON.
 */
@Service
public class QrGeneratorService {

    private static final int TAMANO = 512;

    public byte[] generarPng(String payload) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(payload, BarcodeFormat.QR_CODE, TAMANO, TAMANO,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                            EncodeHintType.CHARACTER_SET, "UTF-8",
                            EncodeHintType.MARGIN, 1));

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", salida);
            return salida.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("No se pudo generar la imagen del QR",
                    HttpStatus.INTERNAL_SERVER_ERROR, "QR_NO_GENERADO");
        }
    }

    public String generarBase64(String payload) {
        return Base64.getEncoder().encodeToString(generarPng(payload));
    }
}
