package com.aryanmouli.inventory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
@Entity
@Table(name = "products")
public class Product {
    @Id private String id = UUID.randomUUID().toString();
    @Column(nullable = false) private String name;
    @Column(nullable = false) private String sku;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(nullable = false) private int stock;
    protected Product() {}
    public Product(String name, String sku, BigDecimal price, int stock) {
        this.name = name; this.sku = sku; this.price = price; this.stock = stock;
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public String getSku() { return sku; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    void decreaseStock(int quantity) { this.stock -= quantity; }
}
