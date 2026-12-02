package com.example.proyecto.model;

import jakarta.persistence.*;

import lombok.*;

/**
 * Campus de la UTP. Agrupa zonas y espacios de estacionamiento.
 */
@Entity
@Table(
        name = "campus",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_campus_nombre",
                columnNames = "nombre"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Campus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 200)
    private String direccion;

    @Column(nullable = false)
    private Boolean activo = true;

}
