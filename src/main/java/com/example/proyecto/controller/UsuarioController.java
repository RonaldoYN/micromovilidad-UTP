package com.example.proyecto.controller;

import com.example.proyecto.dto.UsuarioRequest;
import com.example.proyecto.dto.UsuarioResponse;
import com.example.proyecto.dto.UsuarioRolRequest;
import com.example.proyecto.dto.UsuarioEstadoRequest;
import com.example.proyecto.enums.Rol;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.service.UsuarioService;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listarUsuarios() {

        return usuarioService.listarUsuarios()
                .stream()
                .map(this::convertirResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtenerUsuario(@PathVariable Long id) {

        return convertirResponse(
                usuarioService.obtenerUsuario(id));
    }

    @GetMapping("/paginado")
    public Map<String, Object> listarPaginado(
            @RequestParam(defaultValue = "") String buscar,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) Rol rol,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int cantidad) {
        var resultado = usuarioService.buscarUsuarios(
                buscar, activo, rol, pagina, cantidad).map(this::convertirResponse);

        return Map.of(
                "contenido", resultado.getContent(),
                "pagina", resultado.getNumber(),
                "cantidad", resultado.getSize(),
                "totalRegistros", resultado.getTotalElements(),
                "totalPaginas", resultado.getTotalPages());
    }

    @PatchMapping("/{id}/rol")
    public UsuarioResponse cambiarRol(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRolRequest request) {
        return convertirResponse(
                usuarioService.cambiarRol(id, request.rol()));
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> registrarUsuario(
            @Valid @RequestBody UsuarioRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(convertirResponse(
                        usuarioService.registrarUsuario(request)));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizarUsuario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRequest request) {

        return convertirResponse(
                usuarioService.actualizarUsuario(id, request));
    }

    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioEstadoRequest request) {

        return convertirResponse(
                usuarioService.cambiarEstado(id, request.activo()));
    }

    private UsuarioResponse convertirResponse(Usuario usuario) {

        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getDocumento(),
                usuario.getUsername(),
                usuario.getActivo(),
                usuario.getRol(),
                usuario.getCreatedAt(),
                usuario.getUpdatedAt());
    }
}
