package com.example.proyecto.dto;

import com.example.proyecto.enums.Rol;
import java.time.Instant;

public record UsuarioResponse(
                Long id,
                String nombres,
                String apellidos,
                String correo,
                String documento,
                String username,
                Boolean activo,
                Rol rol,
                Instant createdAt,
                Instant updatedAt) {
}
