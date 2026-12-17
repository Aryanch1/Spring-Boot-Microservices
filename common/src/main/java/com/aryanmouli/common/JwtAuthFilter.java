package com.aryanmouli.common;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.Set;
/**
 * Validates the Bearer token on protected services. Constructed explicitly by
 * each service with its configured secret; /health stays public for probes.
 */
public class JwtAuthFilter extends OncePerRequestFilter {
    public static final String USER_ATTRIBUTE = "authenticatedUserId";
    private final String secret;
    private final Set<String> publicPrefixes;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    public JwtAuthFilter(String secret, String... publicPrefixes) {
        this.secret = secret;
        this.publicPrefixes = Set.of(publicPrefixes);
    }
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();
        if (path.equals("/health") || publicPrefixes.stream().anyMatch(path::startsWith)) {
            chain.doFilter(req, res); return;
        }
        try {
            String header = req.getHeader("Authorization");
            if (header == null || !header.startsWith("Bearer "))
                throw ApiException.unauthorized("Authorization Bearer token required");
            JwtUtil.Claims claims = JwtUtil.validate(secret, header.substring(7));
            req.setAttribute(USER_ATTRIBUTE, claims.subject());
            chain.doFilter(req, res);
        } catch (ApiException e) {
            res.setStatus(e.status().value());
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            Object rid = req.getAttribute(RequestIdFilter.ATTRIBUTE);
            mapper.writeValue(res.getWriter(), ApiError.of(e.status().value(),
                    e.status().getReasonPhrase(), e.getMessage(), path, rid == null ? null : rid.toString()));
        }
    }
}
