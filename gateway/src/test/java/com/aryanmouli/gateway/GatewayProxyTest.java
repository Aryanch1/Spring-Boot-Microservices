package com.aryanmouli.gateway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties = {
        "gateway.routes[/api/inventory]=http://inventory.internal:8082",
        "gateway.rate-limit-capacity=1000"})
@AutoConfigureMockMvc
class GatewayProxyTest {
    /** In-process upstream double: captures exactly what the gateway forwards. */
    static class FakeUpstream implements UpstreamClient {
        final AtomicReference<String> seenUrl = new AtomicReference<>();
        final AtomicReference<Map<String, String>> seenHeaders = new AtomicReference<>();
        volatile boolean fail = false;
        @Override
        public UpstreamResponse send(String method, String url, Map<String, String> headers, byte[] body) throws Exception {
            if (fail) throw new java.io.IOException("connection refused");
            seenUrl.set(url);
            seenHeaders.set(headers);
            return new UpstreamResponse(200, "application/json", "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
        }
    }
    static final FakeUpstream FAKE = new FakeUpstream();

    @TestConfiguration
    static class FakeConfig {
        @Bean @Primary UpstreamClient fakeUpstream() { return FAKE; }
    }

    @Autowired MockMvc mvc;

    @Test void proxiesStripsPrefixAndPropagatesHeaders() throws Exception {
        FAKE.fail = false;
        mvc.perform(get("/api/inventory/products")
                        .header("Authorization", "Bearer token-123")
                        .header("X-Request-Id", "req-42"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "req-42"))
                .andExpect(jsonPath("$.ok").value(true));
        assertThat(FAKE.seenUrl.get()).isEqualTo("http://inventory.internal:8082/products");
        assertThat(FAKE.seenHeaders.get()).containsEntry("Authorization", "Bearer token-123");
        assertThat(FAKE.seenHeaders.get()).containsEntry("X-Request-Id", "req-42");
    }

    @Test void unreachableUpstreamBecomes502InSharedErrorShape() throws Exception {
        FAKE.fail = true;
        mvc.perform(get("/api/inventory/products"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("Upstream service unavailable for /api/inventory"));
        FAKE.fail = false;
    }

    @Test void unknownRouteReturnsSharedErrorShape() throws Exception {
        mvc.perform(get("/api/unknown/thing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/unknown/thing"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test void healthIsPublic() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("api-gateway"));
    }
}
