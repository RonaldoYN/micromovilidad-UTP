package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Vehiculo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VehiculoForm {

    private Long id;

    @NotNull(message = "Seleccione el tipo de vehículo.")
    private TipoVehiculo tipo;

    @NotBlank(message = "Ingrese la serie o placa.")
    @Size(max = 20)
    private String seriePlaca;

    @NotBlank(message = "Ingrese la marca.")
    @Size(max = 50)
    private String marca;

    @NotBlank(message = "Ingrese el modelo.")
    @Size(max = 50)
    private String modelo;

    @NotBlank(message = "Ingrese el color.")
    @Size(max = 30)
    private String color;

    public static VehiculoForm desde(Vehiculo vehiculo) {

        VehiculoForm form = new VehiculoForm();
        form.setId(vehiculo.getId());
        form.setTipo(vehiculo.getTipo());
        form.setSeriePlaca(vehiculo.getSeriePlaca());
        form.setMarca(vehiculo.getMarca());
        form.setModelo(vehiculo.getModelo());
        form.setColor(vehiculo.getColor());

        return form;
    }

    public VehiculoRequest toRequest() {
        return new VehiculoRequest(tipo, seriePlaca, marca, modelo, color);
    }
}
