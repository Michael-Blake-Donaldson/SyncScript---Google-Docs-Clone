package com.syncscript.common.security;

import com.syncscript.users.GlobalRole;
import io.jsonwebtoken.Claims;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    @Test
    void generatesAndParsesAccessToken() {
        JwtService jwtService = new JwtService(
                "dev-secret-change-me-dev-secret-change-me",
                "syncscript",
                15,
                7
        );

        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "user@example.com", GlobalRole.USER);
        Claims claims = jwtService.parseToken(token);

        Assertions.assertEquals(userId.toString(), claims.getSubject());
        Assertions.assertEquals("user@example.com", claims.get("email", String.class));
        Assertions.assertEquals("USER", claims.get("role", String.class));
    }
}
