package com.example.proyecto.dto;

import jakarta.validation.constraints.*;
import com.example.proyecto.enums.Rol;
import lombok.Data;

@Data
public class UsuarioForm {

    @NotBlank(message = "Ingrese los nombres.")
    @Size(max = 100)
    private String nombres;

    @NotBlank(message = "Ingrese los apellidos.")
    @Size(max = 100)
    private String apellidos;

    @NotBlank(message = "Ingrese el correo.")
    @Email(message = "Ingrese un correo válido.")
    @Size(max = 150)
    private String correo;

    @NotBlank(message = "Ingrese el documento o código UTP.")
    @Size(max = 20, message = "El documento admite hasta 20 caracteres.")
    private String documento;

    @NotBlank(message = "Ingrese el nombre de usuario.")
    @Size(max = 50)
    private String username;

    @Pattern(regexp = "^$|^.{12,72}$", message = "La contraseña debe tener entre 12 y 72 caracteres.")
    private String password;

    private Rol rol = Rol.ESTUDIANTE;

    public UsuarioRequest toRequest() {

        return new UsuarioRequest(
                nombres,
                apellidos,
                correo,
                documento,
                username,
                password == null || password.isEmpty()
                        ? null
                        : password);
    }
}
