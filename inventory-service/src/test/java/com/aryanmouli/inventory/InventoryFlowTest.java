package com.aryanmouli.inventory;
import com.aryanmouli.common.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inventory-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=test-secret-at-least-32-characters-long"})
@AutoConfigureMockMvc
class InventoryFlowTest {
    @Autowired MockMvc mvc;
    private String token() {
        return "Bearer " + JwtUtil.issue("test-secret-at-least-32-characters-long", "user-1", "a@example.com", 3600);
    }
    private String createProduct(String name, int stock) throws Exception {
        MvcResult result = mvc.perform(post("/products").header("Authorization", token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"sku\":\"SKU-" + name + "\",\"price\":9.99,\"stock\":" + stock + "}"))
                .andExpect(status().isCreated()).andReturn();
        return result.getResponse().getContentAsString().split("\"id\":\"")[1].split("\"")[0];
    }

    @Test void createListAndReserveDecrementsStock() throws Exception {
        String id = createProduct("Keyboard", 10);
        mvc.perform(get("/products").header("Authorization", token()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").exists());
        mvc.perform(post("/products/" + id + "/reserve").header("Authorization", token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(7));
    }

    @Test void reservingMoreThanStockIsConflictAndStockUnchanged() throws Exception {
        String id = createProduct("Mouse", 2);
        mvc.perform(post("/products/" + id + "/reserve").header("Authorization", token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient stock")));
        mvc.perform(get("/products/" + id).header("Authorization", token()))
                .andExpect(jsonPath("$.stock").value(2));
    }

    @Test void missingProductIsNotFound() throws Exception {
        mvc.perform(get("/products/nope").header("Authorization", token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test void requestsWithoutTokenAreRejected() throws Exception {
        mvc.perform(get("/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test void healthIsPublic() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("inventory-service"));
    }
}
