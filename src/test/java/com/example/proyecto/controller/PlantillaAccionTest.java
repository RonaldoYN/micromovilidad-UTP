package com.example.proyecto.controller;

import com.example.proyecto.dto.CampusForm;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantillaAccionTest {

    private String renderizar(CampusForm form) {

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(new StringTemplateResolver());

        Map<String, Object> variables = new HashMap<>();
        variables.put("form", form);
        variables.put("permisos", Set.of("CAMPUS_GESTIONAR"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockServletContext servletContext = new MockServletContext();

        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);

        IWebExchange exchange = application.buildExchange(request, response);

        WebContext context = new WebContext(
                exchange,
                Locale.getDefault(),
                variables);

        String plantilla = """
                <form th:action="@{${form.id == null ? '/campus' : '/campus/' + form.id + '/editar'}}">
                  <span th:if="${#sets.contains(permisos, 'CAMPUS_GESTIONAR')}">ok</span>
                </form>
                """;

        return engine.process(plantilla, context);
    }

    @Test
    void debeGenerarAccionDeCreacion() {

        String html = renderizar(new CampusForm());

        assertTrue(html.contains("action=\"/campus\""), html);
        assertTrue(html.contains(">ok</span>"), html);
    }

    @Test
    void debeGenerarAccionDeEdicion() {

        CampusForm form = new CampusForm();
        form.setId(7L);

        String html = renderizar(form);

        assertTrue(html.contains("action=\"/campus/7/editar\""), html);
    }
}
