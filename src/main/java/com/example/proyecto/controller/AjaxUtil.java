package com.example.proyecto.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Respuestas JSON para los formularios enviados por AJAX. Sigue el
 * mismo contrato que la vista de Usuarios:
 * {@code {ok, mensaje}} o {@code {ok, global, campos}}.
 */
public final class AjaxUtil {

    private AjaxUtil() {
    }

    public static boolean esAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equals(
                request.getHeader("X-Requested-With"));
    }

    public static ResponseEntity<Map<String, Object>> ok(String mensaje) {
        return ResponseEntity.ok(
                Map.of("ok", true, "mensaje", mensaje));
    }

    public static ResponseEntity<Map<String, Object>> error(String mensaje) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("ok", false);
        cuerpo.put("global", List.of(
                mensaje != null ? mensaje : "No se pudo completar la operación."));
        cuerpo.put("campos", Map.of());

        return ResponseEntity.badRequest().body(cuerpo);
    }

    public static ResponseEntity<Map<String, Object>> error(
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

        if (globales.isEmpty() && !campos.isEmpty()) {
            globales.add(campos.values().iterator().next());
        }

        cuerpo.put("global", globales);
        cuerpo.put("campos", campos);

        return ResponseEntity.badRequest().body(cuerpo);
    }
}
