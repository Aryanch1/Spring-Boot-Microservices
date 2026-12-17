package com.aryanmouli.auth;
import com.aryanmouli.common.ApiException;
import com.aryanmouli.common.JwtUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
public class AuthController {
    private final AuthService auth;
    private final String jwtSecret;
    public AuthController(AuthService auth, @Value("${app.jwt.secret}") String jwtSecret) {
        this.auth = auth; this.jwtSecret = jwtSecret;
    }

    public record RegisterRequest(@NotBlank String displayName,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record UserResponse(String id, String displayName, String email) {}
    public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req.displayName(), req.email(), req.password());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req.email(), req.password());
    }

    @GetMapping("/me")
    public UserResponse me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw ApiException.unauthorized("Authorization Bearer token required");
        JwtUtil.Claims claims = JwtUtil.validate(jwtSecret, authorization.substring(7));
        return auth.me(claims.subject());
    }
}
