package com.example.proyecto.model;

import com.example.proyecto.enums.TipoVehiculo;

import jakarta.persistence.*;

import lombok.*;

/**
 * Zona de estacionamiento de un campus, dedicada a una categoría de
 * vehículo. El nombre es único dentro del campus.
 */
@Entity
@Table(
        name = "zonas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_zona_campus_nombre",
                columnNames = {"campus_id", "nombre"}),
        indexes = @Index(
                name = "idx_zona_campus",
                columnList = "campus_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Zona {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campus_id", nullable = false)
    private Campus campus;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_vehiculo", nullable = false, length = 30)
    private TipoVehiculo tipoVehiculo;

    @Column(nullable = false)
    private Boolean activo = true;

}
