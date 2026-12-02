package com.example.proyecto.service;

import com.example.proyecto.dto.ZonaRequest;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.model.Campus;
import com.example.proyecto.model.Zona;
import com.example.proyecto.repository.CampusRepository;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.ZonaRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ZonaService {

    private final ZonaRepository zonaRepository;
    private final CampusRepository campusRepository;
    private final TicketRepository ticketRepository;
    private final AuditoriaService auditoriaService;

    public ZonaService(
            ZonaRepository zonaRepository,
            CampusRepository campusRepository,
            TicketRepository ticketRepository,
            AuditoriaService auditoriaService) {

        this.zonaRepository = zonaRepository;
        this.campusRepository = campusRepository;
        this.ticketRepository = ticketRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<Zona> listar(Long campusId) {

        if (campusId == null) {
            return zonaRepository.findAll(
                    Sort.by("campus.nombre", "nombre"));
        }

        return zonaRepository.findByCampusIdOrderByNombreAsc(campusId);
    }

    @Transactional(readOnly = true)
    public List<Zona> listarActivas() {
        return zonaRepository
                .findByActivoTrueAndCampusActivoTrueOrderByCampusNombreAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public Zona obtener(Long id) {
        return zonaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Zona no encontrada."));
    }

    public Zona crear(ZonaRequest request) {

        validarRequest(request);

        Campus campus = campusRepository.findById(request.campusId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campus no encontrado."));

        if (!Boolean.TRUE.equals(campus.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede crear una zona en un campus inactivo.");
        }

        String nombre = request.nombre().trim();

        if (zonaRepository.existsByCampusIdAndNombreIgnoreCase(
                campus.getId(),
                nombre)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una zona con ese nombre en el campus.");
        }

        Zona zona = new Zona();
        zona.setCampus(campus);
        zona.setNombre(nombre);
        zona.setTipoVehiculo(request.tipoVehiculo());
        zona.setActivo(true);

        Zona guardada = zonaRepository.save(zona);

        auditoriaService.registrar(
                "CREAR",
                "ZONA",
                guardada.getId(),
                "Zona creada: " + guardada.getNombre()
                        + " (" + guardada.getTipoVehiculo() + ")");

        return guardada;
    }

    public Zona actualizar(Long id, ZonaRequest request) {

        Zona zona = obtener(id);

        validarRequest(request);

        Campus campus = campusRepository.findById(request.campusId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campus no encontrado."));

        String nombre = request.nombre().trim();

        if (zonaRepository.existsByCampusIdAndNombreIgnoreCaseAndIdNot(
                campus.getId(),
                nombre,
                id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otra zona con ese nombre en el campus.");
        }

        boolean cambiaCampus = !zona.getCampus().getId().equals(campus.getId());
        boolean cambiaTipo = zona.getTipoVehiculo() != request.tipoVehiculo();

        if ((cambiaCampus || cambiaTipo)
                && ticketRepository.existsByEspacioZonaId(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede mover ni cambiar el tipo de una zona con historial de visitas.");
        }

        zona.setCampus(campus);
        zona.setNombre(nombre);
        zona.setTipoVehiculo(request.tipoVehiculo());

        Zona guardada = zonaRepository.save(zona);

        auditoriaService.registrar(
                "ACTUALIZAR",
                "ZONA",
                guardada.getId(),
                "Zona actualizada: " + guardada.getNombre());

        return guardada;
    }

    @Transactional(readOnly = true)
    public long contarPorCampus(Long campusId) {
        return zonaRepository.countByCampusId(campusId);
    }

    public Zona cambiarEstado(Long id, boolean activo) {

        Zona zona = obtener(id);

        if (!activo && ticketRepository.existsByEstadoAndEspacioZonaId(
                EstadoTicket.ACTIVO,
                id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede desactivar una zona con visitas activas.");
        }

        zona.setActivo(activo);

        Zona guardada = zonaRepository.save(zona);

        auditoriaService.registrar(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "ZONA",
                guardada.getId(),
                "Cambio de estado de la zona: " + guardada.getNombre());

        return guardada;
    }

    private void validarRequest(ZonaRequest request) {

        if (request == null
                || request.campusId() == null
                || request.tipoVehiculo() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complete los datos de la zona.");
        }

        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese el nombre de la zona.");
        }
    }
}
