package com.example.proyecto.dto;

import jakarta.validation.constraints.*;

public record UsuarioRequest(

        @NotBlank @Size(max = 100) String nombres,

        @NotBlank @Size(max = 100) String apellidos,

        @NotBlank @Email @Size(max = 150) String correo,

        @NotBlank @Size(max = 20) String documento,

        @NotBlank @Size(max = 50) String username,

        @Size(min = 12, max = 72) String password

) {
}
