package com.veranum.corepago.config;

import com.veranum.corepago.controller.PagoController;
import com.veranum.corepago.service.PagoService;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = PagoController.class,
    properties = "jwt.secret=CLAVE_FICTICIA_SOLO_PARA_TESTS_1234567890"
)
@Import({SecurityConfig.class, JwtConfig.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecretKey secretKey;

    @MockitoBean
    private PagoService pagoService;

    private static final String URL = "/api/v1/pagos";

    @Test
    void rechazarSolicitudSinJwt() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));

        verifyNoInteractions(pagoService);
    }

    @Test
    void permitirListadoAdmin() throws Exception {

        when(pagoService.obtenerTodos())
                .thenReturn(List.of());

        mockMvc.perform(
            get(URL).header(
                HttpHeaders.AUTHORIZATION, bearer("ADMIN")
            )
        ).andExpect(status().isOk());

        verify(pagoService).obtenerTodos();
    }

    @Test
    void impedirListadoCliente() throws Exception {

        mockMvc.perform(
            get(URL).header(
                HttpHeaders.AUTHORIZATION, bearer("CLIENTE")
            )
        ).andExpect(status().isForbidden());

        verifyNoInteractions(pagoService);
    }

    @Test
    void permitirConsultaIndividualCliente() throws Exception {

        mockMvc.perform(
            get(URL + "/1").header(
                HttpHeaders.AUTHORIZATION, bearer("CLIENTE")
            )
        ).andExpect(status().isOk());

        verify(pagoService).obtenerPorId(
            1L, "12345678-9", "CLIENTE"
        );
    }

    @Test
    void impedirConfirmacionPagoCliente() throws Exception {

        mockMvc.perform(
            put(URL + "/1/estado")
                .header(HttpHeaders.AUTHORIZATION, bearer("CLIENTE"))
                .contentType("application/json")
                .content("{\"estado\":\"PAGADO\"}")
        ).andExpect(status().isForbidden());

        verifyNoInteractions(pagoService);
    }

    @Test
    void impedirEliminacionRecepcionista() throws Exception {

        mockMvc.perform(
            delete(URL + "/1").header(
                HttpHeaders.AUTHORIZATION, bearer("RECEPCIONISTA")
            )
        ).andExpect(status().isForbidden());

        verifyNoInteractions(pagoService);
    }

    private String bearer(String rol) throws Exception {

        Instant ahora = Instant.now();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .issuer("veranum-coreusuario")
            .subject("12345678-9")
            .claim("rol", rol)
            .issueTime(Date.from(ahora))
            .expirationTime(
                Date.from(ahora.plusSeconds(3600))
            )
            .build();

        SignedJWT jwt = new SignedJWT(
            new JWSHeader(JWSAlgorithm.HS256),
            claims
        );

        jwt.sign(new MACSigner(secretKey.getEncoded()));

        return "Bearer " + jwt.serialize();
    }
}
