package com.example.proyecto.controller;

import com.example.proyecto.service.AuditoriaService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/auditoria")
@PreAuthorize("hasAuthority('AUDITORIA_LISTAR')")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "0") int pagina,
            Model model) {
        model.addAttribute(
                "pagina",
                service.listar(pagina));

        return "auditoria/listar";
    }
}
