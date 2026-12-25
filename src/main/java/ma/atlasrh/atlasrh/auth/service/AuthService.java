package ma.atlasrh.atlasrh.auth.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import ma.atlasrh.atlasrh.auth.dto.LoginRequest;
import ma.atlasrh.atlasrh.auth.dto.LoginResponse;
import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;
import ma.atlasrh.atlasrh.security.JwtProperties;
import ma.atlasrh.atlasrh.security.JwtService;

@Service
public class AuthService {

  private final EmployeeRepository employeeRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final JwtProperties jwtProperties;

  public AuthService(EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder,
      JwtService jwtService, JwtProperties jwtProperties) {
    this.employeeRepository = employeeRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.jwtProperties = jwtProperties;
  }

  public LoginResponse login(LoginRequest request) {
    Employee employee = employeeRepository.findByEmailIgnoreCase(request.email().trim())
        .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));

    if (employee.getPassword() == null
        || !passwordEncoder.matches(request.password(), employee.getPassword())) {
      throw new BadCredentialsException("Email ou mot de passe incorrect");
    }

    String token = jwtService.generateToken(employee);
    return new LoginResponse(token, "Bearer", jwtProperties.getExpiration() / 1000, employee.getRole());
  }
}
