
package com.veranum.corepago.config;

import com.veranum.corepago.dto.ApiResponse;

import jakarta.servlet.http.HttpServletResponse;

import tools.jackson.databind.json.JsonMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;

import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {


    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("rol");

        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }


    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(
            JsonMapper jsonMapper) {

        BearerTokenAuthenticationEntryPoint delegate =
                new BearerTokenAuthenticationEntryPoint();

        return (request, response, authException) -> {

            delegate.commence(
                    request,
                    response,
                    authException
            );

            int status = response.getStatus();

            String mensaje =
                    status == HttpServletResponse.SC_UNAUTHORIZED
                            ? "Token ausente, invalido o expirado"
                            : "Solicitud de autenticacion invalida";

            ApiResponse<Object> respuesta =
                    new ApiResponse<>(
                            status,
                            mensaje,
                            true,
                            null
                    );

            response.setContentType(
                    MediaType.APPLICATION_JSON_VALUE
            );

            response.setCharacterEncoding(
                    StandardCharsets.UTF_8.name()
            );

            jsonMapper.writeValue(
                    response.getOutputStream(),
                    respuesta
            );
        };
    }


    @Bean
    public AccessDeniedHandler accessDeniedHandler(
            JsonMapper jsonMapper) {

        BearerTokenAccessDeniedHandler delegate =
                new BearerTokenAccessDeniedHandler();

        return (request, response, accessDeniedException) -> {

            delegate.handle(
                    request,
                    response,
                    accessDeniedException
            );

            ApiResponse<Object> respuesta =
                    new ApiResponse<>(
                            HttpServletResponse.SC_FORBIDDEN,
                            "No tienes permisos para realizar esta operacion",
                            true,
                            null
                    );

            response.setContentType(
                    MediaType.APPLICATION_JSON_VALUE
            );

            response.setCharacterEncoding(
                    StandardCharsets.UTF_8.name()
            );

            jsonMapper.writeValue(
                    response.getOutputStream(),
                    respuesta
            );
        };
    }


    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            AuthenticationEntryPoint authenticationEntryPoint,
            AccessDeniedHandler accessDeniedHandler)
            throws Exception {

        http


                .csrf(csrf -> csrf.disable())


                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )


                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                )


                .authorizeHttpRequests(auth -> auth

    .requestMatchers(
        "/swagger-ui.html",
        "/swagger-ui/**",
        "/v3/api-docs/**"
    ).permitAll()

    .requestMatchers(
        HttpMethod.GET,
        "/api/v1/pagos"
    ).hasAnyRole("ADMIN", "RECEPCIONISTA")

    .requestMatchers(
        HttpMethod.GET,
        "/api/v1/pagos/{id}",
        "/api/v1/pagos/reserva/{reservaId}"
    ).hasAnyRole("ADMIN", "RECEPCIONISTA", "CLIENTE")

    .requestMatchers(
        HttpMethod.POST,
        "/api/v1/pagos"
    ).hasAnyRole("ADMIN", "RECEPCIONISTA", "CLIENTE")

    .requestMatchers(
        HttpMethod.PUT,
        "/api/v1/pagos/{id}/estado"
    ).hasAnyRole("ADMIN", "RECEPCIONISTA")

    .requestMatchers(
        HttpMethod.DELETE,
        "/api/v1/pagos/{id}"
    ).hasRole("ADMIN")

    .anyRequest().denyAll()
)

                .oauth2ResourceServer(oauth2 -> oauth2

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )

                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                );

        return http.build();
    }
}
