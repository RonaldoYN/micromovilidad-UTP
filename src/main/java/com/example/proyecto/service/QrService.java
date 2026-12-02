package com.example.proyecto.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Renderiza un código QR en PNG. El contenido es el código opaco de
 * la credencial del vehículo o del ticket.
 */
@Service
public class QrService {

    private static final Map<EncodeHintType, Object> PISTAS = Map.of(
            EncodeHintType.CHARACTER_SET, "UTF-8",
            EncodeHintType.MARGIN, 1);

    public byte[] generarPng(String contenido, int lado) {

        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException(
                    "El contenido del código QR es obligatorio.");
        }

        int dimension = Math.min(Math.max(lado, 64), 1024);

        try {
            BitMatrix matriz = new QRCodeWriter().encode(
                    contenido,
                    BarcodeFormat.QR_CODE,
                    dimension,
                    dimension,
                    PISTAS);

            ByteArrayOutputStream salida = new ByteArrayOutputStream();

            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);

            return salida.toByteArray();

        } catch (WriterException | IOException ex) {
            throw new IllegalStateException(
                    "No se pudo generar la imagen QR.",
                    ex);
        }
    }
}
