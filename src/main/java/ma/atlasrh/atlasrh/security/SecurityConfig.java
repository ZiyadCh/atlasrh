package ma.atlasrh.atlasrh.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

            .requestMatchers("/api/departement/**", "/api/contract/**", "/api/employee/**")
            .hasRole("RH")

            .requestMatchers(HttpMethod.POST, "/api/leave")
            .hasRole("EMPLOYE")
            .requestMatchers(HttpMethod.PATCH, "/api/leave/cancel")
            .hasRole("EMPLOYE")
            .requestMatchers(HttpMethod.GET, "/api/leave/my", "/api/leave/balance")
            .hasRole("EMPLOYE")

            .requestMatchers(HttpMethod.GET, "/api/leave/team/pending")
            .hasRole("MANAGER")
            .requestMatchers(HttpMethod.GET, "/api/leave", "/api/leave/*")
            .hasRole("MANAGER")
            .requestMatchers(HttpMethod.PATCH, "/api/leave")
            .hasRole("MANAGER")

            .anyRequest().authenticated())
        .exceptionHandling(ex -> ex
            .authenticationEntryPoint((request, response, e) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
            .accessDeniedHandler((request, response, e) -> response.sendError(HttpServletResponse.SC_FORBIDDEN)))
        .build();
  }
}
