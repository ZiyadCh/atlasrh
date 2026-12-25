package ma.atlasrh.atlasrh.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;

/**
 * Authenticates requests carrying a Bearer JWT and binds the employee identity to the request.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtService jwtService;
  private final EmployeeRepository employeeRepository;

  public JwtAuthenticationFilter(JwtService jwtService, EmployeeRepository employeeRepository) {
    this.jwtService = jwtService;
    this.employeeRepository = employeeRepository;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return "POST".equalsIgnoreCase(request.getMethod())
        && "/api/auth/login".equals(request.getServletPath());
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String authorization = request.getHeader("Authorization");
    if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
      filterChain.doFilter(request, response);
      return;
    }

    try {
      Claims claims = jwtService.parseToken(authorization.substring(BEARER_PREFIX.length()));
      Long employeeId = Long.valueOf(claims.getSubject());
      Employee employee = employeeRepository.findById(employeeId)
          .orElseThrow(() -> new JwtException("Unknown employee"));

      String tokenRole = jwtService.getRoleClaim(claims);
      if (!employee.getRole().name().equals(tokenRole)) {
        throw new JwtException("Role changed");
      }

      UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
          employeeId, authorization,
          List.of(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name())));
      SecurityContextHolder.getContext().setAuthentication(authentication);

      filterChain.doFilter(new AuthenticatedEmployeeRequestWrapper(request, employeeId), response);
    } catch (JwtException | IllegalArgumentException ex) {
      SecurityContextHolder.clearContext();
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      response.getWriter().write(
          "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Invalid or expired token\"}");
    }
  }
}
