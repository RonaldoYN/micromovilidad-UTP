package com.example.proyecto.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth

                .requestMatchers(
                        "/login",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/error")
                .permitAll()

                // Permisos del frontend
                .requestMatchers(HttpMethod.POST, "/usuarios/*/editar")
                .hasAuthority("USUARIO_EDITAR")

                .requestMatchers(HttpMethod.POST, "/usuarios/*/password")
                .hasAuthority("USUARIO_EDITAR")

                .requestMatchers(HttpMethod.POST, "/usuarios/*/estado")
                .hasAuthority("USUARIO_ESTADO")

                .requestMatchers(HttpMethod.POST, "/usuarios/*/rol")
                .hasAuthority("USUARIO_ROL")

                .requestMatchers(HttpMethod.POST, "/usuarios")
                .hasAuthority("USUARIO_CREAR")

                .requestMatchers(HttpMethod.GET, "/usuarios")
                .hasAuthority("USUARIO_LISTAR")

                // Permisos de la API REST
                .requestMatchers(HttpMethod.GET, "/api/usuarios/**")
                .hasAuthority("USUARIO_LISTAR")

                .requestMatchers(HttpMethod.POST, "/api/usuarios")
                .hasAuthority("USUARIO_CREAR")

                .requestMatchers(HttpMethod.PUT, "/api/usuarios/*")
                .hasAuthority("USUARIO_EDITAR")

                .requestMatchers(HttpMethod.PATCH, "/api/usuarios/*/estado")
                .hasAuthority("USUARIO_ESTADO")

                .requestMatchers(HttpMethod.PATCH, "/api/usuarios/*/rol")
                .hasAuthority("USUARIO_ROL")

                .requestMatchers("/auditoria", "/api/auditoria/**")
                .hasAuthority("AUDITORIA_LISTAR")

                .requestMatchers("/usuarios/**", "/api/**")
                .denyAll()

                .anyRequest().authenticated());

        http.formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll());

        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"));

        http.exceptionHandling(errors -> errors
                .defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new RegexRequestMatcher("^/api/.*$", null)));

        return http.build();
    }
}
