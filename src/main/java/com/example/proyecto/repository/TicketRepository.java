package com.example.proyecto.repository;

import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.model.Ticket;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCodigoQr(String codigoQr);

    Optional<Ticket> findByVehiculoIdAndEstado(
            Long vehiculoId,
            EstadoTicket estado);

    Optional<Ticket> findByEspacioIdAndEstado(
            Long espacioId,
            EstadoTicket estado);

    List<Ticket> findByUsuarioIdOrderByFechaHoraIngresoDesc(Long usuarioId);

    List<Ticket> findByEstadoAndFechaHoraSalidaBetween(
            EstadoTicket estado,
            java.time.Instant desde,
            java.time.Instant hasta);

    Optional<Ticket> findByUsuarioIdAndEstado(
            Long usuarioId,
            EstadoTicket estado);

    long countByEstado(EstadoTicket estado);

    long countByEstadoAndEspacioZonaCampusId(
            EstadoTicket estado,
            Long campusId);

    boolean existsByVehiculoIdAndEstado(
            Long vehiculoId,
            EstadoTicket estado);

    boolean existsByEspacioIdAndEstado(
            Long espacioId,
            EstadoTicket estado);

    boolean existsByEstadoAndEspacioZonaId(
            EstadoTicket estado,
            Long zonaId);

    boolean existsByEstadoAndEspacioZonaCampusId(
            EstadoTicket estado,
            Long campusId);

    boolean existsByEspacioId(Long espacioId);

    boolean existsByEspacioZonaId(Long zonaId);

    boolean existsByVehiculoId(Long vehiculoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> buscarPorIdConBloqueo(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Ticket t WHERE t.codigoQr = :codigoQr")
    Optional<Ticket> buscarPorCodigoQrConBloqueo(
            @Param("codigoQr") String codigoQr);
}
