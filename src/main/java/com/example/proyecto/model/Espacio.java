package com.example.proyecto.model;

import com.example.proyecto.enums.EstadoEspacio;

import jakarta.persistence.*;

import lombok.*;

/**
 * Espacio (slot) individual de una zona. El código es único dentro
 * de la zona y el estado no se edita a mano durante una visita.
 */
@Entity
@Table(
        name = "espacios",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_espacio_zona_codigo",
                columnNames = {"zona_id", "codigo"}),
        indexes = @Index(
                name = "idx_espacio_zona",
                columnList = "zona_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Espacio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zona_id", nullable = false)
    private Zona zona;

    @Column(nullable = false, length = 30)
    private String codigo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEspacio estado = EstadoEspacio.LIBRE;

}
