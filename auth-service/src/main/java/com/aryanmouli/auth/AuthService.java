package com.aryanmouli.auth;
import com.aryanmouli.common.ApiException;
import com.aryanmouli.common.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuthService {
    private final AppUserRepository users;
    private final PasswordHasher hasher;
    private final String jwtSecret;
    private final long tokenTtlSeconds;
    public AuthService(AppUserRepository users, PasswordHasher hasher,
                       @Value("${app.jwt.secret}") String jwtSecret,
                       @Value("${app.jwt.ttl-seconds:3600}") long tokenTtlSeconds) {
        this.users = users; this.hasher = hasher;
        this.jwtSecret = jwtSecret; this.tokenTtlSeconds = tokenTtlSeconds;
    }

    @Transactional
    public AuthController.AuthResponse register(String displayName, String email, String password) {
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmail(normalized)) throw ApiException.conflict("Email already registered");
        AppUser user = users.save(new AppUser(displayName.trim(), normalized, hasher.hash(password)));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthController.AuthResponse login(String email, String password) {
        AppUser user = users.findByEmail(email.trim().toLowerCase())
                .filter(u -> hasher.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthController.UserResponse me(String userId) {
        AppUser user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        return new AuthController.UserResponse(user.getId(), user.getDisplayName(), user.getEmail());
    }

    private AuthController.AuthResponse response(AppUser user) {
        String token = JwtUtil.issue(jwtSecret, user.getId(), user.getEmail(), tokenTtlSeconds);
        return new AuthController.AuthResponse(token, "Bearer", tokenTtlSeconds,
                new AuthController.UserResponse(user.getId(), user.getDisplayName(), user.getEmail()));
    }
}
