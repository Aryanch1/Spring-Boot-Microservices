package com.aryanmouli.orders;
import com.aryanmouli.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class OrderService {
    private final OrderRepository orders;
    private final InventoryClient inventory;
    public OrderService(OrderRepository orders, InventoryClient inventory) {
        this.orders = orders; this.inventory = inventory;
    }

    /**
     * Reserves stock in the inventory service first; only a successful
     * reservation becomes a confirmed order in this service's database.
     */
    @Transactional
    public CustomerOrder placeOrder(String userId, String productId, int quantity,
                                    String bearerToken, String requestId) {
        if (quantity <= 0) throw ApiException.badRequest("Quantity must be positive");
        InventoryClient.ReservedProduct reserved = inventory.reserve(productId, quantity, bearerToken, requestId);
        return orders.save(new CustomerOrder(userId, reserved.id(), reserved.name(), quantity, reserved.price()));
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> myOrders(String userId) {
        return orders.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
