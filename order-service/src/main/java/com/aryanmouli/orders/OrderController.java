package com.aryanmouli.orders;
import com.aryanmouli.common.JwtAuthFilter;
import com.aryanmouli.common.RequestIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
@RestController
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    public record PlaceOrderRequest(@NotBlank String productId, @Min(1) int quantity) {}
    public record OrderResponse(String id, String productId, String productName, int quantity,
                                BigDecimal unitPrice, BigDecimal total, String status, Instant createdAt) {
        static OrderResponse from(CustomerOrder o) {
            return new OrderResponse(o.getId(), o.getProductId(), o.getProductName(), o.getQuantity(),
                    o.getUnitPrice(), o.getTotal(), o.getStatus().name(), o.getCreatedAt());
        }
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody PlaceOrderRequest req, HttpServletRequest http) {
        String userId = (String) http.getAttribute(JwtAuthFilter.USER_ATTRIBUTE);
        String token = http.getHeader("Authorization").substring(7);
        Object rid = http.getAttribute(RequestIdFilter.ATTRIBUTE);
        return OrderResponse.from(orders.placeOrder(userId, req.productId(), req.quantity(),
                token, rid == null ? null : rid.toString()));
    }

    @GetMapping("/orders")
    public List<OrderResponse> mine(HttpServletRequest http) {
        String userId = (String) http.getAttribute(JwtAuthFilter.USER_ATTRIBUTE);
        return orders.myOrders(userId).stream().map(OrderResponse::from).toList();
    }
}
