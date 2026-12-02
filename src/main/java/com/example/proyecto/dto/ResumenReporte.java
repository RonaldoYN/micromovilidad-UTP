package com.example.proyecto.dto;

import java.util.List;

public record ResumenReporte(

        long totalIngresos,
        long totalSalidas,
        long activas,
        int ocupacionActual,
        String promedioDuracion,
        long maxIngresosPorHora,
        List<IngresoPorHora> porHora,
        List<IncidenciaVista> incidencias

) {
}
