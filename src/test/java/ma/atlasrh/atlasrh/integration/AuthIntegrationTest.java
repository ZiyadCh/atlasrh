package ma.atlasrh.atlasrh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.entity.Role;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;
import ma.atlasrh.atlasrh.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private EmployeeRepository employeeRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtService jwtService;

  private Employee rh;

  @BeforeEach
  void setUp() {
    rh = new Employee();
    rh.setMatricule("RH-AUTH-001");
    rh.setFirstName("Rachid");
    rh.setLastName("Rh");
    rh.setEmail("rh.auth@atlasrh.ma");
    rh.setPoste("Responsable RH");
    rh.setRole(Role.RH);
    rh.setPassword(passwordEncoder.encode("rh-secret-123"));
    rh.setHireDate(LocalDate.now().minusYears(2));
    rh = employeeRepository.saveAndFlush(rh);
  }

  @Test
  void shouldCreateEmployeeWithHashedPasswordAndLogin() throws Exception {
    String token = jwtService.generateToken(rh);
    String body = """
        {
          "matricule": "EMP-AUTH-001",
          "firstName": "Sara",
          "lastName": "Alami",
          "email": "sara.auth@atlasrh.ma",
          "poste": "Developpeuse",
          "role": "EMPLOYE",
          "hireDate": "2024-01-01",
          "password": "employee-secret-123"
        }
        """;

    mockMvc.perform(post("/api/employee")
        .header("user-id", rh.getId())
        .header("Authorization", "Bearer " + token)
        .contentType(MediaType.APPLICATION_JSON)
        .content(body))
        .andExpect(status().isCreated());

    Employee created = employeeRepository.findByEmailIgnoreCase("sara.auth@atlasrh.ma").orElseThrow();
    assertThat(created.getRole()).isEqualTo(Role.EMPLOYE);
    assertThat(created.getPassword()).isNotEqualTo("employee-secret-123");
    assertThat(created.getPassword()).startsWith("$2");
    assertThat(passwordEncoder.matches("employee-secret-123", created.getPassword())).isTrue();

    String loginBody = """
        {
          "email": "sara.auth@atlasrh.ma",
          "password": "employee-secret-123"
        }
        """;

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(loginBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").isNotEmpty())
        .andExpect(jsonPath("$.role").value("EMPLOYE"));
  }

  @Test
  void shouldRejectLoginWithWrongPassword() throws Exception {
    String body = """
        {
          "email": "rh.auth@atlasrh.ma",
          "password": "wrong-password"
        }
        """;

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectProtectedEndpointWithoutToken() throws Exception {
    mockMvc.perform(post("/api/departement")
        .header("user-id", rh.getId())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"nom\":\"Test\",\"description\":\"Test\"}"))
        .andExpect(status().isUnauthorized());
  }
}
