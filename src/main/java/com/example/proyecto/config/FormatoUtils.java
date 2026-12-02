package com.example.proyecto.config;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Utilidades de formato expuestas a las vistas como {@code @formato}.
 */
@Component("formato")
public class FormatoUtils {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(LIMA);

    public String fecha(Instant instante) {
        return instante == null ? "—" : FECHA_HORA.format(instante);
    }
}
