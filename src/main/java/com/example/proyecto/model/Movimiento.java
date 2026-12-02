package com.example.proyecto.model;

import com.example.proyecto.enums.TipoMovimiento;

import jakarta.persistence.*;

import lombok.*;

import java.time.Instant;

/**
 * Movimiento asociado a un ticket: ingreso, salida o incidencia de
 * verificación. Guarda el operador responsable (FK y nombre de
 * usuario histórico).
 */
@Entity
@Table(
        name = "movimientos",
        indexes = {
                @Index(name = "idx_movimiento_ticket", columnList = "ticket_id"),
                @Index(name = "idx_movimiento_fecha", columnList = "fecha_hora")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimiento tipo;

    @Column(name = "fecha_hora", nullable = false)
    private Instant fechaHora;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id")
    private Usuario responsable;

    /**
     * Username del operador al momento del movimiento. Se conserva
     * aunque la cuenta cambie de nombre.
     */
    @Column(name = "responsable_username", nullable = false, length = 50)
    private String responsableUsername;

    @Column(length = 500)
    private String descripcion;

}
