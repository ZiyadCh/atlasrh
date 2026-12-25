package ma.atlasrh.atlasrh.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.atlasrh.atlasrh.employee.entity.Employee;

@Service
public class JwtService {

  private final SecretKey signingKey;
  private final long expiration;

  public JwtService(JwtProperties properties) {
    this.signingKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    this.expiration = properties.getExpiration();
  }

  public String generateToken(Employee employee) {
    Date now = new Date();
    Date expiry = new Date(now.getTime() + expiration);
    return Jwts.builder()
        .subject(employee.getEmail())
        .claim("employeeId", employee.getId())
        .claim("role", employee.getRole().name())
        .issuedAt(now)
        .expiration(expiry)
        .signWith(signingKey, Jwts.SIG.HS256)
        .compact();
  }

  public Claims parseToken(String token) throws JwtException {
    return Jwts.parser()
        .verifyWith(signingKey)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  public boolean isValid(String token) {
    try {
      parseToken(token);
      return true;
    } catch (JwtException | IllegalArgumentException ex) {
      return false;
    }
  }
}
