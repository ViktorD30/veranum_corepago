package com.veranum.corepago.service;

import com.veranum.corepago.client.ReservaClient;
import com.veranum.corepago.dto.PagoRequest;
import com.veranum.corepago.dto.PagoResponse;
import com.veranum.corepago.dto.ReservaResponse;
import com.veranum.corepago.exception.BusinessException;
import com.veranum.corepago.model.Pago;
import com.veranum.corepago.repository.PagoRepository;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PagoServiceTest {

    private final PagoRepository repository =
        mock(PagoRepository.class);

    private final ReservaClient reservaClient =
        mock(ReservaClient.class);

    private final PagoService service =
        new PagoService(repository, reservaClient);

    @Test
    void registrarPagoPropioComoPendiente() {

        when(reservaClient.obtenerReserva(1L))
            .thenReturn(reserva("12345678-9"));

        when(repository.save(any(Pago.class)))
            .thenAnswer(invocation ->
                invocation.getArgument(0)
            );

        PagoResponse resultado = service.crearPago(
            solicitud(90000.0), "12345678-9", "CLIENTE"
        );

        assertEquals("PENDIENTE", resultado.getEstado());
        assertEquals(90000.0, resultado.getMonto());

        verify(repository).save(any(Pago.class));
    }

    @Test
    void rechazarPagoDeReservaAjena() {

        when(reservaClient.obtenerReserva(1L))
            .thenReturn(reserva("98765432-5"));

        assertThrows(
            AccessDeniedException.class,
            () -> service.crearPago(
                solicitud(90000.0),
                "12345678-9",
                "CLIENTE"
            )
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rechazarConsultaPagoAjeno() {

        Pago pago = new Pago();
        pago.setReservaId(1L);

        when(repository.findById(1L))
            .thenReturn(Optional.of(pago));

        when(reservaClient.obtenerReserva(1L))
            .thenReturn(reserva("98765432-5"));

        assertThrows(
            AccessDeniedException.class,
            () -> service.obtenerPorId(
                1L, "12345678-9", "CLIENTE"
            )
        );
    }

    @Test
    void rechazarMontoIncorrecto() {

        when(reservaClient.obtenerReserva(1L))
            .thenReturn(reserva("12345678-9"));

        assertThrows(
            BusinessException.class,
            () -> service.crearPago(
                solicitud(1000.0),
                "12345678-9",
                "CLIENTE"
            )
        );

        verify(repository, never()).save(any(Pago.class));
    }

    private ReservaResponse reserva(String rut) {

        ReservaResponse reserva = new ReservaResponse();

        reserva.setId(1L);
        reserva.setRutUsuario(rut);
        reserva.setCostoTotal(90000.0);
        reserva.setEstado("CONFIRMADA");

        return reserva;
    }

    private PagoRequest solicitud(Double monto) {

        PagoRequest request = new PagoRequest();

        request.setReservaId(1L);
        request.setMonto(monto);
        request.setMetodoPago("DEBITO");

        return request;
    }
}
