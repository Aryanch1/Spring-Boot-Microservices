package com.aryanmouli.inventory;
import com.aryanmouli.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
@Service
public class InventoryService {
    private final ProductRepository products;
    public InventoryService(ProductRepository products) { this.products = products; }

    @Transactional
    public Product create(String name, String sku, BigDecimal price, int stock) {
        return products.save(new Product(name, sku, price, stock));
    }

    @Transactional(readOnly = true)
    public List<Product> list() { return products.findAll(); }

    @Transactional(readOnly = true)
    public Product get(String id) {
        return products.findById(id).orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }

    /**
     * Atomically checks and decrements stock. Called by the order service
     * before an order is accepted, so overselling cannot slip through.
     */
    @Transactional
    public Product reserve(String productId, int quantity) {
        if (quantity <= 0) throw ApiException.badRequest("Quantity must be positive");
        Product product = get(productId);
        if (product.getStock() < quantity)
            throw ApiException.conflict("Insufficient stock for " + product.getName()
                    + ": requested " + quantity + ", available " + product.getStock());
        product.decreaseStock(quantity);
        return products.save(product);
    }
}
