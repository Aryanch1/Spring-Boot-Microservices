package com.aryanmouli.common;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
/**
 * Minimal HS256 JSON Web Token support built on the JDK (HMAC-SHA256).
 * The auth service issues tokens; every other service validates them with
 * the same shared secret, so no session store is needed anywhere.
 */
public final class JwtUtil {
    private JwtUtil() {}
    public record Claims(String subject, String email, long issuedAt, long expiresAt) {}

    public static String issue(String secret, String subject, String email, long ttlSeconds) {
        long now = Instant.now().getEpochSecond();
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64("{\"sub\":\"" + esc(subject) + "\",\"email\":\"" + esc(email)
                + "\",\"iat\":" + now + ",\"exp\":" + (now + ttlSeconds) + "}");
        String unsigned = header + "." + payload;
        return unsigned + "." + sign(secret, unsigned);
    }

    public static Claims validate(String secret, String token) {
        if (token == null) throw ApiException.unauthorized("Missing token");
        String[] parts = token.split("\\.");
        if (parts.length != 3) throw ApiException.unauthorized("Malformed token");
        String expected = sign(secret, parts[0] + "." + parts[1]);
        if (!constantTimeEquals(expected, parts[2])) throw ApiException.unauthorized("Invalid token signature");
        String json = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long exp = longField(json, "exp");
        if (Instant.now().getEpochSecond() >= exp) throw ApiException.unauthorized("Token expired");
        return new Claims(strField(json, "sub"), strField(json, "email"), longField(json, "iat"), exp);
    }

    private static String sign(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException("Cannot sign token", e); }
    }
    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    private static String esc(String s) { return s.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String strField(String json, String field) {
        String key = "\"" + field + "\":\"";
        int i = json.indexOf(key);
        if (i < 0) throw ApiException.unauthorized("Token missing " + field);
        int start = i + key.length();
        return json.substring(start, json.indexOf('"', start));
    }
    private static long longField(String json, String field) {
        String key = "\"" + field + "\":";
        int i = json.indexOf(key);
        if (i < 0) throw ApiException.unauthorized("Token missing " + field);
        int start = i + key.length(), end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
        return Long.parseLong(json.substring(start, end));
    }
    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) diff |= a.charAt(i) ^ b.charAt(i);
        return diff == 0;
    }
}
