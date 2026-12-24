package ma.atlasrh.atlasrh.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import ma.atlasrh.atlasrh.employee.entity.Employee;
import ma.atlasrh.atlasrh.employee.entity.Role;
import ma.atlasrh.atlasrh.employee.repository.EmployeeRepository;
import ma.atlasrh.atlasrh.leave.entity.LeaveRequest;
import ma.atlasrh.atlasrh.leave.entity.LeaveRequestStatus;
import ma.atlasrh.atlasrh.leave.entity.LeaveType;
import ma.atlasrh.atlasrh.leave.repository.LeaveRequestRepository;
import ma.atlasrh.atlasrh.leave.repository.LeaveTypeRepository;

/**
 * Integration tests for the HTTP security rules: unauthenticated requests are rejected with 401,
 * forbidden roles with 403, and allowed roles can reach their endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private EmployeeRepository employeeRepository;

  @Autowired
  private LeaveTypeRepository leaveTypeRepository;

  @Autowired
  private LeaveRequestRepository leaveRequestRepository;

  private Employee rh;
  private Employee manager;
  private Employee employee;

  @BeforeEach
  void setUp() {
    rh = saveEmployee("RH-SEC-001", "Rachid", "Rh", "rh.security@atlasrh.ma", Role.RH, null);
    manager = saveEmployee("MGR-SEC-001", "Mina", "Manager", "manager.security@atlasrh.ma",
        Role.MANAGER, null);
    employee = saveEmployee("EMP-SEC-001", "Elias", "Employe", "employee.security@atlasrh.ma",
        Role.EMPLOYE, manager);
  }

  static Stream<Arguments> unauthenticatedRequests() {
    return Stream.of(
        Arguments.of(get("/api/departement")),
        Arguments.of(get("/api/departement/1")),
        Arguments.of(get("/api/contract")),
        Arguments.of(get("/api/contract/1")),
        Arguments.of(get("/api/employee")),
        Arguments.of(get("/api/employee/1")),
        Arguments.of(json(post("/api/leave"))),
        Arguments.of(get("/api/leave")),
        Arguments.of(get("/api/leave/1")),
        Arguments.of(json(patch("/api/leave"))),
        Arguments.of(json(patch("/api/leave/cancel"))),
        Arguments.of(get("/api/leave/my")),
        Arguments.of(get("/api/leave/balance")),
        Arguments.of(get("/api/leave/team/pending")),
        Arguments.of(get("/api/unknown")));
  }

  static Stream<Arguments> forbiddenRoleRequests() {
    return Stream.of(
        Arguments.of(get("/api/departement"), "EMPLOYE"),
        Arguments.of(get("/api/contract"), "MANAGER"),
        Arguments.of(get("/api/employee"), "EMPLOYE"),
        Arguments.of(json(post("/api/leave")), "MANAGER"),
        Arguments.of(json(post("/api/leave")), "RH"),
        Arguments.of(json(patch("/api/leave/cancel")), "MANAGER"),
        Arguments.of(json(patch("/api/leave/cancel")), "RH"),
        Arguments.of(get("/api/leave/my"), "MANAGER"),
        Arguments.of(get("/api/leave/my"), "RH"),
        Arguments.of(get("/api/leave/balance"), "MANAGER"),
        Arguments.of(get("/api/leave/balance"), "RH"),
        Arguments.of(get("/api/leave/team/pending"), "EMPLOYE"),
        Arguments.of(get("/api/leave/team/pending"), "RH"),
        Arguments.of(get("/api/leave"), "EMPLOYE"),
        Arguments.of(get("/api/leave"), "RH"),
        Arguments.of(get("/api/leave/1"), "EMPLOYE"),
        Arguments.of(get("/api/leave/1"), "RH"),
        Arguments.of(json(patch("/api/leave")), "EMPLOYE"),
        Arguments.of(json(patch("/api/leave")), "RH"));
  }

  @ParameterizedTest
  @MethodSource("unauthenticatedRequests")
  void shouldReturn401WhenUnauthenticated(MockHttpServletRequestBuilder request) throws Exception {
    mockMvc.perform(request)
        .andExpect(status().isUnauthorized());
  }

  @ParameterizedTest
  @MethodSource("forbiddenRoleRequests")
  void shouldReturn403WhenRoleIsNotAllowed(MockHttpServletRequestBuilder request, String role)
      throws Exception {
    mockMvc.perform(request.with(user("user").roles(role)))
        .andExpect(status().isForbidden());
  }

  @Test
  void shouldAllowDocumentationEndpointsWithoutAuthentication() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/swagger-ui/index.html"))
        .andExpect(status().isOk());
  }

  @Test
  void shouldReturn403WhenAuthenticatedRoleHeaderBelongsToAnotherRole() throws Exception {
    mockMvc.perform(get("/api/departement")
        .with(user("rh").roles("RH"))
        .header("user-id", employee.getId()))
        .andExpect(status().isForbidden())
        .andExpect(content().string("No access to departements"));

    mockMvc.perform(get("/api/leave")
        .with(user("manager").roles("MANAGER"))
        .header("user-id", employee.getId()))
        .andExpect(status().isForbidden())
        .andExpect(content().string("No access to leave requests"));

    mockMvc.perform(get("/api/leave/my")
        .with(user("employee").roles("EMPLOYE"))
        .header("user-id", manager.getId()))
        .andExpect(status().isForbidden())
        .andExpect(content().string("No access to employee leaves"));
  }

  @Test
  void shouldReturn403WhenUserHeaderDoesNotMatchAnyEmployee() throws Exception {
    mockMvc.perform(get("/api/departement")
        .with(user("rh").roles("RH"))
        .header("user-id", 999_999L))
        .andExpect(status().isForbidden())
        .andExpect(content().string("Employee not found"));
  }

  @Test
  void shouldAllowRhToAccessHrEndpoints() throws Exception {
    mockMvc.perform(asRh(get("/api/departement")))
        .andExpect(status().isOk());
    mockMvc.perform(asRh(get("/api/departement/with-employees")))
        .andExpect(status().isOk());
    mockMvc.perform(asRh(get("/api/contract")))
        .andExpect(status().isOk());
    mockMvc.perform(asRh(get("/api/contract/employee/{employeeId}", employee.getId())))
        .andExpect(status().isOk());
    mockMvc.perform(asRh(get("/api/employee")))
        .andExpect(status().isOk());
    mockMvc.perform(asRh(get("/api/employee/manager/{managerId}/team", manager.getId())))
        .andExpect(status().isOk());

    String departmentBody = """
        {
          "nom": "Securite",
          "description": "Departement cree par le test de securite"
        }
        """;
    mockMvc.perform(asRh(post("/api/departement"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(departmentBody))
        .andExpect(status().isCreated());
  }

  @Test
  void shouldAllowEmployeeToAccessOwnLeaveEndpoints() throws Exception {
    LeaveType leaveType = findAnnualLeaveType();
    LocalDate startDate = LocalDate.now().plusDays(10);
    LocalDate endDate = startDate.plusDays(1);
    String leaveBody = """
        {
          "startDate": "%s",
          "endDate": "%s",
          "reason": "Test securite",
          "leaveTypeId": %d
        }
        """.formatted(startDate, endDate, leaveType.getId());

    mockMvc.perform(asEmployee(post("/api/leave"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(leaveBody))
        .andExpect(status().isCreated());

    LeaveRequest created = leaveRequestRepository.findByEmployee_Id(employee.getId()).stream()
        .findFirst()
        .orElseThrow();

    mockMvc.perform(asEmployee(get("/api/leave/my")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(created.getId()));
    mockMvc.perform(asEmployee(get("/api/leave/balance")))
        .andExpect(status().isOk());

    String cancelBody = """
        {
          "leaveId": %d,
          "status": "ANNULEE"
        }
        """.formatted(created.getId());
    mockMvc.perform(asEmployee(patch("/api/leave/cancel"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(cancelBody))
        .andExpect(status().isOk());
  }

  @Test
  void shouldAllowManagerToAccessLeaveEndpoints() throws Exception {
    LeaveRequest leaveRequest = savePendingLeaveRequest();

    mockMvc.perform(asManager(get("/api/leave")))
        .andExpect(status().isOk());
    mockMvc.perform(asManager(get("/api/leave/{id}", leaveRequest.getId())))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(leaveRequest.getId()));
    mockMvc.perform(asManager(get("/api/leave/team/pending")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(leaveRequest.getId()));

    String decisionBody = """
        {
          "leaveId": %d,
          "status": "APPROUVEE",
          "managerComment": "Approuve par test securite"
        }
        """.formatted(leaveRequest.getId());
    mockMvc.perform(asManager(patch("/api/leave"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(decisionBody))
        .andExpect(status().isOk());
  }

  private MockHttpServletRequestBuilder asRh(MockHttpServletRequestBuilder request) {
    return request.with(user("rh").roles("RH")).header("user-id", rh.getId());
  }

  private MockHttpServletRequestBuilder asManager(MockHttpServletRequestBuilder request) {
    return request.with(user("manager").roles("MANAGER")).header("user-id", manager.getId());
  }

  private MockHttpServletRequestBuilder asEmployee(MockHttpServletRequestBuilder request) {
    return request.with(user("employee").roles("EMPLOYE")).header("user-id", employee.getId());
  }

  private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request) {
    return request.contentType(MediaType.APPLICATION_JSON).content("{}");
  }

  private Employee saveEmployee(String matricule, String firstName, String lastName, String email,
      Role role, Employee managerEmployee) {
    Employee employeeEntity = new Employee();
    employeeEntity.setMatricule(matricule);
    employeeEntity.setFirstName(firstName);
    employeeEntity.setLastName(lastName);
    employeeEntity.setEmail(email);
    employeeEntity.setPoste("Developpeur");
    employeeEntity.setRole(role);
    employeeEntity.setHireDate(LocalDate.now().minusYears(1));
    employeeEntity.setManager(managerEmployee);
    return employeeRepository.saveAndFlush(employeeEntity);
  }

  private LeaveType findAnnualLeaveType() {
    return leaveTypeRepository.findAll().stream()
        .filter(type -> "Annuel".equalsIgnoreCase(type.getName()))
        .findFirst()
        .orElseThrow();
  }

  private LeaveRequest savePendingLeaveRequest() {
    LeaveType leaveType = findAnnualLeaveType();
    LeaveRequest leaveRequest = new LeaveRequest();
    leaveRequest.setStartDate(LocalDate.now().plusDays(10));
    leaveRequest.setEndDate(LocalDate.now().plusDays(11));
    leaveRequest.setJourTravail(1);
    leaveRequest.setReason("Test securite manager");
    leaveRequest.setStatus(LeaveRequestStatus.EN_ATTENTE);
    leaveRequest.setEmployee(employee);
    leaveRequest.setLeaveType(leaveType);
    return leaveRequestRepository.saveAndFlush(leaveRequest);
  }
}
