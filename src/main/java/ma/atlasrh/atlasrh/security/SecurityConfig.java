package ma.atlasrh.atlasrh.security;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;

@Configuration
public class SecurityConfig {

  @Bean
  public UserDetailsService userDetailsService() {
    return username -> {
      throw new UsernameNotFoundException("Use /api/auth/login with a JWT");
    };
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService,
      EmployeeRepository employeeRepository) {
    return new JwtAuthenticationFilter(jwtService, employeeRepository);
  }

  @Bean
  public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
      JwtAuthenticationFilter jwtAuthenticationFilter) {
    FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(
        jwtAuthenticationFilter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http,
      JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
    return http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()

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
