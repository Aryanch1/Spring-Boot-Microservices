package com.aryanmouli.inventory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
@RestController
public class InventoryController {
    private final InventoryService inventory;
    public InventoryController(InventoryService inventory) { this.inventory = inventory; }

    public record CreateProductRequest(@NotBlank String name, @NotBlank String sku,
                                       @NotNull @Positive BigDecimal price,
                                       @Min(0) int stock) {}
    public record ReserveRequest(@Min(1) int quantity) {}
    public record ProductResponse(String id, String name, String sku, BigDecimal price, int stock) {
        static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getName(), p.getSku(), p.getPrice(), p.getStock());
        }
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest req) {
        return ProductResponse.from(inventory.create(req.name(), req.sku(), req.price(), req.stock()));
    }

    @GetMapping("/products")
    public List<ProductResponse> list() {
        return inventory.list().stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable String id) {
        return ProductResponse.from(inventory.get(id));
    }

    @PostMapping("/products/{id}/reserve")
    public ProductResponse reserve(@PathVariable String id, @Valid @RequestBody ReserveRequest req) {
        return ProductResponse.from(inventory.reserve(id, req.quantity()));
    }
}
