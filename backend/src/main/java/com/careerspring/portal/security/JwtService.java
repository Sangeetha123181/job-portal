package com.careerspring.portal.security;

import com.careerspring.portal.model.AppUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class JwtService {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long expirationSeconds;

    public JwtService(ObjectMapper objectMapper,
                      @Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-hours:24}") long expirationHours) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes.");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = Math.multiplyExact(expirationHours, 3600);
    }

    public String createToken(AppUser user) {
        try {
            String header = ENCODER.encodeToString(objectMapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = ENCODER.encodeToString(objectMapper.writeValueAsBytes(Map.of(
                    "sub", user.getEmail(),
                    "exp", Instant.now().getEpochSecond() + expirationSeconds)));
            String signingInput = header + "." + payload;
            return signingInput + "." + ENCODER.encodeToString(sign(signingInput));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create an authentication token.", exception);
        }
    }

    public String subject(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid token.");
            }
            String signingInput = parts[0] + "." + parts[1];
            byte[] providedSignature = DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(sign(signingInput), providedSignature)) {
                throw new IllegalArgumentException("Invalid token signature.");
            }
            JsonNode claims = objectMapper.readTree(DECODER.decode(parts[1]));
            if (!claims.hasNonNull("sub") || !claims.hasNonNull("exp")
                    || claims.path("exp").asLong() <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("Token is expired or incomplete.");
            }
            return claims.path("sub").asText();
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid token.", exception);
        }
    }

    private byte[] sign(String input) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
    }
}
