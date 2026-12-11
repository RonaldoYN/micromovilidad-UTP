package com.example.proyecto.model;

import com.example.proyecto.enums.TipoVehiculo;

import jakarta.persistence.*;

import lombok.*;

/**
 * Vehículo registrado por un usuario. La serie/placa y el código QR
 * de la credencial son únicos.
 */
@Entity
@Table(
        name = "vehiculos",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_vehiculo_serie_placa",
                        columnNames = "serie_placa"),
                @UniqueConstraint(
                        name = "uk_vehiculo_codigo_qr",
                        columnNames = "codigo_qr")},
        indexes = @Index(
                name = "idx_vehiculo_propietario",
                columnList = "propietario_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Vehiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propietario_id", nullable = false)
    private Usuario propietario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoVehiculo tipo;

    @Column(name = "serie_placa", nullable = false, length = 20)
    private String seriePlaca;

    @Column(nullable = false, length = 50)
    private String marca;

    @Column(nullable = false, length = 50)
    private String modelo;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(nullable = false)
    private Boolean activo = true;

    /**
     * Verificación física en garita. El vehículo que el alumno
     * pre-registra desde la app queda pendiente (false) hasta que
     * seguridad revisa placa o serie contra el carnet. Los registros
     * anteriores a esta columna (null) se consideran verificados.
     */
    @Column
    private Boolean verificado = true;

    public boolean estaVerificado() {
        return !Boolean.FALSE.equals(verificado);
    }

    /**
     * Credencial opaca para el ingreso. No contiene datos personales.
     */
    @Column(name = "codigo_qr", nullable = false, length = 120)
    private String codigoQr;

}
