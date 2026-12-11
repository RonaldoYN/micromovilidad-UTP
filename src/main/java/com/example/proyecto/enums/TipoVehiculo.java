package com.example.proyecto.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Categorías de vehículo admitidas y el estacionamiento al que
 * pertenece cada una. Los nombres de las constantes se guardan en la
 * base de datos, por eso no se renombran: solo cambia la etiqueta.
 */
@Getter
@RequiredArgsConstructor
public enum TipoVehiculo {

    BICICLETA("Bicicleta", TipoEstacionamiento.MICROMOVILIDAD),
    SCOOTER("Scooter eléctrico", TipoEstacionamiento.MICROMOVILIDAD),
    MOTO_LIGERA("Moto eléctrica", TipoEstacionamiento.MICROMOVILIDAD),
    AUTOMOVIL("Automóvil", TipoEstacionamiento.CONVENCIONAL),
    MOTOCICLETA("Moto lineal", TipoEstacionamiento.CONVENCIONAL);

    private final String etiqueta;

    private final TipoEstacionamiento estacionamiento;
}
