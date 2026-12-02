package com.example.proyecto.controller;

import com.example.proyecto.dto.CampusForm;
import com.example.proyecto.model.Campus;
import com.example.proyecto.service.CampusService;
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
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/campus")
@PreAuthorize("hasAuthority('CAMPUS_GESTIONAR')")
public class CampusController {

    private final CampusService campusService;
    private final ZonaService zonaService;

    public CampusController(
            CampusService campusService,
            ZonaService zonaService) {

        this.campusService = campusService;
        this.zonaService = zonaService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long editar,
            Model model) {

        List<Campus> campus = campusService.listar();

        CampusForm form = new CampusForm();

        if (editar != null) {
            try {
                form = CampusForm.desde(campusService.obtener(editar));
            } catch (ResponseStatusException ex) {
                model.addAttribute("error", ex.getReason());
            }
        }

        Map<Long, Long> zonasPorCampus = campus.stream()
                .collect(Collectors.toMap(
                        Campus::getId,
                        c -> zonaService.contarPorCampus(c.getId())));

        model.addAttribute("campus", campus);
        model.addAttribute("form", form);
        model.addAttribute("zonasPorCampus", zonasPorCampus);

        return "campus/listar";
    }

    @PostMapping
    public Object crear(
            @Valid @ModelAttribute("form") CampusForm form,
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
            campusService.crear(form.toRequest());

            String mensaje = "Campus registrado correctamente.";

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

        return "redirect:/campus";
    }

    @PostMapping("/{id}/editar")
    public Object actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") CampusForm form,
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
            campusService.actualizar(id, form.toRequest());

            String mensaje = "Campus actualizado correctamente.";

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

        return "redirect:/campus";
    }

    @PostMapping("/{id}/estado")
    public Object cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            campusService.cambiarEstado(id, activo);

            String mensaje = activo
                    ? "Campus activado correctamente."
                    : "Campus desactivado correctamente.";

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

        return "redirect:/campus";
    }

    private String error(
            RedirectAttributes redirect,
            BindingResult result) {

        redirect.addFlashAttribute(
                "error",
                result.getAllErrors().isEmpty()
                        ? "Datos inválidos."
                        : result.getAllErrors().get(0).getDefaultMessage());

        return "redirect:/campus";
    }
}
