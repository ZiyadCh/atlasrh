package ma.atlasrh.atlasrh.auth.dto;

import ma.atlasrh.atlasrh.employee.entity.Role;

public record LoginResponse(
    String token,
    String type,
    Long id,
    String email,
    Role role,
    long expiresIn) {
}
