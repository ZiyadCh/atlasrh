package ma.atlasrh.atlasrh.auth.service;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ma.atlasrh.atlasrh.auth.dto.LoginRequest;
import ma.atlasrh.atlasrh.auth.dto.LoginResponse;
import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;
import ma.atlasrh.atlasrh.security.JwtService;

@Service
@RequiredArgsConstructor
public class AuthService {

  private final EmployeeRepository employeeRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public LoginResponse login(LoginRequest request) {
    Employee employee = employeeRepository.findByEmail(request.email())
        .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

    if (employee.getPassword() == null
        || !passwordEncoder.matches(request.password(), employee.getPassword())) {
      throw new BadCredentialsException("Invalid email or password");
    }

    return new LoginResponse(
        jwtService.generateToken(employee),
        "Bearer",
        employee.getId(),
        employee.getEmail(),
        employee.getRole(),
        jwtService.getExpirationSeconds());
  }
}
