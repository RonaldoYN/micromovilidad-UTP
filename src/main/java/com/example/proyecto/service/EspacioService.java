package com.example.proyecto.service;

import com.example.proyecto.dto.EspacioRequest;
import com.example.proyecto.dto.ResumenDisponibilidad;
import com.example.proyecto.dto.ZonaDisponibilidad;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Espacio;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.EspacioRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.ZonaRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class EspacioService {

    private final EspacioRepository espacioRepository;
    private final ZonaRepository zonaRepository;
    private final TicketRepository ticketRepository;
    private final AuditoriaService auditoriaService;

    public EspacioService(
            EspacioRepository espacioRepository,
            ZonaRepository zonaRepository,
            TicketRepository ticketRepository,
            AuditoriaService auditoriaService) {

        this.espacioRepository = espacioRepository;
        this.zonaRepository = zonaRepository;
        this.ticketRepository = ticketRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<Espacio> listar(Long zonaId) {

        if (zonaId == null) {
            return espacioRepository.buscar(null, null, null);
        }

        return espacioRepository.findByZonaIdOrderByCodigoAsc(zonaId);
    }

    @Transactional(readOnly = true)
    public List<Espacio> buscar(
            Long campusId,
            Long zonaId,
            TipoVehiculo tipo) {

        return espacioRepository.buscar(campusId, zonaId, tipo);
    }

    @Transactional(readOnly = true)
    public Espacio obtener(Long id) {
        return espacioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Espacio no encontrado."));
    }

    public Espacio crear(EspacioRequest request) {

        validarRequest(request);

        Zona zona = zonaRepository.findById(request.zonaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Zona no encontrada."));

        if (!Boolean.TRUE.equals(zona.getActivo())
                || !Boolean.TRUE.equals(zona.getCampus().getActivo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede crear un espacio en una zona o campus inactivo.");
        }

        String codigo = request.codigo().trim();

        if (espacioRepository.existsByZonaIdAndCodigoIgnoreCase(
                zona.getId(),
                codigo)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un espacio con ese código en la zona.");
        }

        Espacio espacio = new Espacio();
        espacio.setZona(zona);
        espacio.setCodigo(codigo);
        espacio.setEstado(EstadoEspacio.LIBRE);

        Espacio guardado = espacioRepository.save(espacio);

        auditoriaService.registrar(
                "CREAR",
                "ESPACIO",
                guardado.getId(),
                "Espacio creado: " + guardado.getCodigo());

        return guardado;
    }

    public Espacio actualizar(Long id, EspacioRequest request) {

        Espacio espacio = obtener(id);

        validarRequest(request);

        Zona zona = zonaRepository.findById(request.zonaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Zona no encontrada."));

        String codigo = request.codigo().trim();

        if (espacioRepository.existsByZonaIdAndCodigoIgnoreCaseAndIdNot(
                zona.getId(),
                codigo,
                id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otro espacio con ese código en la zona.");
        }

        boolean cambiaZona = !espacio.getZona().getId().equals(zona.getId());

        if (cambiaZona && ticketRepository.existsByEspacioId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede mover un espacio que tiene historial de visitas.");
        }

        espacio.setZona(zona);
        espacio.setCodigo(codigo);

        Espacio guardado = espacioRepository.save(espacio);

        auditoriaService.registrar(
                "ACTUALIZAR",
                "ESPACIO",
                guardado.getId(),
                "Espacio actualizado: " + guardado.getCodigo());

        return guardado;
    }

    /**
     * Cambia manualmente el estado, solo entre LIBRE y MANTENIMIENTO.
     * OCUPADO/LIBRE se modifican únicamente al registrar ingreso o
     * salida.
     */
    public Espacio cambiarEstado(Long id, EstadoEspacio nuevoEstado) {

        if (nuevoEstado == null || nuevoEstado == EstadoEspacio.OCUPADO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se permite habilitar o poner en mantenimiento un espacio.");
        }

        Espacio espacio = obtener(id);

        if (espacio.getEstado() == EstadoEspacio.OCUPADO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El espacio está ocupado; registre la salida antes de cambiarlo.");
        }

        if (ticketRepository.existsByEspacioIdAndEstado(
                id,
                EstadoTicket.ACTIVO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El espacio tiene una visita activa.");
        }

        if (espacio.getEstado() == nuevoEstado) {
            return espacio;
        }

        espacio.setEstado(nuevoEstado);

        Espacio guardado = espacioRepository.save(espacio);

        auditoriaService.registrar(
                nuevoEstado == EstadoEspacio.MANTENIMIENTO
                        ? "MANTENIMIENTO"
                        : "HABILITAR",
                "ESPACIO",
                guardado.getId(),
                "Espacio " + guardado.getCodigo()
                        + " en estado " + nuevoEstado);

        return guardado;
    }

    @Transactional(readOnly = true)
    public ResumenDisponibilidad resumenDisponibilidad(
            Long campusId,
            Long zonaId,
            TipoVehiculo tipo) {        Map<EstadoEspacio, Long> conteos = new EnumMap<>(EstadoEspacio.class);

        for (Object[] fila : espacioRepository.contarPorEstado(
                campusId,
                zonaId,
                tipo)) {

            conteos.put(
                    (EstadoEspacio) fila[0],
                    ((Number) fila[1]).longValue());
        }

        long libres = conteos.getOrDefault(EstadoEspacio.LIBRE, 0L);
        long ocupados = conteos.getOrDefault(EstadoEspacio.OCUPADO, 0L);
        long mantenimiento = conteos.getOrDefault(EstadoEspacio.MANTENIMIENTO, 0L);

        long total = libres + ocupados + mantenimiento;
        long capacidad = libres + ocupados;

        int porcentaje = capacidad == 0
                ? 0
                : (int) Math.round(ocupados * 100.0 / capacidad);

        boolean saturado = capacidad > 0 && libres == 0;

        return new ResumenDisponibilidad(
                total,
                libres,
                ocupados,
                mantenimiento,
                porcentaje,
                saturado);
    }

    @Transactional(readOnly = true)
    public List<ZonaDisponibilidad> disponibilidadPorZona(
            Long campusId,
            TipoVehiculo tipo) {

        List<ZonaDisponibilidad> resultado = new ArrayList<>();

        for (Zona zona : zonaRepository.findAll(
                Sort.by("campus.nombre", "nombre"))) {

            if (!Boolean.TRUE.equals(zona.getActivo())
                    || !Boolean.TRUE.equals(zona.getCampus().getActivo())) {
                continue;
            }

            if (campusId != null
                    && !campusId.equals(zona.getCampus().getId())) {
                continue;
            }

            if (tipo != null && zona.getTipoVehiculo() != tipo) {
                continue;
            }

            long libres = espacioRepository.countByZonaIdAndEstado(
                    zona.getId(),
                    EstadoEspacio.LIBRE);

            long ocupados = espacioRepository.countByZonaIdAndEstado(
                    zona.getId(),
                    EstadoEspacio.OCUPADO);

            long mantenimiento = espacioRepository.countByZonaIdAndEstado(
                    zona.getId(),
                    EstadoEspacio.MANTENIMIENTO);

            long total = libres + ocupados + mantenimiento;
            long capacidad = libres + ocupados;

            int porcentaje = capacidad == 0
                    ? 0
                    : (int) Math.round(ocupados * 100.0 / capacidad);

            resultado.add(new ZonaDisponibilidad(
                    zona.getId(),
                    zona.getNombre(),
                    zona.getCampus().getNombre(),
                    zona.getTipoVehiculo(),
                    total,
                    libres,
                    ocupados,
                    mantenimiento,
                    porcentaje));
        }

        return resultado;
    }

    @Transactional(readOnly = true)
    public long contarPorZona(Long zonaId) {
        return espacioRepository.countByZonaId(zonaId);
    }

    @Transactional(readOnly = true)
    public long contarPorZonaYEstado(
            Long zonaId,
            EstadoEspacio estado) {

        return espacioRepository.countByZonaIdAndEstado(zonaId, estado);
    }

    private void validarRequest(EspacioRequest request) {

        if (request == null || request.zonaId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seleccione la zona del espacio.");
        }

        if (request.codigo() == null || request.codigo().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese el código del espacio.");
        }
    }
}
