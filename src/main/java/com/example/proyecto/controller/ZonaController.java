package com.example.proyecto.controller;

import com.example.proyecto.dto.ZonaForm;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Zona;
import com.example.proyecto.service.CampusService;
import com.example.proyecto.service.EspacioService;
import com.example.proyecto.service.ZonaService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/zonas")
@PreAuthorize("hasAuthority('ZONA_GESTIONAR')")
public class ZonaController {

    private final ZonaService zonaService;
    private final CampusService campusService;
    private final EspacioService espacioService;

    public ZonaController(
            ZonaService zonaService,
            CampusService campusService,
            EspacioService espacioService) {

        this.zonaService = zonaService;
        this.campusService = campusService;
        this.espacioService = espacioService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long editar,
            Model model) {

        List<Zona> zonas = zonaService.listar(campusId);

        ZonaForm form = new ZonaForm();

        if (editar != null) {
            try {
                form = ZonaForm.desde(zonaService.obtener(editar));
            } catch (ResponseStatusException ex) {
                model.addAttribute("error", ex.getReason());
            }
        }

        Map<Long, Long> espaciosPorZona = new HashMap<>();
        Map<Long, Long> libresPorZona = new HashMap<>();

        for (Zona zona : zonas) {
            espaciosPorZona.put(
                    zona.getId(),
                    espacioService.contarPorZona(zona.getId()));

            libresPorZona.put(
                    zona.getId(),
                    espacioService.contarPorZonaYEstado(
                            zona.getId(),
                            EstadoEspacio.LIBRE));
        }

        model.addAttribute("zonas", zonas);
        model.addAttribute("campus", campusService.listar());
        model.addAttribute("tipos", TipoVehiculo.values());
        model.addAttribute("campusId", campusId);
        model.addAttribute("form", form);
        model.addAttribute("espaciosPorZona", espaciosPorZona);
        model.addAttribute("libresPorZona", libresPorZona);

        return "zonas/listar";
    }

    @PostMapping
    public Object crear(
            @Valid @ModelAttribute("form") ZonaForm form,
            BindingResult result,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        if (result.hasErrors()) {
            if (ajax) {
                return AjaxUtil.error(result);
            }

            return error(redirect, result);
        }

        try {
            zonaService.crear(form.toRequest());

            String mensaje = "Zona registrada correctamente.";

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
        }

        return "redirect:/zonas";
    }

    @PostMapping("/{id}/editar")
    public Object actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") ZonaForm form,
            BindingResult result,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        if (result.hasErrors()) {
            if (ajax) {
                return AjaxUtil.error(result);
            }

            return error(redirect, result);
        }

        try {
            zonaService.actualizar(id, form.toRequest());

            String mensaje = "Zona actualizada correctamente.";

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
        }

        return "redirect:/zonas";
    }

    @PostMapping("/{id}/estado")
    public Object cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            zonaService.cambiarEstado(id, activo);

            String mensaje = activo
                    ? "Zona activada correctamente."
                    : "Zona desactivada correctamente.";

            if (ajax) {
                return AjaxUtil.ok(mensaje);
            }

            redirect.addFlashAttribute("mensaje", mensaje);

        } catch (ResponseStatusException ex) {

            if (ajax) {
                return AjaxUtil.error(ex.getReason());
            }

            redirect.addFlashAttribute("error", ex.getReason());
        }

        return "redirect:/zonas";
    }

    private String error(
            RedirectAttributes redirect,
            BindingResult result) {

        redirect.addFlashAttribute(
                "error",
                result.getAllErrors().isEmpty()
                        ? "Datos inválidos."
                        : result.getAllErrors().get(0).getDefaultMessage());

        return "redirect:/zonas";
    }
}
