package com.aryanmouli.gateway;
import com.aryanmouli.common.ApiError;
import com.aryanmouli.common.RequestIdFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
/** Rejects clients over their token budget with 429 in the shared error shape. */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final TokenBucketRateLimiter limiter;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    public RateLimitFilter(GatewayProperties props) {
        this.limiter = new TokenBucketRateLimiter(props.getRateLimitCapacity(), props.getRateLimitRefillPerSecond());
    }
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getRequestURI().equals("/health") || limiter.tryAcquire(req.getRemoteAddr())) {
            chain.doFilter(req, res); return;
        }
        res.setStatus(429);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setHeader("Retry-After", "1");
        Object rid = req.getAttribute(RequestIdFilter.ATTRIBUTE);
        mapper.writeValue(res.getWriter(), ApiError.of(429, "Too Many Requests",
                "Rate limit exceeded, retry shortly", req.getRequestURI(), rid == null ? null : rid.toString()));
    }
}
