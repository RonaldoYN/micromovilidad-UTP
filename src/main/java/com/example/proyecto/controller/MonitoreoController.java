package com.example.proyecto.controller;

import com.example.proyecto.dto.ResumenDisponibilidad;
import com.example.proyecto.dto.ZonaDisponibilidad;
import com.example.proyecto.enums.TipoVehiculo;
import com.example.proyecto.service.CampusService;
import com.example.proyecto.service.EspacioService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@PreAuthorize("hasAuthority('DISPONIBILIDAD_LISTAR')")
public class MonitoreoController {

    private final EspacioService espacioService;
    private final CampusService campusService;

    public MonitoreoController(
            EspacioService espacioService,
            CampusService campusService) {

        this.espacioService = espacioService;
        this.campusService = campusService;
    }

    @GetMapping("/monitoreo")
    public String monitoreo(
            @RequestParam(required = false) Long campusId,
            Model model) {

        ResumenDisponibilidad resumen =
                espacioService.resumenDisponibilidad(campusId, null, null);

        model.addAttribute("resumen", resumen);
        model.addAttribute("libres", resumen.libres());
        model.addAttribute("ocupados", resumen.ocupados());
        model.addAttribute("mantenimiento", resumen.mantenimiento());
        model.addAttribute("porcentaje", resumen.porcentajeOcupacion());
        model.addAttribute("saturado", resumen.saturado());
        model.addAttribute("espacios", espacioService.buscar(campusId, null, null));
        model.addAttribute("campus", campusService.listarActivos());
        model.addAttribute("campusId", campusId);

        return "monitoreo/index";
    }

    @GetMapping("/disponibilidad")
    public String disponibilidad(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) TipoVehiculo tipo,
            Model model) {

        List<ZonaDisponibilidad> zonas =
                espacioService.disponibilidadPorZona(campusId, tipo);

        model.addAttribute("zonas", zonas);
        model.addAttribute("campus", campusService.listarActivos());
        model.addAttribute("campusId", campusId);
        model.addAttribute("tipo", tipo);
        model.addAttribute("tipos", TipoVehiculo.values());

        return "monitoreo/disponibilidad";
    }
}
