package com.example.proyecto.model;

import com.example.proyecto.enums.EstadoTicket;

import jakarta.persistence.*;

import lombok.*;

import java.time.Instant;

/**
 * Visita de un vehículo a un espacio. El código QR identifica el
 * ticket activo para registrar la salida. Un vehículo y un espacio
 * solo pueden tener una visita ACTIVA a la vez.
 */
@Entity
@Table(
        name = "tickets",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_ticket_codigo_qr",
                columnNames = "codigo_qr"),
        indexes = {
                @Index(name = "idx_ticket_usuario", columnList = "usuario_id"),
                @Index(name = "idx_ticket_vehiculo", columnList = "vehiculo_id"),
                @Index(name = "idx_ticket_espacio", columnList = "espacio_id"),
                @Index(name = "idx_ticket_estado", columnList = "estado")})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehiculo_id", nullable = false)
    private Vehiculo vehiculo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espacio_id", nullable = false)
    private Espacio espacio;

    @Column(name = "codigo_qr", nullable = false, length = 120)
    private String codigoQr;

    @Column(name = "fecha_hora_ingreso", nullable = false)
    private Instant fechaHoraIngreso;

    @Column(name = "fecha_hora_salida")
    private Instant fechaHoraSalida;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoTicket estado = EstadoTicket.ACTIVO;

}
