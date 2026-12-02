package com.example.proyecto.dto;

import com.example.proyecto.enums.Rol;
import jakarta.validation.constraints.NotNull;

public record UsuarioRolRequest(
        @NotNull Rol rol) {
}
