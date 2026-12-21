package tracebook.iam.dto.user;

import java.time.Instant;
import org.springframework.security.oauth2.jwt.Jwt;

public record TokenResponse(
    String accessToken,
    String tokenType,
    Instant expiresAt
) {
    public static TokenResponse from(Jwt jwt) {
        return new TokenResponse(
            jwt.getTokenValue(),
            "Bearer",
            jwt.getExpiresAt()
        );
    }
}
