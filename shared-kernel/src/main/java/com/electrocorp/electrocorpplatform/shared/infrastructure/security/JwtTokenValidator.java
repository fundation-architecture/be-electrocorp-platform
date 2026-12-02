package com.electrocorp.electrocorpplatform.shared.infrastructure.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Valida la firma HS256 y la expiracion del JWT que emite iam-service. Todos los servicios comparten el
 * secreto (JWT_SECRET), por lo que cada uno puede validar el token sin llamar a IAM.
 */
@Component
public class JwtTokenValidator {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
    private static final Pattern SUBJECT_PATTERN = Pattern.compile("\"sub\"\\s*:\\s*\"(\\d+)\"");
    private static final Pattern EXPIRATION_PATTERN = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)");

    private final String secret;

    public JwtTokenValidator(
            @Value("${electrocorp.security.jwt.secret:electrocorp-development-jwt-secret-change-me}") String secret
    ) {
        this.secret = secret;
    }

    public Optional<Long> validateAndGetUserId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }

            String unsignedToken = parts[0] + "." + parts[1];
            if (!MessageDigest.isEqual(
                    sign(unsignedToken).getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }

            String payload = new String(BASE64_URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher subjectMatcher = SUBJECT_PATTERN.matcher(payload);
            Matcher expirationMatcher = EXPIRATION_PATTERN.matcher(payload);

            if (!subjectMatcher.find() || !expirationMatcher.find()) {
                return Optional.empty();
            }

            long expiration = Long.parseLong(expirationMatcher.group(1));
            if (expiration < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }

            return Optional.of(Long.parseLong(subjectMatcher.group(1)));
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    /** Firma HS256 en Base64 URL sin relleno; IAM la usa al emitir el token. */
    public String sign(String value) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
        return BASE64_URL_ENCODER.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
    }
}
