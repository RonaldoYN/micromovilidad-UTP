package com.example.proyecto.dto;

import com.example.proyecto.model.Campus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CampusForm {

    private Long id;

    @NotBlank(message = "Ingrese el nombre del campus.")
    @Size(max = 100)
    private String nombre;

    @NotBlank(message = "Ingrese la dirección del campus.")
    @Size(max = 200)
    private String direccion;

    public static CampusForm desde(Campus campus) {

        CampusForm form = new CampusForm();
        form.setId(campus.getId());
        form.setNombre(campus.getNombre());
        form.setDireccion(campus.getDireccion());

        return form;
    }

    public CampusRequest toRequest() {
        return new CampusRequest(nombre, direccion);
    }
}
