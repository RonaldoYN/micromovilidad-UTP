package com.example.proyecto.controller;

import com.example.proyecto.dto.EspacioForm;
import com.example.proyecto.dto.ResumenDisponibilidad;
import com.example.proyecto.enums.EstadoEspacio;
import com.example.proyecto.model.Espacio;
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

import java.util.List;

@Controller
@RequestMapping("/espacios")
@PreAuthorize("hasAuthority('ESPACIO_GESTIONAR')")
public class EspacioController {

    private final EspacioService espacioService;
    private final ZonaService zonaService;

    public EspacioController(
            EspacioService espacioService,
            ZonaService zonaService) {

        this.espacioService = espacioService;
        this.zonaService = zonaService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long zonaId,
            @RequestParam(required = false) Long editar,
            Model model) {

        List<Espacio> espacios = espacioService.listar(zonaId);

        ResumenDisponibilidad resumen =
                espacioService.resumenDisponibilidad(null, zonaId, null);

        EspacioForm form = new EspacioForm();

        if (editar != null) {
            try {
                form = EspacioForm.desde(espacioService.obtener(editar));
            } catch (ResponseStatusException ex) {
                model.addAttribute("error", ex.getReason());
            }
        }

        model.addAttribute("espacios", espacios);
        model.addAttribute("resumen", resumen);
        model.addAttribute("zonas", zonaService.listar(null));
        model.addAttribute("zonaId", zonaId);
        model.addAttribute("form", form);

        return "espacios/listar";
    }

    @PostMapping
    public Object crear(
            @Valid @ModelAttribute("form") EspacioForm form,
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
            espacioService.crear(form.toRequest());

            String mensaje = "Espacio registrado correctamente.";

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

        return "redirect:/espacios";
    }

    @PostMapping("/{id}/editar")
    public Object actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") EspacioForm form,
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
            espacioService.actualizar(id, form.toRequest());

            String mensaje = "Espacio actualizado correctamente.";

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

        return "redirect:/espacios";
    }

    @PostMapping("/{id}/estado")
    public Object cambiarEstado(
            @PathVariable Long id,
            @RequestParam EstadoEspacio estado,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            espacioService.cambiarEstado(id, estado);

            String mensaje = estado == EstadoEspacio.MANTENIMIENTO
                    ? "Espacio enviado a mantenimiento."
                    : "Espacio habilitado correctamente.";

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

        return "redirect:/espacios";
    }

    private String error(
            RedirectAttributes redirect,
            BindingResult result) {

        redirect.addFlashAttribute(
                "error",
                result.getAllErrors().isEmpty()
                        ? "Datos inválidos."
                        : result.getAllErrors().get(0).getDefaultMessage());

        return "redirect:/espacios";
    }
}
