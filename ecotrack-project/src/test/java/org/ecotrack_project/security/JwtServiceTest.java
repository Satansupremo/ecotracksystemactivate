package org.ecotrack_project.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.ecotrack_project.entity.UsuarioEntity;
import org.ecotrack_project.enums.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtServiceTest {

    @Test
    void generarTokenIncluyeNombreYApellidoDelUsuario() {
        String secreto = Base64.getEncoder().encodeToString(new byte[32]);
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", secreto);
        ReflectionTestUtils.setField(jwtService, "expiration", 3_600_000L);

        UsuarioEntity usuario = UsuarioEntity.builder()
                .idUsuario(15)
                .username("administrador")
                .nombre("Eduardo")
                .apellido("Cisneros Luna")
                .rol(Rol.ADMINISTRADOR)
                .estado(true)
                .build();

        String token = jwtService.generarToken(new UsuarioDetails(usuario));
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("Eduardo", claims.get("nombre", String.class));
        assertEquals("Cisneros Luna", claims.get("apellido", String.class));
    }
}
