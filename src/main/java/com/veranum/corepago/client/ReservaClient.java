package com.veranum.corepago.client;

import com.veranum.corepago.dto.ApiResponse;
import com.veranum.corepago.dto.ReservaResponse;
import com.veranum.corepago.exception.BusinessException;
import com.veranum.corepago.exception.MicroservicioException;
import com.veranum.corepago.exception.ResourceNotFoundException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class ReservaClient {

    private final RestClient restClient;

    public ReservaClient(
            @Qualifier("reservaRestClient") RestClient restClient) {

        this.restClient = restClient;
    }

    public ReservaResponse obtenerReserva(Long id) {

        try {

            ApiResponse<ReservaResponse> respuesta =
                restClient.get()
                    .uri("/api/v1/reservas/{id}", id)
                    .retrieve()
                    .body(
                        new ParameterizedTypeReference<
                            ApiResponse<ReservaResponse>>() {}
                    );

            if (respuesta == null
                    || respuesta.isError()
                    || respuesta.getData() == null
                    || !id.equals(respuesta.getData().getId())) {

                throw new MicroservicioException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta invalida del microservicio de reservas"
                );
            }

            return respuesta.getData();

        } catch (RestClientResponseException ex) {

            throw switch (ex.getStatusCode().value()) {

                case 400 -> new BusinessException(
                    "Solicitud de reserva invalida"
                );

                case 401 -> new MicroservicioException(
                    HttpStatus.UNAUTHORIZED,
                    "El microservicio de reservas rechazo el JWT"
                );

                case 403 -> new AccessDeniedException(
                    "No tienes permisos para acceder a esta reserva"
                );

                case 404 -> new ResourceNotFoundException(
                    "Reserva no encontrada con ID: " + id
                );

                case 503 -> new MicroservicioException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Microservicio de reservas no disponible"
                );

                default -> new MicroservicioException(
                    HttpStatus.BAD_GATEWAY,
                    "Error en la respuesta del microservicio de reservas"
                );
            };

        } catch (ResourceAccessException ex) {

            throw new MicroservicioException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No fue posible comunicarse con el microservicio de reservas"
            );

        } catch (RestClientException ex) {

            throw new MicroservicioException(
                HttpStatus.BAD_GATEWAY,
                "Error de comunicacion con el microservicio de reservas"
            );
        }
    }
}
