
package com.veranum.corepago.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtConfigTest {


    private static final String CLAVE_PRUEBA =
            "CLAVE_FICTICIA_SOLO_PARA_TESTS_1234567890";

    private static final String CLAVE_INCORRECTA =
            "OTRA_CLAVE_FICTICIA_PARA_TESTS_9876543210";

    private static final String ISSUER =
            "veranum-coreusuario";

    private static final String RUT_ADMIN =
            "11111111-1";

    private JwtConfig jwtConfig;
    private SecretKey secretKey;
    private JwtDecoder jwtDecoder;


    @BeforeEach
    void setUp() {

        jwtConfig = new JwtConfig();

        secretKey =
                jwtConfig.jwtSecretKey(CLAVE_PRUEBA);

        jwtDecoder =
                jwtConfig.jwtDecoder(secretKey);
    }


    @Test
    @DisplayName("Aceptar JWT válido y correctamente firmado")
    void aceptarJwtValido() throws JOSEException {


        Instant ahora = Instant.now();

        String token = crearToken(
                secretKey,
                ISSUER,
                ahora,
                ahora.plusSeconds(3600)
        );


        Jwt jwt = jwtDecoder.decode(token);

        assertNotNull(jwt);

        assertEquals(
                RUT_ADMIN,
                jwt.getSubject()
        );

        assertEquals(
                "ADMIN",
                jwt.getClaimAsString("rol")
        );

        assertEquals(
                ISSUER,
                jwt.getClaimAsString("iss")
);

        assertTrue(
                jwt.getExpiresAt().isAfter(Instant.now())
        );
    }


    @Test
    @DisplayName("Rechazar JWT firmado con una clave incorrecta")
    void rechazarJwtFirmaIncorrecta() throws JOSEException {

        SecretKey claveIncorrecta =
                jwtConfig.jwtSecretKey(CLAVE_INCORRECTA);

        Instant ahora = Instant.now();

        String token = crearToken(
                claveIncorrecta,
                ISSUER,
                ahora,
                ahora.plusSeconds(3600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    @DisplayName("Rechazar JWT expirado")
    void rechazarJwtExpirado() throws JOSEException {

        Instant ahora = Instant.now();

        String token = crearToken(
                secretKey,
                ISSUER,
                ahora.minusSeconds(600),
                ahora.minusSeconds(300)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }


    @Test
    @DisplayName("Rechazar JWT con emisor no autorizado")
    void rechazarJwtEmisorIncorrecto() throws JOSEException {

        Instant ahora = Instant.now();

        String token = crearToken(
                secretKey,
                "emisor-no-autorizado",
                ahora,
                ahora.plusSeconds(3600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    private String crearToken(
            SecretKey clave,
            String issuer,
            Instant fechaEmision,
            Instant fechaExpiracion
    ) throws JOSEException {

        JWTClaimsSet claims =
                new JWTClaimsSet.Builder()
                        .issuer(issuer)
                        .subject(RUT_ADMIN)
                        .claim("rol", "ADMIN")
                        .issueTime(Date.from(fechaEmision))
                        .expirationTime(Date.from(fechaExpiracion))
                        .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        signedJWT.sign(
                new MACSigner(clave.getEncoded())
        );

        return signedJWT.serialize();
    }
}
