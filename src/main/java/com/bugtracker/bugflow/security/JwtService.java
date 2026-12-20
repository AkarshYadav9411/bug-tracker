package com.bugtracker.bugflow.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
	private final SecretKey signingKey;
	private final Duration expiration;

	public JwtService(
			@Value("${app.jwt.secret}") String encodedSecret,
			@Value("${app.jwt.expiration:PT15M}") Duration expiration) {
		byte[] keyBytes;
		try {
			keyBytes = Base64.getDecoder().decode(encodedSecret);
		} catch (IllegalArgumentException exception) {
			throw new IllegalStateException("JWT_SECRET must be a Base64-encoded key of at least 32 bytes");
		}
		if (keyBytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET must be a Base64-encoded key of at least 32 bytes");
		}
		if (expiration.isZero() || expiration.isNegative()) {
			throw new IllegalStateException("JWT expiration must be a positive duration");
		}
		this.signingKey = new SecretKeySpec(keyBytes, "HmacSHA256");
		this.expiration = expiration;
	}

	public String generateToken(UserDetails userDetails) {
		Instant issuedAt = Instant.now();
		return Jwts.builder()
				.subject(userDetails.getUsername())
				.issuedAt(Date.from(issuedAt))
				.expiration(Date.from(issuedAt.plus(expiration)))
				.signWith(signingKey)
				.compact();
	}

	public String extractUsername(String token) {
		return extractClaims(token).getSubject();
	}

	public boolean isTokenValid(String token, UserDetails userDetails) {
		try {
			Claims claims = extractClaims(token);
			return claims.getSubject().equals(userDetails.getUsername())
					&& claims.getExpiration().toInstant().isAfter(Instant.now())
					&& userDetails.isEnabled();
		} catch (JwtException | IllegalArgumentException exception) {
			return false;
		}
	}

	public long getExpirationSeconds() {
		return expiration.toSeconds();
	}

	private Claims extractClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
