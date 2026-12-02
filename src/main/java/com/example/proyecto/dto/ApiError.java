package com.example.proyecto.dto;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String mensaje,
        String ruta,
        Map<String, String> errores) {
}
