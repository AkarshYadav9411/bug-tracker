package com.bugtracker.bugflow.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Jwts;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

class JwtServiceTest {
	private static final byte[] KEY_BYTES = "0123456789abcdef0123456789abcdef".getBytes();
	private JwtService jwtService;

	@BeforeEach
	void setUp() {
		jwtService = new JwtService(Base64.getEncoder().encodeToString(KEY_BYTES), java.time.Duration.ofMinutes(15));
	}

	@Test
	void generatedTokenValidatesForItsSubject() {
		var principal = User.withUsername("dev@example.com").password("hash").authorities("ROLE_DEVELOPER").build();
		String token = jwtService.generateToken(principal);

		assertEquals("dev@example.com", jwtService.extractUsername(token));
		assertTrue(jwtService.isTokenValid(token, principal));
		assertFalse(jwtService.isTokenValid(token,
				User.withUsername("other@example.com").password("hash").authorities("ROLE_DEVELOPER").build()));
	}

	@Test
	void expiredAndTamperedTokensAreRejected() {
		var principal = User.withUsername("dev@example.com").password("hash").authorities("ROLE_DEVELOPER").build();
		var key = new SecretKeySpec(KEY_BYTES, "HmacSHA256");
		String expiredToken = Jwts.builder()
				.subject("dev@example.com")
				.issuedAt(Date.from(Instant.now().minusSeconds(120)))
				.expiration(Date.from(Instant.now().minusSeconds(60)))
				.signWith(key)
				.compact();
		String validToken = jwtService.generateToken(principal);

		assertFalse(jwtService.isTokenValid(expiredToken, principal));
		assertFalse(jwtService.isTokenValid(validToken + "tampered", principal));
	}
}
