package com.example.proyecto.dto;

import jakarta.validation.constraints.*;

public record CampusRequest(

        @NotBlank(message = "Ingrese el nombre del campus.")
        @Size(max = 100)
        String nombre,

        @NotBlank(message = "Ingrese la dirección del campus.")
        @Size(max = 200)
        String direccion

) {
}
