package com.aryanmouli.orders;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "customer_orders")
public class CustomerOrder {
    public enum Status { CONFIRMED }
    @Id private String id = UUID.randomUUID().toString();
    @Column(nullable = false) private String userId;
    @Column(nullable = false) private String productId;
    @Column(nullable = false) private String productName;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Status status = Status.CONFIRMED;
    private Instant createdAt = Instant.now();
    protected CustomerOrder() {}
    public CustomerOrder(String userId, String productId, String productName, int quantity, BigDecimal unitPrice) {
        this.userId = userId; this.productId = productId; this.productName = productName;
        this.quantity = quantity; this.unitPrice = unitPrice;
        this.total = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotal() { return total; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
