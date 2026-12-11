package com.example.proyecto.enums;

import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Rol {

    ADMIN(EnumSet.allOf(Permiso.class)),

    SEGURIDAD(Set.of(
            Permiso.USUARIO_LISTAR,
            Permiso.USUARIO_CREAR,
            Permiso.VEHICULO_GESTIONAR,
            Permiso.DISPONIBILIDAD_LISTAR,
            Permiso.INGRESO_REGISTRAR,
            Permiso.SALIDA_REGISTRAR,
            Permiso.CONTINGENCIA_BUSCAR,
            Permiso.INCIDENCIA_REGISTRAR,
            Permiso.REPORTE_LISTAR)),

    ESTUDIANTE(Set.of(
            Permiso.VEHICULO_PROPIO,
            Permiso.TICKET_PROPIO,
            Permiso.DISPONIBILIDAD_LISTAR));

    private final Set<Permiso> permisos;

}
