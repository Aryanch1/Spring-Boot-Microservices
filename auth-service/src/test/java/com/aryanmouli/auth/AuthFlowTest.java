package com.aryanmouli.auth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=test-secret-at-least-32-characters-long"})
@AutoConfigureMockMvc
class AuthFlowTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;

    @Test void registerLoginAndMeFlow() throws Exception {
        MvcResult registered = mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Ada\",\"email\":\"ada@example.com\",\"password\":\"correct-horse\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("ada@example.com"))
                .andReturn();
        String body = registered.getResponse().getContentAsString();
        String token = body.split("\"accessToken\":\"")[1].split("\"")[0];
        assertThat(token.split("\\.")).hasSize(3);

        // The stored password is a PBKDF2 hash, never the plaintext.
        AppUser stored = users.findByEmail("ada@example.com").orElseThrow();
        assertThat(stored.getPasswordHash()).startsWith("120000:");
        assertThat(stored.getPasswordHash()).doesNotContain("correct-horse");

        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ada@example.com\",\"password\":\"correct-horse\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        mvc.perform(get("/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ada"));
    }

    @Test void duplicateEmailIsConflictInSharedErrorShape() throws Exception {
        String payload = "{\"displayName\":\"Bo\",\"email\":\"bo@example.com\",\"password\":\"correct-horse\"}";
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already registered"))
                .andExpect(jsonPath("$.path").value("/register"));
    }

    @Test void wrongPasswordIsUnauthorized() throws Exception {
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Cy\",\"email\":\"cy@example.com\",\"password\":\"correct-horse\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cy@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test void shortPasswordFailsValidation() throws Exception {
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Di\",\"email\":\"di@example.com\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test void meWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/me")).andExpect(status().isUnauthorized());
    }
}
