package com.example.proyecto.model;

import lombok.*;

import java.time.Instant;

/**
 * Registro de auditoría. No se persiste en base de datos: se escribe
 * como una línea de texto en un archivo .log local y se lee para la
 * vista de auditoría.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    private String usuario;

    private String accion;

    private String entidad;

    private Long entidadId;

    private String descripcion;

    private Instant fecha;

}
