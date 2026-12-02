package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoMovimiento;

public record MovimientoVista(

        String fecha,
        TipoMovimiento tipo,
        String ticket,
        String vehiculo,
        String responsable,
        String descripcion

) {
}
