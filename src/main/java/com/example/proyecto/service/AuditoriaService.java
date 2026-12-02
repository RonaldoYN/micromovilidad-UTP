package com.example.proyecto.service;

import com.example.proyecto.model.AuditLog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Auditoría administrativa del sistema.
 *
 * <p>Los registros se guardan en un archivo de texto local (por
 * defecto {@code logs/auditoria.log}) en lugar de una tabla de la
 * base de datos. Cada línea contiene los campos separados por
 * tabulaciones, con la fecha ISO-8601 en UTC:</p>
 *
 * <pre>
 * 2026-12-01T15:04:05.123Z	admin	CREAR	USUARIO	5	Registro de un nuevo usuario
 * </pre>
 *
 * <p>La escritura se realiza después del commit cuando hay una
 * transacción activa, para no auditar operaciones que se revierten.</p>
 */
@Service
public class AuditoriaService {

    private static final Logger LOG =
            LoggerFactory.getLogger(AuditoriaService.class);

    private static final int TAMANO_PAGINA = 20;

    /** Límite de líneas leídas para la vista; evita cargar archivos enormes. */
    private static final int MAX_REGISTROS = 5000;

    private static final String SEPARADOR = "\t";

    private final Path archivo;

    private final Object bloqueo = new Object();

    public AuditoriaService(
            @Value("${app.auditoria.archivo:logs/auditoria.log}") String archivo) {

        this.archivo = Paths.get(archivo)
                .toAbsolutePath()
                .normalize();
    }

    /**
     * Registra una operación a nombre del usuario autenticado.
     */
    public void registrar(
            String accion,
            String entidad,
            Long entidadId,
            String descripcion) {

        registrar(null, accion, entidad, entidadId, descripcion);
    }

    /**
     * Registra una operación con un usuario explícito (por ejemplo,
     * durante el evento de autenticación, antes de que el contexto de
     * seguridad tenga la identidad).
     */
    public void registrar(
            String usuario,
            String accion,
            String entidad,
            Long entidadId,
            String descripcion) {

        AuditLog registro = new AuditLog(
                usuario != null ? usuario : usuarioActual(),
                accion,
                entidad,
                entidadId,
                descripcion,
                Instant.now());

        if (TransactionSynchronizationManager.isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            escribir(registro);
                        }
                    });

        } else {
            escribir(registro);
        }
    }

    /**
     * Devuelve una página de registros, del más reciente al más antiguo.
     */
    public Page<AuditLog> listar(int pagina) {

        int paginaValida = Math.max(pagina, 0);

        List<AuditLog> registros = leer();

        int desde = Math.min(
                paginaValida * TAMANO_PAGINA,
                registros.size());

        int hasta = Math.min(
                desde + TAMANO_PAGINA,
                registros.size());

        List<AuditLog> contenido = new ArrayList<>(
                registros.subList(desde, hasta));

        return new PageImpl<>(
                contenido,
                PageRequest.of(paginaValida, TAMANO_PAGINA),
                registros.size());
    }

    private String usuarioActual() {

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        return auth != null && auth.getName() != null
                ? auth.getName()
                : "SISTEMA";
    }

    private void escribir(AuditLog registro) {

        synchronized (bloqueo) {

            try {
                Path directorio = archivo.getParent();

                if (directorio != null) {
                    Files.createDirectories(directorio);
                }

                Files.writeString(
                        archivo,
                        serializar(registro) + System.lineSeparator(),
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);

            } catch (IOException ex) {

                // Un fallo de auditoría no debe impedir la operación de
                // negocio, pero se informa en el log de la aplicación.
                LOG.error(
                        "No se pudo escribir la auditoría en {}",
                        archivo,
                        ex);
            }
        }
    }

    private List<AuditLog> leer() {

        if (!Files.isRegularFile(archivo)) {
            return Collections.emptyList();
        }

        try {
            List<String> lineas = Files.readAllLines(
                    archivo,
                    StandardCharsets.UTF_8);

            int desde = Math.max(0, lineas.size() - MAX_REGISTROS);

            List<AuditLog> registros = new ArrayList<>(
                    lineas.size() - desde);

            // Más recientes primero.
            for (int i = lineas.size() - 1; i >= desde; i--) {

                String linea = lineas.get(i);

                if (linea.isBlank()) {
                    continue;
                }

                AuditLog registro = deserializar(linea);

                if (registro != null) {
                    registros.add(registro);
                }
            }

            return registros;

        } catch (IOException ex) {

            LOG.error(
                    "No se pudo leer la auditoría de {}",
                    archivo,
                    ex);

            return Collections.emptyList();
        }
    }

    private String serializar(AuditLog registro) {

        return String.join(
                SEPARADOR,
                registro.getFecha().toString(),
                escapar(registro.getUsuario()),
                escapar(registro.getAccion()),
                escapar(registro.getEntidad()),
                registro.getEntidadId() == null
                        ? ""
                        : registro.getEntidadId().toString(),
                escapar(registro.getDescripcion()));
    }

    private AuditLog deserializar(String linea) {

        List<String> campos = dividir(linea);

        if (campos.size() != 6) {

            LOG.warn(
                    "Línea de auditoría con formato inválido: {}",
                    linea);

            return null;
        }

        try {
            Instant fecha = Instant.parse(campos.get(0));

            Long entidadId = campos.get(4).isBlank()
                    ? null
                    : Long.valueOf(campos.get(4));

            return new AuditLog(
                    desescapar(campos.get(1)),
                    desescapar(campos.get(2)),
                    desescapar(campos.get(3)),
                    entidadId,
                    desescapar(campos.get(5)),
                    fecha);

        } catch (DateTimeParseException | NumberFormatException ex) {

            LOG.warn(
                    "Línea de auditoría inválida: {}",
                    linea);

            return null;
        }
    }

    /*
     * La descripción puede contener tabuladores o saltos de línea:
     * se escapan para que cada registro ocupe exactamente una línea.
     */
    private String escapar(String valor) {

        if (valor == null) {
            return "";
        }

        return valor
                .replace("\\", "\\\\")
                .replace("\t", "\\t")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    private String desescapar(String valor) {

        StringBuilder salida = new StringBuilder(valor.length());

        boolean escape = false;

        for (int i = 0; i < valor.length(); i++) {

            char caracter = valor.charAt(i);

            if (escape) {
                salida.append(switch (caracter) {
                    case 't' -> '\t';
                    case 'r' -> '\r';
                    case 'n' -> '\n';
                    default -> caracter;
                });
                escape = false;

            } else if (caracter == '\\') {
                escape = true;

            } else {
                salida.append(caracter);
            }
        }

        if (escape) {
            salida.append('\\');
        }

        return salida.toString();
    }

    /*
     * Divide por tabuladores sin cortar los que vienen escapados.
     */
    private List<String> dividir(String linea) {

        List<String> campos = new ArrayList<>(6);

        StringBuilder actual = new StringBuilder();

        boolean escape = false;

        for (int i = 0; i < linea.length(); i++) {

            char caracter = linea.charAt(i);

            if (escape) {
                // Se conserva el escape para desescapar el campo después.
                actual.append('\\').append(caracter);
                escape = false;

            } else if (caracter == '\\') {
                escape = true;

            } else if (caracter == '\t') {
                campos.add(actual.toString());
                actual.setLength(0);

            } else {
                actual.append(caracter);
            }
        }

        if (escape) {
            actual.append('\\');
        }

        campos.add(actual.toString());

        return campos;
    }
}
