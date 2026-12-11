package com.example.proyecto.service;

import com.example.proyecto.model.Usuario;
import com.example.proyecto.repository.UsuarioRepository;
import com.example.proyecto.dto.UsuarioRequest;
import com.example.proyecto.enums.Rol;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.nio.charset.StandardCharsets;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    // Listar usuarios
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll(
                Sort.by(Sort.Direction.ASC, "id"));
    }

    // Buscar usuario
    @Transactional(readOnly = true)
    public Usuario obtenerUsuario(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));
    }

    // Registrar usuario
    @PreAuthorize("hasAuthority('USUARIO_CREAR')")
    public Usuario registrarUsuario(UsuarioRequest request) {

        validarDuplicados(request, null);

        Usuario usuario = new Usuario();

        asignarDatos(usuario, request);

        usuario.setPassword(
                cifrarPassword(request.password()));

        usuario.setRol(Rol.ESTUDIANTE);
        usuario.setActivo(true);

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                "CREAR",
                "USUARIO",
                guardado.getId(),
                "Registro de un nuevo usuario");

        return guardado;
    }

    // Actualizar usuario
    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    public Usuario actualizarUsuario(
            Long id,
            UsuarioRequest request) {
        Usuario usuario = obtenerUsuario(id);

        validarDuplicados(request, id);
        asignarDatos(usuario, request);

        if (request.password() != null) {

            usuario.setPassword(
                    cifrarPassword(request.password()));
        }

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                "ACTUALIZAR",
                "USUARIO",
                guardado.getId(),
                "Actualización de los datos del usuario");

        return guardado;
    }

    // Activar o desactivar usuario
    @PreAuthorize("hasAuthority('USUARIO_ESTADO')")
    public Usuario cambiarEstado(Long id, boolean activo) {

        Usuario usuario = obtenerUsuario(id);

        if (usuario.getRol() == Rol.ADMIN && !activo) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede desactivar un administrador.");
        }

        usuario.setActivo(activo);

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                activo ? "ACTIVAR" : "DESACTIVAR",
                "USUARIO",
                guardado.getId(),
                "Cambio de estado del usuario");

        return guardado;
    }

    @PreAuthorize("hasAuthority('USUARIO_EDITAR')")
    public Usuario cambiarPassword(Long id, String password) {

        Usuario usuario = obtenerUsuario(id);

        usuario.setPassword(cifrarPassword(password));

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                "CAMBIAR_PASSWORD",
                "USUARIO",
                guardado.getId(),
                "Contraseña actualizada");

        return guardado;
    }

    @PreAuthorize("hasAuthority('USUARIO_ROL')")
    public Usuario cambiarRol(Long id, Rol rol) {

        Usuario usuario = obtenerUsuario(id);

        if (usuario.getRol() == Rol.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede modificar el rol de un administrador.");
        }

        usuario.setRol(rol);

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                "CAMBIAR_ROL",
                "USUARIO",
                guardado.getId(),
                "Nuevo rol asignado: " + rol.name());

        return guardado;
    }

    @Transactional(readOnly = true)
    public Page<Usuario> buscarUsuarios(
            String buscar,
            Boolean activo,
            Rol rol,
            int pagina,
            int cantidad) {
        int paginaValida = Math.max(pagina, 0);
        int cantidadValida = Math.min(Math.max(cantidad, 1), 100);

        PageRequest pageable = PageRequest.of(
                paginaValida,
                cantidadValida,
                Sort.by(Sort.Direction.ASC, "id"));

        return usuarioRepository.buscarUsuarios(
                buscar == null ? "" : buscar.trim(),
                activo,
                rol,
                pageable);
    }

    @Transactional(readOnly = true)
    public long contarUsuarios() {
        return usuarioRepository.count();
    }

    @Transactional(readOnly = true)
    public long contarActivos() {
        return usuarioRepository.countByActivoTrue();
    }

    @Transactional(readOnly = true)
    public long contarInactivos() {
        return usuarioRepository.countByActivoFalse();
    }

    private String cifrarPassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ingrese una contraseña de al menos 12 caracteres y máximo 72 bytes.");
        }

        return passwordEncoder.encode(password);
    }

    // Asignar datos
    private void asignarDatos(Usuario usuario, UsuarioRequest request) {

        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setCorreo(request.correo().trim().toLowerCase());
        usuario.setDocumento(request.documento().trim().toUpperCase());
        usuario.setUsername(request.username().trim().toLowerCase());
    }

    // Validar duplicados
    private void validarDuplicados(UsuarioRequest request, Long id) {

        String correo = request.correo().trim();
        String username = request.username().trim();

        boolean correoExiste = id == null
                ? usuarioRepository.existsByCorreoIgnoreCase(correo)
                : usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id);

        boolean usernameExiste = id == null
                ? usuarioRepository.existsByUsernameIgnoreCase(username)
                : usuarioRepository.existsByUsernameIgnoreCaseAndIdNot(username, id);

        String documento = request.documento().trim();

        boolean documentoExiste = id == null
                ? usuarioRepository.existsByDocumentoIgnoreCase(documento)
                : usuarioRepository.existsByDocumentoIgnoreCaseAndIdNot(documento, id);

        if (documentoExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El documento o código UTP ya está registrado.");
        }

        if (correoExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El correo electrónico ya está registrado.");
        }

        if (usernameExiste) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El nombre de usuario ya está registrado.");
        }
    }
}
