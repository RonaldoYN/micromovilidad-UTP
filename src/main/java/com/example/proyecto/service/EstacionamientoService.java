package com.example.proyecto.service;

import com.example.proyecto.dto.IncidenciaRequest;
import com.example.proyecto.dto.IngresoRequest;
import com.example.proyecto.dto.SalidaRequest;
import com.example.proyecto.dto.TicketVista;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.enums.TipoMovimiento;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Movimiento;
import com.example.proyecto.model.Ticket;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.EspacioRepository;
import com.example.proyecto.repository.MovimientoRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.repository.VehiculoRepository;
import com.example.proyecto.repository.ZonaRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Operaciones de garita: ingreso, salida e incidencias. Cada cambio
 * de ticket, espacio y movimiento ocurre en una única transacción.
 */
@Service
@Transactional
public class EstacionamientoService {

    private final VehiculoRepository vehiculoRepository;
    private final ZonaRepository zonaRepository;
    private final EspacioRepository espacioRepository;
    private final TicketRepository ticketRepository;
    private final MovimientoRepository movimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CodigoQrService codigoQrService;
    private final AuditoriaService auditoriaService;

    public EstacionamientoService(
            VehiculoRepository vehiculoRepository,
            ZonaRepository zonaRepository,
            EspacioRepository espacioRepository,
            TicketRepository ticketRepository,
            MovimientoRepository movimientoRepository,
            UsuarioRepository usuarioRepository,
            CodigoQrService codigoQrService,
            AuditoriaService auditoriaService) {

        this.vehiculoRepository = vehiculoRepository;
        this.zonaRepository = zonaRepository;
        this.espacioRepository = espacioRepository;
        this.ticketRepository = ticketRepository;
        this.movimientoRepository = movimientoRepository;
        this.usuarioRepository = usuarioRepository;
        this.codigoQrService = codigoQrService;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Registra un ingreso asignando el primer espacio libre de la zona.
     * El vehículo y el espacio se bloquean para evitar dobles ingresos.
     */
    public Ticket registrarIngreso(IngresoRequest request) {

        validarIngreso(request);

        Vehiculo vehiculo = vehiculoRepository
                .buscarPorIdConBloqueo(request.vehiculoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vehículo no encontrado."));

        if (!Boolean.TRUE.equals(vehiculo.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El vehículo está inhabilitado.");
        }

        if (!vehiculo.estaVerificado()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El vehículo está pendiente de verificación en garita.");
        }

        if (!Boolean.TRUE.equals(vehiculo.getPropietario().getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El propietario del vehículo está inactivo.");
        }

        if (ticketRepository.existsByVehiculoIdAndEstado(
                vehiculo.getId(),
                EstadoTicket.ACTIVO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El vehículo ya tiene una visita activa.");
        }

        Zona zona = zonaRepository.findById(request.zonaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Zona no encontrada."));

        if (!Boolean.TRUE.equals(zona.getActivo())
                || !Boolean.TRUE.equals(zona.getCampus().getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La zona o el campus está inactivo.");
        }

        if (zona.getTipoVehiculo() != vehiculo.getTipo()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La zona seleccionada ("
                            + zona.getTipoVehiculo().getEtiqueta() + ", "
                            + zona.getTipoVehiculo().getEstacionamiento().getEtiqueta()
                            + ") no admite " + vehiculo.getTipo().getEtiqueta() + ".");
        }

        List<Espacio> libres = espacioRepository
                .buscarPorEstadoConBloqueo(
                        zona.getId(),
                        EstadoEspacio.LIBRE,
                        PageRequest.of(0, 1));

        if (libres.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No hay espacios libres en la zona seleccionada.");
        }

        Espacio espacio = libres.get(0);

        if (espacio.getEstado() != EstadoEspacio.LIBRE
                || ticketRepository.existsByEspacioIdAndEstado(
                        espacio.getId(),
                        EstadoTicket.ACTIVO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El espacio acaba de ser ocupado; intente nuevamente.");
        }

        Ticket ticket = new Ticket();
        ticket.setUsuario(vehiculo.getPropietario());
        ticket.setVehiculo(vehiculo);
        ticket.setEspacio(espacio);
        ticket.setCodigoQr(generarCodigoTicket());
        ticket.setFechaHoraIngreso(Instant.now());
        ticket.setEstado(EstadoTicket.ACTIVO);

        Ticket guardado = ticketRepository.save(ticket);

        espacio.setEstado(EstadoEspacio.OCUPADO);
        espacioRepository.save(espacio);

        registrarMovimiento(
                guardado,
                TipoMovimiento.INGRESO,
                "Ingreso a " + zona.getNombre()
                        + ", espacio " + espacio.getCodigo());

        auditoriaService.registrar(
                "INGRESO",
                "TICKET",
                guardado.getId(),
                "Ingreso registrado para " + vehiculo.getSeriePlaca());

        return guardado;
    }

    /**
     * Cierra un ticket activo y libera su espacio.
     */
    public Ticket registrarSalida(SalidaRequest request) {

        if (request == null
                || request.codigoQr() == null
                || request.codigoQr().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese o escanee el código del ticket.");
        }

        Ticket ticket = ticketRepository
                .buscarPorCodigoQrConBloqueo(request.codigoQr().trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe un ticket con ese código."));

        if (ticket.getEstado() != EstadoTicket.ACTIVO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El ticket ya se encuentra cerrado.");
        }

        Espacio espacio = espacioRepository
                .buscarPorIdConBloqueo(ticket.getEspacio().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Espacio del ticket no encontrado."));

        ticket.setFechaHoraSalida(Instant.now());
        ticket.setEstado(EstadoTicket.CERRADO);

        Ticket guardado = ticketRepository.save(ticket);

        espacio.setEstado(EstadoEspacio.LIBRE);
        espacioRepository.save(espacio);

        registrarMovimiento(
                guardado,
                TipoMovimiento.SALIDA,
                "Salida del espacio " + espacio.getCodigo());

        auditoriaService.registrar(
                "SALIDA",
                "TICKET",
                guardado.getId(),
                "Salida registrada para " + guardado.getVehiculo().getSeriePlaca());

        return guardado;
    }

    /**
     * Registra una discrepancia de verificación sin cerrar el ticket
     * ni liberar el espacio.
     */
    public Movimiento registrarIncidencia(
            Long ticketId,
            IncidenciaRequest request) {

        if (request == null
                || request.descripcion() == null
                || request.descripcion().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Describa la incidencia detectada.");
        }

        Ticket ticket = ticketRepository.buscarPorIdConBloqueo(ticketId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ticket no encontrado."));

        if (ticket.getEstado() != EstadoTicket.ACTIVO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo se registran incidencias sobre visitas activas.");
        }

        Movimiento movimiento = registrarMovimiento(
                ticket,
                TipoMovimiento.INCIDENCIA,
                request.descripcion().trim());

        auditoriaService.registrar(
                "INCIDENCIA",
                "TICKET",
                ticket.getId(),
                request.descripcion().trim());

        return movimiento;
    }

    @Transactional(readOnly = true)
    public Ticket buscarTicketActivo(String codigoQr) {

        if (codigoQr == null || codigoQr.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese o escanee el código del ticket.");
        }

        Ticket ticket = ticketRepository.findByCodigoQr(codigoQr.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe un ticket con ese código."));

        if (ticket.getEstado() != EstadoTicket.ACTIVO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El ticket ya se encuentra cerrado.");
        }

        return ticket;
    }

    @Transactional(readOnly = true)
    public List<Ticket> listarTicketsPropios() {

        Usuario usuario = usuarioActual();

        return ticketRepository
                .findByUsuarioIdOrderByFechaHoraIngresoDesc(usuario.getId());
    }

    @Transactional(readOnly = true)
    public List<TicketVista> listarTicketsPropiosVista() {

        return listarTicketsPropios()
                .stream()
                .map(this::aVista)
                .toList();
    }

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(LIMA);

    private TicketVista aVista(Ticket ticket) {

        boolean cerrado = ticket.getFechaHoraSalida() != null;

        String salida = cerrado
                ? FORMATO_FECHA.format(ticket.getFechaHoraSalida())
                : "—";

        String duracion = cerrado
                ? formatearDuracion(Duration.between(
                        ticket.getFechaHoraIngreso(),
                        ticket.getFechaHoraSalida()))
                : "—";

        return new TicketVista(
                ticket.getCodigoQr(),
                ticket.getEspacio().getZona().getCampus().getNombre(),
                ticket.getEspacio().getZona().getNombre(),
                ticket.getEspacio().getCodigo(),
                FORMATO_FECHA.format(ticket.getFechaHoraIngreso()),
                salida,
                duracion,
                ticket.getEstado());
    }

    private String formatearDuracion(Duration duracion) {

        long minutos = Math.max(0, duracion.toMinutes());

        if (minutos < 60) {
            return minutos + " min";
        }

        return (minutos / 60) + " h " + (minutos % 60) + " min";
    }

    private Movimiento registrarMovimiento(
            Ticket ticket,
            TipoMovimiento tipo,
            String descripcion) {

        String username = "SISTEMA";
        Usuario responsable = null;

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (auth != null && auth.getName() != null) {
            username = auth.getName();
            responsable = usuarioRepository
                    .findByUsernameIgnoreCase(username)
                    .orElse(null);
        }

        Movimiento movimiento = new Movimiento();
        movimiento.setTicket(ticket);
        movimiento.setTipo(tipo);
        movimiento.setFechaHora(Instant.now());
        movimiento.setResponsable(responsable);
        movimiento.setResponsableUsername(username);
        movimiento.setDescripcion(descripcion);

        return movimientoRepository.save(movimiento);
    }

    private Usuario usuarioActual() {

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (auth == null || auth.getName() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debe iniciar sesión.");
        }

        return usuarioRepository.findByUsernameIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Debe iniciar sesión."));
    }

    private String generarCodigoTicket() {

        String codigo;

        do {
            codigo = codigoQrService.generar("TCK");
        } while (ticketRepository.findByCodigoQr(codigo).isPresent());

        return codigo;
    }

    private void validarIngreso(IngresoRequest request) {

        if (request == null
                || request.vehiculoId() == null
                || request.zonaId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seleccione el vehículo y la zona.");
        }
    }
}
