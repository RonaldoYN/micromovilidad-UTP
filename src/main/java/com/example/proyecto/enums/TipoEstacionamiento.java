package com.example.proyecto.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Los dos estacionamientos de la sede. Sus cupos nunca se comparten:
 * cada zona pertenece a uno solo según el tipo de vehículo que admite.
 */
@Getter
@RequiredArgsConstructor
public enum TipoEstacionamiento {

    CONVENCIONAL("Estacionamiento convencional"),
    MICROMOVILIDAD("Estacionamiento de micromovilidad");

    private final String etiqueta;
}
