package com.example.proyecto.controller;

import com.example.proyecto.dto.VehiculoForm;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.model.Usuario;
import com.example.proyecto.model.Vehiculo;
import com.example.proyecto.service.BusquedaService;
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

/**
 * Gestión de vehículos en garita: seguridad registra el vehículo de un
 * alumno que no usa la app y verifica los que el alumno pre-registró.
 */
@Controller
@RequestMapping("/vehiculos")
@PreAuthorize("hasAuthority('VEHICULO_GESTIONAR')")
public class GestionVehiculoController {

    private final VehiculoService vehiculoService;
    private final BusquedaService busquedaService;

    public GestionVehiculoController(
            VehiculoService vehiculoService,
            BusquedaService busquedaService) {

        this.vehiculoService = vehiculoService;
        this.busquedaService = busquedaService;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean pendientes,
            Model model) {

        List<Vehiculo> vehiculos;

        if (!q.isBlank()) {
            vehiculos = busquedaService.buscarVehiculo(q)
                    .map(List::of)
                    .orElse(List.of());

            if (vehiculos.isEmpty()) {
                model.addAttribute(
                        "error",
                        "No se encontró un vehículo con ese dato.");
            }
        } else if (pendientes) {
            vehiculos = vehiculoService.listarPendientes();
        } else {
            vehiculos = vehiculoService.listar();
        }

        model.addAttribute("q", q);
        model.addAttribute("pendientes", pendientes);
        model.addAttribute("vehiculos", vehiculos);
        model.addAttribute("totalPendientes", vehiculoService.listarPendientes().size());
        model.addAttribute("tipos", TipoVehiculo.values());

        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new VehiculoForm());
        }

        return "vehiculos/gestion";
    }

    @PostMapping
    public Object registrar(
            @RequestParam(defaultValue = "") String propietario,
            @Valid @ModelAttribute("form") VehiculoForm form,
            BindingResult result,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        if (result.hasErrors()) {
            String mensaje = result.getAllErrors().get(0).getDefaultMessage();

            if (ajax) {
                return AjaxUtil.error(result);
            }

            redirect.addFlashAttribute("error", mensaje);
            return "redirect:/vehiculos";
        }

        try {
            Usuario dueno = vehiculoService.buscarPropietario(propietario);
            Vehiculo vehiculo = vehiculoService.crear(dueno.getId(), form.toRequest());

            String mensaje = "Vehículo " + vehiculo.getSeriePlaca()
                    + " registrado y verificado para "
                    + dueno.getNombres() + " " + dueno.getApellidos() + ".";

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

        return "redirect:/vehiculos";
    }

    @PostMapping("/{id}/verificar")
    public Object verificar(
            @PathVariable Long id,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        boolean ajax = AjaxUtil.esAjax(request);

        try {
            Vehiculo vehiculo = vehiculoService.verificar(id);

            String mensaje = "Vehículo " + vehiculo.getSeriePlaca()
                    + " verificado. Ya puede ingresar.";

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

        return "redirect:/vehiculos?pendientes=true";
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

        return "redirect:/vehiculos";
    }
}
