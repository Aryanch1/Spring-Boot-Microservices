package com.aryanmouli.orders;
import com.aryanmouli.common.ApiException;
import com.aryanmouli.common.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:order-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=test-secret-at-least-32-characters-long"})
@AutoConfigureMockMvc
class OrderFlowTest {
    /** In-memory stand-in for the inventory service with real stock rules. */
    static class FakeInventory implements InventoryClient {
        int stock = 5;
        final AtomicReference<String> seenToken = new AtomicReference<>();
        final AtomicReference<String> seenRequestId = new AtomicReference<>();
        @Override
        public ReservedProduct reserve(String productId, int quantity, String bearerToken, String requestId) {
            seenToken.set(bearerToken);
            seenRequestId.set(requestId);
            if (!productId.equals("prod-1")) throw ApiException.notFound("Product not found: " + productId);
            if (stock < quantity) throw ApiException.conflict(
                    "Insufficient stock for Widget: requested " + quantity + ", available " + stock);
            stock -= quantity;
            return new ReservedProduct(productId, "Widget", new BigDecimal("12.50"), stock);
        }
    }
    static final FakeInventory FAKE = new FakeInventory();

    @TestConfiguration
    static class FakeConfig {
        @Bean @Primary InventoryClient fakeInventory() { return FAKE; }
    }

    @Autowired MockMvc mvc;
    private String rawToken() {
        return JwtUtil.issue("test-secret-at-least-32-characters-long", "user-9", "u@example.com", 3600);
    }

    @Test void placingOrderReservesStockPropagatesTokenAndComputesTotal() throws Exception {
        FAKE.stock = 5;
        String token = rawToken();
        mvc.perform(post("/orders").header("Authorization", "Bearer " + token)
                        .header("X-Request-Id", "req-order-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"prod-1\",\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("Widget"))
                .andExpect(jsonPath("$.total").value(25.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        assertThat(FAKE.stock).isEqualTo(3);
        assertThat(FAKE.seenToken.get()).isEqualTo(token);
        assertThat(FAKE.seenRequestId.get()).isEqualTo("req-order-1");

        mvc.perform(get("/orders").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value("prod-1"));
    }

    @Test void insufficientStockRejectsOrderInSharedErrorShape() throws Exception {
        FAKE.stock = 1;
        mvc.perform(post("/orders").header("Authorization", "Bearer " + rawToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"prod-1\",\"quantity\":4}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient stock")))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
        assertThat(FAKE.stock).isEqualTo(1);
    }

    @Test void unknownProductIsNotFound() throws Exception {
        mvc.perform(post("/orders").header("Authorization", "Bearer " + rawToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"missing\",\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test void ordersRequireToken() throws Exception {
        mvc.perform(get("/orders")).andExpect(status().isUnauthorized());
    }
}
