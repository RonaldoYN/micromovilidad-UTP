package com.example.proyecto.service;

import com.example.proyecto.dto.CampusRequest;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.model.Campus;
import com.example.proyecto.repository.CampusRepository;
import com.example.proyecto.repository.TicketRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class CampusService {

    private final CampusRepository campusRepository;
    private final TicketRepository ticketRepository;
    private final AuditoriaService auditoriaService;

    public CampusService(
            CampusRepository campusRepository,
            TicketRepository ticketRepository,
            AuditoriaService auditoriaService) {

        this.campusRepository = campusRepository;
        this.ticketRepository = ticketRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<Campus> listar() {
        return campusRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Campus> listarActivos() {
        return campusRepository.findByActivoTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Campus obtener(Long id) {
        return campusRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campus no encontrado."));
    }

    public Campus crear(CampusRequest request) {

        String nombre = validarNombre(request.nombre());
        String direccion = validarDireccion(request.direccion());

        if (campusRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un campus con ese nombre.");
        }

        Campus campus = new Campus();
        campus.setNombre(nombre);
        campus.setDireccion(direccion);
        campus.setActivo(true);

        Campus guardado = campusRepository.save(campus);

        auditoriaService.registrar(
                "CREAR",
                "CAMPUS",
                guardado.getId(),
                "Campus creado: " + guardado.getNombre());

        return guardado;
    }

    public Campus actualizar(Long id, CampusRequest request) {

        Campus campus = obtener(id);

        String nombre = validarNombre(request.nombre());
        String direccion = validarDireccion(request.direccion());

        if (campusRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otro campus con ese nombre.");
        }

        campus.setNombre(nombre);
        campus.setDireccion(direccion);

        Campus guardado = campusRepository.save(campus);

        auditoriaService.registrar(
                "ACTUALIZAR",
                "CAMPUS",
                guardado.getId(),
                "Campus actualizado: " + guardado.getNombre());

        return guardado;
    }

    public Campus cambiarEstado(Long id, boolean activo) {

        Campus campus = obtener(id);

        if (!activo && ticketRepository
                .existsByEstadoAndEspacioZonaCampusId(
                        EstadoTicket.ACTIVO,
                        id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede desactivar un campus con visitas activas.");
        }

        campus.setActivo(activo);

        Campus guardado = campusRepository.save(campus);

        auditoriaService.registrar(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "CAMPUS",
                guardado.getId(),
                "Cambio de estado del campus: " + guardado.getNombre());

        return guardado;
    }

    private String validarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese el nombre del campus.");
        }

        return nombre.trim();
    }

    private String validarDireccion(String direccion) {

        if (direccion == null || direccion.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese la dirección del campus.");
        }

        return direccion.trim();
    }
}
