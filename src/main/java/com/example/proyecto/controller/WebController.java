package com.example.proyecto.controller;

import com.example.proyecto.dto.UsuarioForm;
import com.example.proyecto.enums.Rol;
import com.example.proyecto.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class WebController {

    private final UsuarioService usuarioService;

    public WebController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/")
    public String inicio() {

        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/usuarios")
    public String usuarios(
            @RequestParam(defaultValue = "") String buscar,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) Rol rol,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int cantidad,
            HttpServletRequest request,
            Model model) {

        prepararListado(model, buscar, activo, rol, pagina, cantidad, null, null);

        if (esAjax(request)) {
            return "usuarios/resultados :: resultados";
        }

        return "usuarios/listar";
    }

    @PostMapping("/usuarios")
    public Object registrarUsuario(
            @Valid @ModelAttribute("usuario") UsuarioForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = esAjax(request);

        if (result.hasErrors()) {
            if (ajax) {
                return respuestaInvalida(result);
            }

            model.addAttribute("modalAbierto", true);
            return prepararListado(
                    model, "", null, null, 0, 10, form, null);
        }

        if (form.getRol() != null
                && form.getRol() != Rol.ESTUDIANTE
                && !tienePermiso("USUARIO_ROL")) {

            result.reject(
                    "error.usuario",
                    "Solo un administrador puede crear usuarios con otro rol.");

            if (ajax) {
                return respuestaInvalida(result);
            }

            model.addAttribute("modalAbierto", true);
            return prepararListado(
                    model, "", null, null, 0, 10, form, null);
        }

        try {

            var usuario = usuarioService.registrarUsuario(form.toRequest());

            if (form.getRol() != null
                    && form.getRol() != Rol.ESTUDIANTE) {
                usuarioService.cambiarRol(usuario.getId(), form.getRol());
            }

        } catch (ResponseStatusException e) {

            if (e.getStatusCode() != HttpStatus.CONFLICT
                    && e.getStatusCode() != HttpStatus.BAD_REQUEST) {
                throw e;
            }

            result.reject("error.usuario", e.getReason());

            if (ajax) {
                return respuestaInvalida(result);
            }

            model.addAttribute("modalAbierto", true);
            return prepararListado(
                    model, "", null, null, 0, 10, form, null);
        }

        if (ajax) {
            return respuestaOk("Usuario registrado correctamente.");
        }

        redirect.addFlashAttribute(
                "mensaje",
                "Usuario registrado correctamente.");

        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/editar")
    public Object actualizarUsuario(
            @PathVariable Long id,
            @Valid @ModelAttribute("usuario") UsuarioForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = esAjax(request);

        if (result.hasErrors()) {
            if (ajax) {
                return respuestaInvalida(result);
            }

            model.addAttribute("modalAbierto", true);
            return prepararListado(
                    model, "", null, null, 0, 10, form, id);
        }

        try {

            var usuario = usuarioService.actualizarUsuario(
                    id, form.toRequest());

            if (form.getRol() != null
                    && form.getRol() != usuario.getRol()) {
                usuarioService.cambiarRol(id, form.getRol());
            }

        } catch (ResponseStatusException e) {

            if (e.getStatusCode() != HttpStatus.CONFLICT
                    && e.getStatusCode() != HttpStatus.BAD_REQUEST) {
                throw e;
            }

            result.reject("error.usuario", e.getReason());

            if (ajax) {
                return respuestaInvalida(result);
            }

            model.addAttribute("modalAbierto", true);
            return prepararListado(
                    model, "", null, null, 0, 10, form, id);
        }

        if (ajax) {
            return respuestaOk("Usuario actualizado correctamente.");
        }

        redirect.addFlashAttribute(
                "mensaje",
                "Usuario actualizado correctamente.");

        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/password")
    public Object cambiarPassword(
            @PathVariable Long id,
            @RequestParam String password,
            @RequestParam String confirmacion,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = esAjax(request);

        if (password == null
                || password.length() < 12
                || !password.equals(confirmacion)) {

            String mensaje = "La contraseña debe tener al menos 12 caracteres y "
                    + "coincidir en ambos campos.";

            if (ajax) {
                return respuestaFalla(mensaje);
            }

            redirect.addFlashAttribute("error", mensaje);

            return "redirect:/usuarios";
        }

        try {

            usuarioService.cambiarPassword(id, password);

        } catch (ResponseStatusException e) {

            if (ajax) {
                return respuestaFalla(e.getReason());
            }

            redirect.addFlashAttribute("error", e.getReason());

            return "redirect:/usuarios";
        }

        if (ajax) {
            return respuestaOk("Contraseña actualizada correctamente.");
        }

        redirect.addFlashAttribute(
                "mensaje",
                "Contraseña actualizada correctamente.");

        return "redirect:/usuarios";
    }

    @PostMapping("/usuarios/{id}/estado")
    public Object cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = esAjax(request);

        String mensaje = activo
                ? "Usuario activado correctamente."
                : "Usuario desactivado correctamente.";

        try {

            usuarioService.cambiarEstado(id, activo);

        } catch (ResponseStatusException e) {

            if (ajax) {
                return respuestaFalla(e.getReason());
            }

            redirect.addFlashAttribute("error", e.getReason());

            return "redirect:/usuarios";
        }

        if (ajax) {
            return respuestaOk(mensaje);
        }

        redirect.addFlashAttribute("mensaje", mensaje);

        return "redirect:/usuarios";
    }

    private String prepararListado(
            Model model,
            String buscar,
            Boolean activo,
            Rol rol,
            int pagina,
            int cantidad,
            UsuarioForm form,
            Long accionId) {

        var resultado = usuarioService.buscarUsuarios(
                buscar,
                activo,
                rol,
                pagina,
                cantidad);

        model.addAttribute("usuarios", resultado.getContent());
        model.addAttribute("pagina", resultado);
        model.addAttribute("buscar", buscar);
        model.addAttribute("activo", activo);
        model.addAttribute("rol", rol);

        model.addAttribute("totalUsuarios",
                usuarioService.contarUsuarios());

        model.addAttribute("totalActivos",
                usuarioService.contarActivos());

        model.addAttribute("totalInactivos",
                usuarioService.contarInactivos());

        int inicio = Math.max(0, resultado.getNumber() - 2);
        int fin = Math.min(
                resultado.getTotalPages() - 1,
                resultado.getNumber() + 2);

        model.addAttribute("inicioPagina", inicio);
        model.addAttribute("finPagina", fin);

        if (form != null) {
            model.addAttribute("usuario", form);
        } else if (!model.containsAttribute("usuario")) {
            model.addAttribute("usuario", new UsuarioForm());
        }

        if (!model.containsAttribute("accion")) {
            model.addAttribute(
                    "accion",
                    accionId == null
                            ? "/usuarios"
                            : "/usuarios/" + accionId + "/editar");
        }

        if (!model.containsAttribute("modalAbierto")) {
            model.addAttribute("modalAbierto", false);
        }

        return "usuarios/listar";
    }

    /* ===== Utilidades AJAX ===== */

    private boolean esAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equals(request.getHeader("X-Requested-With"));
    }

    private ResponseEntity<Map<String, Object>> respuestaOk(String mensaje) {
        return ResponseEntity.ok(
                Map.of("ok", true, "mensaje", mensaje));
    }

    private ResponseEntity<Map<String, Object>> respuestaFalla(String mensaje) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", false);
        cuerpo.put("global", List.of(mensaje));
        cuerpo.put("campos", Map.of());

        return ResponseEntity.badRequest().body(cuerpo);
    }

    private ResponseEntity<Map<String, Object>> respuestaInvalida(
            BindingResult result) {
        List<String> globales = new ArrayList<>();
        Map<String, String> campos = new LinkedHashMap<>();

        result.getAllErrors().forEach(error -> {
            if (error instanceof FieldError fieldError) {
                campos.putIfAbsent(
                        fieldError.getField(),
                        fieldError.getDefaultMessage());
            } else {
                globales.add(error.getDefaultMessage());
            }
        });

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", false);
        cuerpo.put("global", globales);
        cuerpo.put("campos", campos);

        return ResponseEntity.badRequest().body(cuerpo);
    }

    private boolean tienePermiso(String permiso) {

        var auth = org.springframework.security.core.context
                .SecurityContextHolder.getContext().getAuthentication();

        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> permiso.equals(a.getAuthority()));
    }
}
