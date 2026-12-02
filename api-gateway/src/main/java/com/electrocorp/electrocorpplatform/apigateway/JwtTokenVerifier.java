package com.electrocorp.electrocorpplatform.apigateway;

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
 * Verifica los tokens HS256 que emite iam-service (misma clave JWT_SECRET). El gateway no depende del
 * shared-kernel (es reactivo), por eso replica aqui la verificacion de firma y vigencia de JwtTokenValidator.
 */
class JwtTokenVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
    private static final Pattern SUBJECT_PATTERN = Pattern.compile("\"sub\"\\s*:\\s*\"(\\d+)\"");
    private static final Pattern EXPIRATION_PATTERN = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)");

    private final byte[] secret;

    JwtTokenVerifier(String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    Optional<Long> validateAndGetUserId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            byte[] expected = sign(parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(expected, parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            String payload = new String(BASE64_URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher subject = SUBJECT_PATTERN.matcher(payload);
            Matcher expiration = EXPIRATION_PATTERN.matcher(payload);
            if (!subject.find() || !expiration.find()) {
                return Optional.empty();
            }
            if (Long.parseLong(expiration.group(1)) < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(subject.group(1)));
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    String sign(String value) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
        return BASE64_URL_ENCODER.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
    }
}
