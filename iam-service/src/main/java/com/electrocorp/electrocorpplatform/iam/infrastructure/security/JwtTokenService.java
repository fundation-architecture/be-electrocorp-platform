package com.electrocorp.electrocorpplatform.iam.infrastructure.security;

import com.electrocorp.electrocorpplatform.iam.application.security.TokenService;
import com.electrocorp.electrocorpplatform.iam.domain.model.aggregates.User;
import com.electrocorp.electrocorpplatform.shared.infrastructure.security.JwtTokenValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Emite el JWT (HS256) de la plataforma. La validacion esta en {@link JwtTokenValidator}, que comparten
 * todos los servicios y el API Gateway con el mismo secreto.
 */
@Service
public class JwtTokenService implements TokenService {

    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final JwtTokenValidator jwtTokenValidator;
    private final long expirationSeconds;

    public JwtTokenService(
            JwtTokenValidator jwtTokenValidator,
            @Value("${electrocorp.security.jwt.expiration-seconds:86400}") long expirationSeconds
    ) {
        this.jwtTokenValidator = jwtTokenValidator;
        this.expirationSeconds = expirationSeconds;
    }

    @Override
    public String generateToken(User user) {
        try {
            String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");

            long issuedAt = Instant.now().getEpochSecond();
            long expiresAt = Instant.now().plusSeconds(expirationSeconds).getEpochSecond();
            String payload = "{"
                    + "\"sub\":\"" + user.getId() + "\","
                    + "\"email\":\"" + escapeJson(user.getEmail()) + "\","
                    + "\"iat\":" + issuedAt + ","
                    + "\"exp\":" + expiresAt
                    + "}";
            String body = encode(payload);
            String unsignedToken = header + "." + body;
            return unsignedToken + "." + jwtTokenValidator.sign(unsignedToken);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to generate authentication token.", exception);
        }
    }

    @Override
    public Optional<Long> validateAndGetUserId(String token) {
        return jwtTokenValidator.validateAndGetUserId(token);
    }

    private String encode(String value) {
        return BASE64_URL_ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
