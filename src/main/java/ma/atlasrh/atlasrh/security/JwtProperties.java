package ma.atlasrh.atlasrh.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

  @NotBlank(message = "JWT_SECRET must be configured")
  @Size(min = 32, message = "JWT_SECRET must contain at least 32 characters")
  private String secret;

  @Positive(message = "JWT expiration must be positive")
  private long expiration = 3600000;
}
