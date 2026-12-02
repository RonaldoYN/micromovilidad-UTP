package com.example.proyecto.service;

import com.example.proyecto.model.AuditLog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.domain.Page;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuditoriaServiceTest {

    @TempDir
    Path tempDir;

    private Path archivo;

    private AuditoriaService service;

    @BeforeEach
    void setUp() {
        archivo = tempDir.resolve("logs/auditoria.log");
        service = new AuditoriaService(archivo.toString());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void debeEscribirYListarDelMasRecienteAlMasAntiguo() {

        service.registrar("CREAR", "USUARIO", 1L, "Alta de usuario");

        service.registrar(
                "admin",
                "ACTUALIZAR",
                "USUARIO",
                1L,
                "Cambio de correo");

        Page<AuditLog> pagina = service.listar(0);

        assertEquals(2, pagina.getTotalElements());
        assertEquals(1, pagina.getTotalPages());

        AuditLog reciente = pagina.getContent().get(0);
        assertEquals("admin", reciente.getUsuario());
        assertEquals("ACTUALIZAR", reciente.getAccion());
        assertEquals("USUARIO", reciente.getEntidad());
        assertEquals(1L, reciente.getEntidadId());
        assertNotNull(reciente.getFecha());

        AuditLog antiguo = pagina.getContent().get(1);
        assertEquals("SISTEMA", antiguo.getUsuario());
        assertEquals("CREAR", antiguo.getAccion());
    }

    @Test
    void cadaRegistroOcupaUnaSolaLinea() throws IOException {

        service.registrar(
                "admin",
                "INCIDENCIA",
                "TICKET",
                null,
                "Primera línea\nSegunda línea\tcon tabulador");

        List<String> lineas = Files.readAllLines(
                archivo,
                StandardCharsets.UTF_8);

        assertEquals(1, lineas.size());

        AuditLog registro = service.listar(0).getContent().get(0);

        assertEquals(
                "Primera línea\nSegunda línea\tcon tabulador",
                registro.getDescripcion());

        assertNull(registro.getEntidadId());
    }

    @Test
    void debePaginarLosRegistros() {

        for (int i = 1; i <= 25; i++) {
            service.registrar(
                    "admin",
                    "CREAR",
                    "USUARIO",
                    (long) i,
                    "Registro " + i);
        }

        Page<AuditLog> primera = service.listar(0);
        Page<AuditLog> segunda = service.listar(1);

        assertEquals(25, primera.getTotalElements());
        assertEquals(2, primera.getTotalPages());
        assertEquals(20, primera.getContent().size());
        assertEquals(5, segunda.getContent().size());
        assertEquals(1, segunda.getNumber());
        assertTrue(segunda.isLast());
    }

    @Test
    void debeIgnorarLineasInvalidas() throws IOException {

        Files.createDirectories(archivo.getParent());

        Files.writeString(
                archivo,
                "esto no es un registro de auditoría" + System.lineSeparator(),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);

        assertEquals(0, service.listar(0).getTotalElements());
    }
}
