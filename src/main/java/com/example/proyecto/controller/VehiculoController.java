package com.example.proyecto.controller;

import com.example.proyecto.dto.VehiculoForm;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.service.VehiculoService;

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
@RequestMapping("/mis-vehiculos")
@PreAuthorize("hasAuthority('VEHICULO_PROPIO')")
public class VehiculoController {

    private final VehiculoService vehiculoService;

    public VehiculoController(VehiculoService vehiculoService) {
        this.vehiculoService = vehiculoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) Long editar,
            Model model) {

        List<Vehiculo> vehiculos = vehiculoService.listarPropios();

        VehiculoForm form = new VehiculoForm();

        if (editar != null) {
            try {
                Vehiculo vehiculo = vehiculoService.obtener(editar);

                if (!vehiculo.getPropietario().getId().equals(
                        vehiculoService.propietarioActualId())) {

                    model.addAttribute(
                            "error",
                            "No puede editar vehículos de otro usuario.");
                } else {
                    form = VehiculoForm.desde(vehiculo);
                }

            } catch (ResponseStatusException ex) {
                model.addAttribute("error", ex.getReason());
            }
        }

        model.addAttribute("vehiculos", vehiculos);
        model.addAttribute("tipos", TipoVehiculo.values());
        model.addAttribute("form", form);

        return "vehiculos/listar";
    }

    @PostMapping
    public Object crear(
            @Valid @ModelAttribute("form") VehiculoForm form,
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
            vehiculoService.crear(form.toRequest());

            String mensaje = "Vehículo registrado correctamente.";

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

        return "redirect:/mis-vehiculos";
    }

    @PostMapping("/{id}/editar")
    public Object actualizar(
            @PathVariable Long id,
            @Valid @ModelAttribute("form") VehiculoForm form,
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
            vehiculoService.actualizar(id, form.toRequest());

            String mensaje = "Vehículo actualizado correctamente.";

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

        return "redirect:/mis-vehiculos";
    }

    @PostMapping("/{id}/estado")
    public Object cambiarEstado(
            @PathVariable Long id,
            @RequestParam boolean activo,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            vehiculoService.cambiarEstado(id, activo);

            String mensaje = activo
                    ? "Vehículo habilitado correctamente."
                    : "Vehículo inhabilitado correctamente.";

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

        return "redirect:/mis-vehiculos";
    }

    @PostMapping("/{id}/qr")
    public Object regenerarCredencial(
            @PathVariable Long id,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            vehiculoService.regenerarCredencial(id);

            String mensaje = "Credencial QR regenerada correctamente.";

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

        return "redirect:/mis-vehiculos";
    }

    private String error(
            RedirectAttributes redirect,
            BindingResult result) {

        redirect.addFlashAttribute(
                "error",
                result.getAllErrors().isEmpty()
                        ? "Datos inválidos."
                        : result.getAllErrors().get(0).getDefaultMessage());

        return "redirect:/mis-vehiculos";
    }
}
