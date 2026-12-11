package com.example.proyecto.service;

import com.example.proyecto.dto.VehiculoRequest;
import com.example.proyecto.enums.EstadoTicket;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.repository.TicketRepository;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.repository.VehiculoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final TicketRepository ticketRepository;
    private final CodigoQrService codigoQrService;
    private final AuditoriaService auditoriaService;

    public VehiculoService(
            VehiculoRepository vehiculoRepository,
            UsuarioRepository usuarioRepository,
            TicketRepository ticketRepository,
            CodigoQrService codigoQrService,
            AuditoriaService auditoriaService) {

        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.ticketRepository = ticketRepository;
        this.codigoQrService = codigoQrService;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listar() {
        return vehiculoRepository.findAllByOrderBySeriePlacaAsc();
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listarPropios() {

        Usuario propietario = usuarioActual();

        return vehiculoRepository
                .findByPropietarioIdOrderBySeriePlacaAsc(propietario.getId());
    }

    @Transactional(readOnly = true)
    public Long propietarioActualId() {
        return usuarioActual().getId();
    }

    @Transactional(readOnly = true)
    public Vehiculo obtener(Long id) {
        return vehiculoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vehículo no encontrado."));
    }

    @Transactional(readOnly = true)
    public Vehiculo buscarPorSeriePlaca(String seriePlaca) {

        return vehiculoRepository
                .findBySeriePlacaIgnoreCase(normalizarPlaca(seriePlaca))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vehículo no encontrado."));
    }

    public Vehiculo crear(VehiculoRequest request) {
        return crear(null, request);
    }

    /**
     * Registra un vehículo. Si no se indica propietario se usa el
     * usuario autenticado; un administrador puede indicar otro.
     */
    public Vehiculo crear(Long propietarioId, VehiculoRequest request) {

        validarRequest(request);

        Usuario propietario = resolverPropietario(propietarioId);

        String seriePlaca = normalizarPlaca(request.seriePlaca());

        if (vehiculoRepository.existsBySeriePlacaIgnoreCase(seriePlaca)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un vehículo con esa serie o placa.");
        }

        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setPropietario(propietario);
        vehiculo.setTipo(request.tipo());
        vehiculo.setSeriePlaca(seriePlaca);
        vehiculo.setMarca(request.marca().trim());
        vehiculo.setModelo(request.modelo().trim());
        vehiculo.setColor(request.color().trim());
        vehiculo.setActivo(true);
        vehiculo.setCodigoQr(generarCodigoUnico());

        // Si lo registra seguridad en garita ya quedó verificado;
        // si lo pre-registra el alumno queda pendiente.
        vehiculo.setVerificado(esGestor());

        Vehiculo guardado = vehiculoRepository.save(vehiculo);

        auditoriaService.registrar(
                "CREAR",
                "VEHICULO",
                guardado.getId(),
                "Vehículo registrado: " + guardado.getSeriePlaca()
                        + " (" + guardado.getTipo().getEtiqueta() + ")"
                        + (guardado.estaVerificado()
                                ? ""
                                : ", pendiente de verificación"));

        return guardado;
    }

    public Vehiculo actualizar(Long id, VehiculoRequest request) {

        Vehiculo vehiculo = obtener(id);
        verificarPropiedad(vehiculo);
        validarRequest(request);

        String seriePlaca = normalizarPlaca(request.seriePlaca());

        if (vehiculoRepository.existsBySeriePlacaIgnoreCaseAndIdNot(
                seriePlaca,
                id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otro vehículo con esa serie o placa.");
        }

        boolean cambiaIdentidad = vehiculo.getTipo() != request.tipo()
                || !seriePlaca.equalsIgnoreCase(vehiculo.getSeriePlaca());

        if (cambiaIdentidad && ticketRepository.existsByVehiculoIdAndEstado(
                id,
                EstadoTicket.ACTIVO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede cambiar la placa o el tipo con una visita activa.");
        }

        vehiculo.setTipo(request.tipo());
        vehiculo.setSeriePlaca(seriePlaca);
        vehiculo.setMarca(request.marca().trim());
        vehiculo.setModelo(request.modelo().trim());
        vehiculo.setColor(request.color().trim());

        // Si el alumno cambia la placa o el tipo, seguridad debe volver
        // a verificarlo antes del próximo ingreso.
        if (cambiaIdentidad && !esGestor()) {
            vehiculo.setVerificado(false);
        }

        Vehiculo guardado = vehiculoRepository.save(vehiculo);

        auditoriaService.registrar(
                "ACTUALIZAR",
                "VEHICULO",
                guardado.getId(),
                "Vehículo actualizado: " + guardado.getSeriePlaca());

        return guardado;
    }

    public Vehiculo cambiarEstado(Long id, boolean activo) {

        Vehiculo vehiculo = obtener(id);
        verificarPropiedad(vehiculo);

        if (!activo && ticketRepository.existsByVehiculoIdAndEstado(
                id,
                EstadoTicket.ACTIVO)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede inhabilitar un vehículo con una visita activa.");
        }

        vehiculo.setActivo(activo);

        Vehiculo guardado = vehiculoRepository.save(vehiculo);

        auditoriaService.registrar(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "VEHICULO",
                guardado.getId(),
                "Cambio de estado del vehículo: " + guardado.getSeriePlaca());

        return guardado;
    }

    @Transactional(readOnly = true)
    public List<Vehiculo> listarPendientes() {
        return vehiculoRepository.findByVerificadoFalseOrderBySeriePlacaAsc();
    }

    /**
     * Seguridad confirma en garita que el vehículo físico coincide con
     * lo registrado y con el carnet del propietario.
     */
    public Vehiculo verificar(Long id) {

        if (!esGestor()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo seguridad puede verificar vehículos.");
        }

        Vehiculo vehiculo = obtener(id);

        if (vehiculo.estaVerificado()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El vehículo ya está verificado.");
        }

        vehiculo.setVerificado(true);

        Vehiculo guardado = vehiculoRepository.save(vehiculo);

        auditoriaService.registrar(
                "VERIFICAR",
                "VEHICULO",
                guardado.getId(),
                "Vehículo verificado en garita: " + guardado.getSeriePlaca());

        return guardado;
    }

    /**
     * Busca al propietario por código UTP/documento, usuario o correo
     * para que seguridad registre su vehículo en garita.
     */
    @Transactional(readOnly = true)
    public Usuario buscarPropietario(String dato) {

        if (dato == null || dato.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese el código UTP, usuario o correo del propietario.");
        }

        String valor = dato.trim();

        return usuarioRepository.findByDocumentoIgnoreCase(valor)
                .or(() -> usuarioRepository.findByUsernameIgnoreCase(valor))
                .or(() -> usuarioRepository.findByCorreoIgnoreCase(valor))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No existe un usuario con ese código, usuario o correo."));
    }

    /**
     * Regenera la credencial QR del vehículo si se comprometió.
     */
    public Vehiculo regenerarCredencial(Long id) {

        Vehiculo vehiculo = obtener(id);
        verificarPropiedad(vehiculo);

        vehiculo.setCodigoQr(generarCodigoUnico());

        Vehiculo guardado = vehiculoRepository.save(vehiculo);

        auditoriaService.registrar(
                "REGENERAR_QR",
                "VEHICULO",
                guardado.getId(),
                "Credencial QR regenerada: " + guardado.getSeriePlaca());

        return guardado;
    }

    private String generarCodigoUnico() {

        String codigo;

        do {
            codigo = codigoQrService.generar("VEH");
        } while (vehiculoRepository.findByCodigoQr(codigo).isPresent());

        return codigo;
    }

    private Usuario resolverPropietario(Long propietarioId) {

        Usuario actual = usuarioActual();

        if (propietarioId != null && !propietarioId.equals(actual.getId())) {

            if (!esGestor()) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No puede registrar vehículos para otro usuario.");
            }

            actual = usuarioRepository.findById(propietarioId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Propietario no encontrado."));
        }

        if (!Boolean.TRUE.equals(actual.getActivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El propietario del vehículo está inactivo.");
        }

        return actual;
    }

    private void verificarPropiedad(Vehiculo vehiculo) {

        if (esGestor()) {
            return;
        }

        Usuario actual = usuarioActual();

        if (!vehiculo.getPropietario().getId().equals(actual.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puede modificar vehículos de otro usuario.");
        }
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

    /**
     * Administrador o seguridad: pueden registrar y verificar vehículos
     * de cualquier usuario.
     */
    private boolean esGestor() {

        var auth = SecurityContextHolder
                .getContext()
                .getAuthentication();

        return auth != null && auth.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_ADMIN"
                        .equals(autoridad.getAuthority())
                        || "VEHICULO_GESTIONAR"
                        .equals(autoridad.getAuthority()));
    }

    private String normalizarPlaca(String seriePlaca) {

        if (seriePlaca == null || seriePlaca.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese la serie o placa del vehículo.");
        }

        return seriePlaca.trim().toUpperCase(Locale.ROOT);
    }

    private void validarRequest(VehiculoRequest request) {

        if (request == null || request.tipo() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complete los datos del vehículo.");
        }

        if (request.marca() == null || request.marca().isBlank()
                || request.modelo() == null || request.modelo().isBlank()
                || request.color() == null || request.color().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complete marca, modelo y color del vehículo.");
        }
    }
}
