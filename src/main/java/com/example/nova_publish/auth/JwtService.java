package com.example.nova_publish.auth;

import com.example.nova_publish.common.ApiException;
import com.example.nova_publish.user.AppUser;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Pattern SUBJECT_PATTERN = Pattern.compile("\"sub\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern EXPIRY_PATTERN = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)");

    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.expiration-minutes:60}") long expirationMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("security.jwt.secret must be at least 32 bytes");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    public JwtToken generateToken(AppUser user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(expirationMinutes * 60);

        String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payload = """
                {"sub":"%s","userId":%d,"iat":%d,"exp":%d}
                """.formatted(
                escapeJson(user.getEmail()),
                user.getId(),
                issuedAt.getEpochSecond(),
                expiresAt.getEpochSecond()).trim();

        String encodedHeader = base64UrlEncode(header.getBytes(StandardCharsets.UTF_8));
        String encodedPayload = base64UrlEncode(payload.getBytes(StandardCharsets.UTF_8));
        String signature = sign(encodedHeader + "." + encodedPayload);

        return new JwtToken(encodedHeader + "." + encodedPayload + "." + signature, expiresAt);
    }

    public String validateAndGetSubject(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        String expectedSignature = sign(parts[0] + "." + parts[1]);
        if (!constantTimeEquals(expectedSignature, parts[2])) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token signature");
        }

        String payload = decodePayload(parts[1]);
        long expiresAt = extractExpiry(payload);
        if (Instant.now().getEpochSecond() >= expiresAt) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Token has expired");
        }

        String email = extractSubject(payload);
        if (email.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token subject");
        }
        return email;
    }

    private String decodePayload(String encodedValue) {
        try {
            byte[] json = Base64.getUrlDecoder().decode(encodedValue);
            return new String(json, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token payload");
        }
    }

    private String extractSubject(String payload) {
        Matcher matcher = SUBJECT_PATTERN.matcher(payload);
        if (!matcher.find()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token subject");
        }
        return matcher.group(1);
    }

    private long extractExpiry(String payload) {
        Matcher matcher = EXPIRY_PATTERN.matcher(payload);
        if (!matcher.find()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid token expiry");
        }
        return Long.parseLong(matcher.group(1));
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return base64UrlEncode(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign JWT", ex);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        if (leftBytes.length != rightBytes.length) {
            return false;
        }

        int result = 0;
        for (int index = 0; index < leftBytes.length; index++) {
            result |= leftBytes[index] ^ rightBytes[index];
        }
        return result == 0;
    }

    private String base64UrlEncode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
