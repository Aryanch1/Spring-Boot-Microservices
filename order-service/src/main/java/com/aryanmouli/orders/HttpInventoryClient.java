package com.aryanmouli.orders;
import com.aryanmouli.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.Map;
@Component
public class HttpInventoryClient implements InventoryClient {
    private final RestClient restClient;
    public HttpInventoryClient(@Value("${app.inventory.base-url:http://localhost:8082}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }

    @Override
    public ReservedProduct reserve(String productId, int quantity, String bearerToken, String requestId) {
        try {
            JsonNode body = restClient.post()
                    .uri("/products/{id}/reserve", productId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + bearerToken)
                    .header("X-Request-Id", requestId == null ? "" : requestId)
                    .body(Map.of("quantity", quantity))
                    .retrieve()
                    .body(JsonNode.class);
            return new ReservedProduct(body.get("id").asText(), body.get("name").asText(),
                    new BigDecimal(body.get("price").asText()), body.get("stock").asInt());
        } catch (HttpStatusCodeException e) {
            // Surface inventory's decision (404 / 409) unchanged to the caller.
            String message = extractMessage(e.getResponseBodyAsString());
            throw new ApiException(HttpStatus.valueOf(e.getStatusCode().value()), message);
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Inventory service unavailable");
        }
    }

    private String extractMessage(String json) {
        try {
            JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(json);
            return node.has("message") ? node.get("message").asText() : "Inventory request failed";
        } catch (Exception e) { return "Inventory request failed"; }
    }
}
