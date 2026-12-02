package com.example.proyecto.service;

import com.example.proyecto.dto.IncidenciaVista;
import com.example.proyecto.dto.IngresoPorHora;
import com.example.proyecto.dto.MovimientoVista;
import com.example.proyecto.dto.ResumenReporte;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.model.Movimiento;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.repository.MovimientoRepository;
import com.example.proyecto.repository.TicketRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReporteService {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(LIMA);

    private final MovimientoRepository movimientoRepository;
    private final TicketRepository ticketRepository;
    private final EspacioService espacioService;

    public ReporteService(
            MovimientoRepository movimientoRepository,
            TicketRepository ticketRepository,
            EspacioService espacioService) {

        this.movimientoRepository = movimientoRepository;
        this.ticketRepository = ticketRepository;
        this.espacioService = espacioService;
    }

    public ResumenReporte resumenOcupacion(
            LocalDate desde,
            LocalDate hasta,
            Long campusId) {

        Rango rango = rango(desde, hasta);

        List<Movimiento> movimientos = movimientosDelRango(
                rango,
                campusId,
                null);

        long ingresos = contarTipo(movimientos, TipoMovimiento.INGRESO);
        long salidas = contarTipo(movimientos, TipoMovimiento.SALIDA);

        long activas = campusId == null
                ? ticketRepository.countByEstado(EstadoTicket.ACTIVO)
                : ticketRepository.countByEstadoAndEspacioZonaCampusId(
                        EstadoTicket.ACTIVO,
                        campusId);

        int ocupacion = espacioService
                .resumenDisponibilidad(campusId, null, null)
                .porcentajeOcupacion();

        List<Ticket> cerrados = ticketRepository
                .findByEstadoAndFechaHoraSalidaBetween(
                        EstadoTicket.CERRADO,
                        rango.desde(),
                        rango.hasta());

        if (campusId != null) {
            cerrados = cerrados.stream()
                    .filter(ticket -> campusId.equals(
                            ticket.getEspacio()
                                    .getZona()
                                    .getCampus()
                                    .getId()))
                    .toList();
        }

        String promedio = promedioDuracion(cerrados);

        Map<Integer, Long> porHora = movimientos.stream()
                .filter(movimiento -> movimiento.getTipo()
                        == TipoMovimiento.INGRESO)
                .collect(Collectors.groupingBy(
                        movimiento -> movimiento.getFechaHora()
                                .atZone(LIMA)
                                .getHour(),
                        TreeMap::new,
                        Collectors.counting()));

        long maximo = porHora.values()
                .stream()
                .mapToLong(Long::longValue)
                .max()
                .orElse(0);

        List<IngresoPorHora> listaPorHora = porHora.entrySet()
                .stream()
                .map(entrada -> new IngresoPorHora(
                        String.format("%02d:00", entrada.getKey()),
                        entrada.getValue(),
                        maximo == 0
                                ? 0
                                : (int) Math.round(
                                        entrada.getValue() * 100.0 / maximo)))
                .toList();

        List<IncidenciaVista> incidencias = movimientos.stream()
                .filter(movimiento -> movimiento.getTipo()
                        == TipoMovimiento.INCIDENCIA)
                .map(movimiento -> new IncidenciaVista(
                        movimiento.getTicket().getCodigoQr(),
                        movimiento.getDescripcion(),
                        movimiento.getResponsableUsername()))
                .toList();

        return new ResumenReporte(
                ingresos,
                salidas,
                activas,
                ocupacion,
                promedio,
                maximo,
                listaPorHora,
                incidencias);
    }

    public List<MovimientoVista> movimientos(
            LocalDate desde,
            LocalDate hasta,
            Long campusId,
            TipoMovimiento tipo) {

        Rango rango = rango(desde, hasta);

        return movimientosDelRango(rango, campusId, tipo)
                .stream()
                .map(movimiento -> new MovimientoVista(
                        FORMATO_FECHA.format(movimiento.getFechaHora()),
                        movimiento.getTipo(),
                        movimiento.getTicket().getCodigoQr(),
                        movimiento.getTicket()
                                .getVehiculo()
                                .getSeriePlaca(),
                        movimiento.getResponsableUsername(),
                        movimiento.getDescripcion()))
                .toList();
    }

    private List<Movimiento> movimientosDelRango(
            Rango rango,
            Long campusId,
            TipoMovimiento tipo) {

        List<Movimiento> movimientos = tipo == null
                ? movimientoRepository
                        .findByFechaHoraBetweenOrderByFechaHoraDesc(
                                rango.desde(),
                                rango.hasta())
                : movimientoRepository
                        .findByTipoAndFechaHoraBetweenOrderByFechaHoraDesc(
                                tipo,
                                rango.desde(),
                                rango.hasta());

        if (campusId == null) {
            return movimientos;
        }

        return movimientos.stream()
                .filter(movimiento -> campusId.equals(
                        movimiento.getTicket()
                                .getEspacio()
                                .getZona()
                                .getCampus()
                                .getId()))
                .toList();
    }

    private long contarTipo(
            List<Movimiento> movimientos,
            TipoMovimiento tipo) {

        return movimientos.stream()
                .filter(movimiento -> movimiento.getTipo() == tipo)
                .count();
    }

    private String promedioDuracion(List<Ticket> cerrados) {

        if (cerrados.isEmpty()) {
            return "—";
        }

        double promedioMinutos = cerrados.stream()
                .mapToLong(ticket -> Duration.between(
                        ticket.getFechaHoraIngreso(),
                        ticket.getFechaHoraSalida())
                        .toMinutes())
                .average()
                .orElse(0);

        long minutos = Math.max(0, Math.round(promedioMinutos));

        if (minutos < 60) {
            return minutos + " min";
        }

        return (minutos / 60) + " h " + (minutos % 60) + " min";
    }

    private Rango rango(LocalDate desde, LocalDate hasta) {

        LocalDate fin = hasta != null ? hasta : LocalDate.now(LIMA);

        LocalDate inicio = desde != null
                ? desde
                : fin.minusDays(6);

        if (inicio.isAfter(fin)) {
            LocalDate temporal = inicio;
            inicio = fin;
            fin = temporal;
        }

        Instant desdeInstante = inicio.atStartOfDay(LIMA).toInstant();
        Instant hastaInstante = fin.plusDays(1)
                .atStartOfDay(LIMA)
                .toInstant();

        return new Rango(desdeInstante, hastaInstante);
    }

    private record Rango(Instant desde, Instant hasta) {
    }
}
