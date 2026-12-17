package com.aryanmouli.orders;
import java.math.BigDecimal;
/**
 * Port to the inventory service. The HTTP adapter propagates the caller's
 * Bearer token and request id, so inventory sees the same authenticated
 * user and the call stays traceable end to end.
 */
public interface InventoryClient {
    record ReservedProduct(String id, String name, BigDecimal price, int stock) {}
    ReservedProduct reserve(String productId, int quantity, String bearerToken, String requestId);
}
