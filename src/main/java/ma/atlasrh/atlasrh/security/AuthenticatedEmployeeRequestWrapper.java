package ma.atlasrh.atlasrh.security;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

/**
 * Overrides the legacy user-id header with the authenticated employee ID from the JWT,
 * so client-supplied values cannot impersonate another employee.
 */
public class AuthenticatedEmployeeRequestWrapper extends HttpServletRequestWrapper {

  private static final String USER_ID_HEADER = "user-id";

  private final Long employeeId;

  public AuthenticatedEmployeeRequestWrapper(HttpServletRequest request, Long employeeId) {
    super(request);
    this.employeeId = employeeId;
  }

  @Override
  public String getHeader(String name) {
    if (USER_ID_HEADER.equalsIgnoreCase(name)) {
      return String.valueOf(employeeId);
    }
    return super.getHeader(name);
  }

  @Override
  public Enumeration<String> getHeaders(String name) {
    if (USER_ID_HEADER.equalsIgnoreCase(name)) {
      return Collections.enumeration(List.of(String.valueOf(employeeId)));
    }
    return super.getHeaders(name);
  }

  @Override
  public Enumeration<String> getHeaderNames() {
    Set<String> names = new LinkedHashSet<>();
    Enumeration<String> original = super.getHeaderNames();
    while (original.hasMoreElements()) {
      String name = original.nextElement();
      if (!USER_ID_HEADER.equalsIgnoreCase(name)) {
        names.add(name);
      }
    }
    names.add(USER_ID_HEADER);
    return Collections.enumeration(names);
  }
}
