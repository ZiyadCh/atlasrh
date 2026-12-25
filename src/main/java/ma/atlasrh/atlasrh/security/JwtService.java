package ma.atlasrh.atlasrh.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.atlasrh.atlasrh.employee.entity.Employee;

/**
 * Generates and validates signed JWTs for employee authentication.
 */
@Service
public class JwtService {

  public static final String ROLE_CLAIM = "role";
  public static final String EMAIL_CLAIM = "email";

  private final SecretKey key;
  private final long expirationMs;

  public JwtService(@Value("${app.jwt.secret:}") String secret,
      @Value("${app.jwt.expiration-ms:3600000}") long expirationMs,
      Environment environment) {
    if (secret == null || secret.isBlank()) {
      // Test contexts use an ephemeral key so no secret is committed to the repository.
      if (!isTestProfile(environment)) {
        throw new IllegalStateException("JWT_SECRET must be configured with at least 32 characters");
      }
      this.key = Keys.hmacShaKeyFor(UUID.randomUUID().toString().repeat(2)
          .getBytes(StandardCharsets.UTF_8));
    } else {
      byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
      if (keyBytes.length < 32) {
        throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
      }
      this.key = Keys.hmacShaKeyFor(keyBytes);
    }
    this.expirationMs = expirationMs;
  }

  public String generateToken(Employee employee) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(String.valueOf(employee.getId()))
        .claim(EMAIL_CLAIM, employee.getEmail())
        .claim(ROLE_CLAIM, employee.getRole().name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusMillis(expirationMs)))
        .signWith(key, Jwts.SIG.HS256)
        .compact();
  }

  public Claims parseToken(String token) {
    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  public long getExpirationSeconds() {
    return expirationMs / 1000;
  }

  public String getRoleClaim(Claims claims) {
    return claims.get(ROLE_CLAIM, String.class);
  }

  private boolean isTestProfile(Environment environment) {
    for (String profile : environment.getActiveProfiles()) {
      if ("test".equals(profile)) {
        return true;
      }
    }
    return false;
  }
}
