package com.veranum.corepago.config;

import java.net.URI;
import java.net.http.HttpClient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient reservaRestClient(
            RestClient.Builder builder,
            @Value("${reserva.service.base-url}") String baseUrl) {

        URI destino = URI.create(baseUrl);

        HttpClient httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        return builder.clone()
                .baseUrl(baseUrl)
                .requestFactory(
                    new JdkClientHttpRequestFactory(httpClient)
                )
                .requestInterceptor((request, body, execution) -> {

                    URI uri = request.getURI();

                    if (!destino.getScheme().equalsIgnoreCase(uri.getScheme())
                            || !destino.getHost().equalsIgnoreCase(uri.getHost())
                            || destino.getPort() != uri.getPort()) {

                        throw new AccessDeniedException(
                            "Destino no autorizado para propagar JWT"
                        );
                    }

                    Authentication auth =
                        SecurityContextHolder.getContext()
                            .getAuthentication();

                    if (!(auth instanceof JwtAuthenticationToken jwt)
                            || !auth.isAuthenticated()) {

                        throw new AccessDeniedException(
                            "No existe una autenticacion JWT valida"
                        );
                    }

                    request.getHeaders().setBearerAuth(
                        jwt.getToken().getTokenValue()
                    );

                    return execution.execute(request, body);
                })
                .build();
    }
}
