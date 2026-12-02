package com.example.proyecto.service;

import com.example.proyecto.dto.ResultadoBusqueda;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.VehiculoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Búsqueda asistida de garita: localiza un vehículo o su ticket activo
 * por credencial QR, serie/placa o documento del propietario.
 */
@Service
@Transactional(readOnly = true)
public class BusquedaService {

    private final VehiculoRepository vehiculoRepository;
    private final TicketRepository ticketRepository;

    public BusquedaService(
            VehiculoRepository vehiculoRepository,
            TicketRepository ticketRepository) {

        this.vehiculoRepository = vehiculoRepository;
        this.ticketRepository = ticketRepository;
    }

    public Optional<Vehiculo> buscarVehiculo(String consulta) {

        String texto = normalizar(consulta);

        if (texto.isEmpty()) {
            return Optional.empty();
        }

        Optional<Vehiculo> porCredencial =
                vehiculoRepository.findByCodigoQr(texto);

        if (porCredencial.isPresent()) {
            return porCredencial;
        }

        Optional<Vehiculo> porPlaca =
                vehiculoRepository.findBySeriePlacaIgnoreCase(texto);

        if (porPlaca.isPresent()) {
            return porPlaca;
        }

        return vehiculoRepository
                .findByPropietarioDocumentoIgnoreCase(texto)
                .stream()
                .findFirst();
    }

    public Optional<Ticket> buscarTicketActivo(String consulta) {

        String texto = normalizar(consulta);

        if (texto.isEmpty()) {
            return Optional.empty();
        }

        Optional<Ticket> porCodigo = ticketRepository.findByCodigoQr(texto);

        if (porCodigo.isPresent()) {
            return porCodigo.get().getEstado() == EstadoTicket.ACTIVO
                    ? porCodigo
                    : Optional.empty();
        }

        for (Vehiculo vehiculo : vehiculoRepository
                .findByPropietarioDocumentoIgnoreCase(texto)) {

            Optional<Ticket> activo = ticketRepository
                    .findByVehiculoIdAndEstado(
                            vehiculo.getId(),
                            EstadoTicket.ACTIVO);

            if (activo.isPresent()) {
                return activo;
            }
        }

        return buscarVehiculo(texto)
                .flatMap(vehiculo -> ticketRepository
                        .findByVehiculoIdAndEstado(
                                vehiculo.getId(),
                                EstadoTicket.ACTIVO));
    }

    public List<ResultadoBusqueda> buscar(String consulta) {

        String texto = normalizar(consulta);

        if (texto.isEmpty()) {
            return List.of();
        }

        Map<Long, Vehiculo> encontrados = new LinkedHashMap<>();

        vehiculoRepository.findBySeriePlacaContainingIgnoreCase(texto)
                .forEach(vehiculo -> encontrados.putIfAbsent(
                        vehiculo.getId(),
                        vehiculo));

        vehiculoRepository.findByPropietarioDocumentoIgnoreCase(texto)
                .forEach(vehiculo -> encontrados.putIfAbsent(
                        vehiculo.getId(),
                        vehiculo));

        vehiculoRepository.findByCodigoQr(texto)
                .ifPresent(vehiculo -> encontrados.putIfAbsent(
                        vehiculo.getId(),
                        vehiculo));

        ticketRepository.findByCodigoQr(texto)
                .ifPresent(ticket -> encontrados.putIfAbsent(
                        ticket.getVehiculo().getId(),
                        ticket.getVehiculo()));

        return encontrados.values()
                .stream()
                .map(this::aResultado)
                .toList();
    }

    private ResultadoBusqueda aResultado(Vehiculo vehiculo) {

        Optional<Ticket> activo = ticketRepository
                .findByVehiculoIdAndEstado(
                        vehiculo.getId(),
                        EstadoTicket.ACTIVO);

        String estado = activo
                .map(ticket -> "Visita activa: " + ticket.getCodigoQr())
                .orElse("Sin visita activa");

        String nombre = vehiculo.getPropietario().getNombres()
                + " "
                + vehiculo.getPropietario().getApellidos();

        return new ResultadoBusqueda(
                vehiculo.getId(),
                vehiculo.getPropietario().getDocumento(),
                nombre,
                vehiculo.getSeriePlaca() + " (" + vehiculo.getTipo() + ")",
                estado,
                activo.map(Ticket::getCodigoQr).orElse(null));
    }

    private String normalizar(String consulta) {
        return consulta == null ? "" : consulta.trim();
    }
}
