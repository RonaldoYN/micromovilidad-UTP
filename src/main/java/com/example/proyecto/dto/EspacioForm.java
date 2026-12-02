package com.example.proyecto.dto;

import com.example.proyecto.model.Espacio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EspacioForm {

    private Long id;

    @NotNull(message = "Seleccione la zona.")
    private Long zonaId;

    @NotBlank(message = "Ingrese el código del espacio.")
    @Size(max = 30)
    private String codigo;

    public static EspacioForm desde(Espacio espacio) {

        EspacioForm form = new EspacioForm();
        form.setId(espacio.getId());
        form.setZonaId(espacio.getZona().getId());
        form.setCodigo(espacio.getCodigo());

        return form;
    }

    public EspacioRequest toRequest() {
        return new EspacioRequest(zonaId, codigo);
    }
}
