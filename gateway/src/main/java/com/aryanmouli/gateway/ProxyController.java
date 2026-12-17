package com.aryanmouli.gateway;
import com.aryanmouli.common.ApiException;
import com.aryanmouli.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.LinkedHashMap;
import java.util.Map;
/**
 * Reverse proxy: /api/auth/** goes to the auth service, /api/inventory/** to
 * inventory, /api/orders/** to orders. The matched prefix is stripped, the
 * Authorization and X-Request-Id headers travel with the call, and an
 * unreachable upstream becomes a clean 502 in the shared error shape.
 */
@RestController
public class ProxyController {
    private final GatewayProperties props;
    private final UpstreamClient upstream;
    public ProxyController(GatewayProperties props, UpstreamClient upstream) {
        this.props = props; this.upstream = upstream;
    }

    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest req, @RequestBody(required = false) byte[] body) {
        String path = req.getRequestURI();
        Map.Entry<String, String> route = props.getRoutes().entrySet().stream()
                .filter(e -> path.equals(e.getKey()) || path.startsWith(e.getKey() + "/"))
                .max(java.util.Comparator.comparingInt(e -> e.getKey().length()))
                .orElseThrow(() -> ApiException.notFound("No route for " + path));
        String upstreamPath = path.substring(route.getKey().length());
        if (upstreamPath.isEmpty()) upstreamPath = "/";
        String query = req.getQueryString() == null ? "" : "?" + req.getQueryString();
        Map<String, String> headers = new LinkedHashMap<>();
        copyHeader(req, headers, "Authorization");
        copyHeader(req, headers, "Content-Type");
        Object rid = req.getAttribute(RequestIdFilter.ATTRIBUTE);
        if (rid != null) headers.put(RequestIdFilter.HEADER, rid.toString());
        try {
            UpstreamClient.UpstreamResponse response = upstream.send(req.getMethod(),
                    route.getValue() + upstreamPath + query, headers, body);
            HttpHeaders responseHeaders = new HttpHeaders();
            if (response.contentType() != null) responseHeaders.set(HttpHeaders.CONTENT_TYPE, response.contentType());
            return new ResponseEntity<>(response.body(), responseHeaders, HttpStatus.valueOf(response.status()));
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Upstream service unavailable for " + route.getKey());
        }
    }
    private void copyHeader(HttpServletRequest req, Map<String, String> headers, String name) {
        String value = req.getHeader(name);
        if (value != null) headers.put(name, value);
    }
}
