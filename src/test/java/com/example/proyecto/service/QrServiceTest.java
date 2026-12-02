package com.example.proyecto.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QrServiceTest {

    private final QrService service = new QrService();

    @Test
    void debeGenerarUnaImagenPng() {

        byte[] imagen = service.generarPng("TCK-PRUEBA-123", 160);

        assertNotNull(imagen);
        assertTrue(imagen.length > 0);

        // Firma PNG: 89 50 4E 47
        assertEquals((byte) 0x89, imagen[0]);
        assertEquals((byte) 0x50, imagen[1]);
        assertEquals((byte) 0x4E, imagen[2]);
        assertEquals((byte) 0x47, imagen[3]);
    }

    @Test
    void debeRechazarContenidoVacio() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generarPng("  ", 160));
    }
}
