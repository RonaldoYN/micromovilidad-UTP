package com.example.proyecto.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Genera códigos opacos para las credenciales de vehículo y los
 * tickets. No contienen datos personales. La representación gráfica
 * del QR se agregará en el módulo de presentación.
 */
@Service
public class CodigoQrService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final Base64.Encoder ENCODER =
            Base64.getUrlEncoder().withoutPadding();

    public String generar(String prefijo) {

        String codigo = prefijo == null ? "" : prefijo.trim();

        if (codigo.isEmpty()) {
            throw new IllegalArgumentException("El prefijo del código es obligatorio.");
        }

        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);

        return codigo + "-" + ENCODER.encodeToString(bytes);
    }
}
