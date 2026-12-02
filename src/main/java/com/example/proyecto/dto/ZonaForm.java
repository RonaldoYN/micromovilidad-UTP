package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Zona;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ZonaForm {

    private Long id;

    @NotNull(message = "Seleccione el campus.")
    private Long campusId;

    @NotBlank(message = "Ingrese el nombre de la zona.")
    @Size(max = 100)
    private String nombre;

    @NotNull(message = "Seleccione el tipo de vehículo.")
    private TipoVehiculo tipoVehiculo;

    public static ZonaForm desde(Zona zona) {

        ZonaForm form = new ZonaForm();
        form.setId(zona.getId());
        form.setCampusId(zona.getCampus().getId());
        form.setNombre(zona.getNombre());
        form.setTipoVehiculo(zona.getTipoVehiculo());

        return form;
    }

    public ZonaRequest toRequest() {
        return new ZonaRequest(campusId, nombre, tipoVehiculo);
    }
}
