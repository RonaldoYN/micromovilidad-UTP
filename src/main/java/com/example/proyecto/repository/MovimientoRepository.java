package com.example.proyecto.repository;

import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.model.Movimiento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface MovimientoRepository
        extends JpaRepository<Movimiento, Long> {

    List<Movimiento> findByTicketIdOrderByFechaHoraAsc(Long ticketId);

    List<Movimiento> findByTipoOrderByFechaHoraDesc(TipoMovimiento tipo);

    List<Movimiento> findByFechaHoraBetweenOrderByFechaHoraDesc(
            Instant desde,
            Instant hasta);

    List<Movimiento> findByTipoAndFechaHoraBetweenOrderByFechaHoraDesc(
            TipoMovimiento tipo,
            Instant desde,
            Instant hasta);

    long countByTipo(TipoMovimiento tipo);

    long countByTipoAndFechaHoraBetween(
            TipoMovimiento tipo,
            Instant desde,
            Instant hasta);

    boolean existsByTicketIdAndTipo(
            Long ticketId,
            TipoMovimiento tipo);
}
