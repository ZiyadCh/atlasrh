package ma.atlasrh.atlasrh.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.entity.Role;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;
import ma.atlasrh.atlasrh.leave.entity.LeaveRequest;
import ma.atlasrh.atlasrh.leave.entity.LeaveRequestStatus;
import ma.atlasrh.atlasrh.leave.entity.LeaveType;
import ma.atlasrh.atlasrh.leave.repository.LeaveRequestRepository;
import ma.atlasrh.atlasrh.leave.repository.LeaveTypeRepository;
import ma.atlasrh.atlasrh.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class JwtAuthenticationIntegrationTest {

  private static final String TEST_SECRET = UUID.randomUUID().toString().repeat(2);

  @DynamicPropertySource
  static void jwtProperties(DynamicPropertyRegistry registry) {
    registry.add("app.jwt.secret", () -> TEST_SECRET);
  }

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private EmployeeRepository employeeRepository;

  @Autowired
  private LeaveTypeRepository leaveTypeRepository;

  @Autowired
  private LeaveRequestRepository leaveRequestRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtService jwtService;

  private Employee rh;
  private Employee manager;
  private Employee employee;

  @BeforeEach
  void setUp() {
    rh = saveEmployee("JWT-RH-001", "Rachid", "Rh", "rh.jwt@atlasrh.ma", Role.RH,
        "Rh@Demo2026", null);
    manager = saveEmployee("JWT-MGR-001", "Mina", "Manager", "manager.jwt@atlasrh.ma",
        Role.MANAGER, "Manager@Demo2026", null);
    employee = saveEmployee("JWT-EMP-001", "Elias", "Employe", "employe.jwt@atlasrh.ma",
        Role.EMPLOYE, "Employe@Demo2026", manager);
  }

  @Test
  void login_shouldReturnSignedTokenWithExpiration() throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"rh.jwt@atlasrh.ma","password":"Rh@Demo2026"}
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.type").value("Bearer"))
        .andExpect(jsonPath("$.id").value(rh.getId()))
        .andExpect(jsonPath("$.email").value("rh.jwt@atlasrh.ma"))
        .andExpect(jsonPath("$.role").value("RH"))
        .andExpect(jsonPath("$.expiresIn").value(3600))
        .andReturn();

    String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    Claims claims = jwtService.parseToken(token);
    assertThat(claims.getSubject()).isEqualTo(String.valueOf(rh.getId()));
    assertThat(claims.get("role", String.class)).isEqualTo("RH");
    assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
  }

  @Test
  void login_shouldReturn401ForInvalidCredentials() throws Exception {
    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"rh.jwt@atlasrh.ma","password":"wrong-password"}
            """))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Invalid email or password"));

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"unknown@atlasrh.ma","password":"Rh@Demo2026"}
            """))
        .andExpect(status().isUnauthorized());

    Employee noPassword = saveEmployee("JWT-NOPWD-001", "No", "Password",
        "nopwd.jwt@atlasrh.ma", Role.EMPLOYE, null, null);
    assertThat(noPassword.getPassword()).isNull();
    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"nopwd.jwt@atlasrh.ma","password":"anything"}
            """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void login_shouldValidateRequestAndWorkForLiquibaseDemoAccounts() throws Exception {
    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"","password":"Rh@Demo2026"}
            """))
        .andExpect(status().isBadRequest());

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"rh.demo@atlasrh.ma","password":"Rh@Demo2026"}
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("RH"));

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"manager.demo@atlasrh.ma","password":"Manager@Demo2026"}
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("MANAGER"));

    mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"employe.demo@atlasrh.ma","password":"Employe@Demo2026"}
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.role").value("EMPLOYE"));
  }

  @Test
  void validToken_shouldAuthorizeByRoleAndIgnoreSpoofedUserIdHeader() throws Exception {
    String rhToken = login(rh.getEmail(), "Rh@Demo2026");
    String employeeToken = login(employee.getEmail(), "Employe@Demo2026");

    mockMvc.perform(get("/api/departement")
        .header("Authorization", "Bearer " + rhToken)
        .header("user-id", employee.getId()))
        .andExpect(status().isOk());

    mockMvc.perform(get("/api/departement")
        .header("Authorization", "Bearer " + employeeToken)
        .header("user-id", rh.getId()))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidTokens_shouldReturn401() throws Exception {
    SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    String expiredToken = new JwtService(TEST_SECRET, -1000, new MockEnvironment())
        .generateToken(rh);
    String wrongSignatureToken = new JwtService(UUID.randomUUID().toString().repeat(2), 60_000,
        new MockEnvironment()).generateToken(rh);
    String unknownEmployeeToken = Jwts.builder()
        .subject("999999")
        .claim("role", "RH")
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 60_000))
        .signWith(key, Jwts.SIG.HS256)
        .compact();
    String roleMismatchToken = Jwts.builder()
        .subject(String.valueOf(employee.getId()))
        .claim("role", "RH")
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 60_000))
        .signWith(key, Jwts.SIG.HS256)
        .compact();

    mockMvc.perform(get("/api/departement"))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(get("/api/departement")
        .header("Authorization", "Bearer not-a-jwt"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.message").value("Invalid or expired token"));

    for (String token : new String[] { expiredToken, wrongSignatureToken, unknownEmployeeToken,
        roleMismatchToken }) {
      mockMvc.perform(get("/api/departement")
          .header("Authorization", "Bearer " + token))
          .andExpect(status().isUnauthorized());
    }
  }

  @Test
  void tokens_shouldEnforceRolePermissionsAndEmployeeScope() throws Exception {
    String rhToken = login(rh.getEmail(), "Rh@Demo2026");
    String managerToken = login(manager.getEmail(), "Manager@Demo2026");
    String employeeToken = login(employee.getEmail(), "Employe@Demo2026");

    mockMvc.perform(get("/api/employee")
        .header("Authorization", "Bearer " + rhToken))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/employee")
        .header("Authorization", "Bearer " + managerToken))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/leave")
        .header("Authorization", "Bearer " + managerToken))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/leave")
        .header("Authorization", "Bearer " + employeeToken))
        .andExpect(status().isForbidden());

    mockMvc.perform(get("/api/leave/my")
        .header("Authorization", "Bearer " + employeeToken))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/leave/my")
        .header("Authorization", "Bearer " + managerToken))
        .andExpect(status().isForbidden());

    LeaveType leaveType = leaveTypeRepository.findAll().stream()
        .filter(type -> "Annuel".equalsIgnoreCase(type.getName()))
        .findFirst()
        .orElseThrow();
    LocalDate startDate = LocalDate.now().plusDays(10);
    mockMvc.perform(post("/api/leave")
        .header("Authorization", "Bearer " + employeeToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"startDate":"%s","endDate":"%s","reason":"JWT test","leaveTypeId":%d}
            """.formatted(startDate, startDate.plusDays(1), leaveType.getId())))
        .andExpect(status().isCreated());

    LeaveRequest created = leaveRequestRepository.findByEmployee_Id(employee.getId()).stream()
        .findFirst()
        .orElseThrow();
    Employee otherEmployee = saveEmployee("JWT-EMP-002", "Sara", "Other",
        "other.jwt@atlasrh.ma", Role.EMPLOYE, "Employe@Demo2026", manager);
    String otherToken = login(otherEmployee.getEmail(), "Employe@Demo2026");

    mockMvc.perform(patch("/api/leave/cancel")
        .header("Authorization", "Bearer " + otherToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"leaveId":%d,"status":"ANNULEE"}
            """.formatted(created.getId())))
        .andExpect(status().isBadRequest())
        .andExpect(content().string("this is not one of your requests"));

    mockMvc.perform(patch("/api/leave/cancel")
        .header("Authorization", "Bearer " + employeeToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"leaveId":%d,"status":"ANNULEE"}
            """.formatted(created.getId())))
        .andExpect(status().isOk());
  }

  private String login(String email, String password) throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"%s","password":"%s"}
            """.formatted(email, password)))
        .andExpect(status().isOk())
        .andReturn();
    return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
  }

  private Employee saveEmployee(String matricule, String firstName, String lastName, String email,
      Role role, String password, Employee managerEmployee) {
    Employee employeeEntity = new Employee();
    employeeEntity.setMatricule(matricule);
    employeeEntity.setFirstName(firstName);
    employeeEntity.setLastName(lastName);
    employeeEntity.setEmail(email);
    employeeEntity.setPoste("Developpeur");
    employeeEntity.setRole(role);
    employeeEntity.setPassword(password == null ? null : passwordEncoder.encode(password));
    employeeEntity.setHireDate(LocalDate.now().minusYears(1));
    employeeEntity.setManager(managerEmployee);
    return employeeRepository.saveAndFlush(employeeEntity);
  }
}
