package com.jobtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end API tests: real Spring context, real security filter chain, in-memory H2. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1")
class ApplicationFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private String register(String username) throws Exception {
        String body = json.writeValueAsString(Map.of(
                "username", username, "email", username + "@example.com", "password", "password123"));
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String application(String company, String status) throws Exception {
        return json.writeValueAsString(Map.of("company", company, "role", "Software Engineer", "status", status));
    }

    private String createApplication(String token, String company, String status) throws Exception {
        MvcResult result = mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(application(company, status)))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    @Test
    void apiRejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/applications")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerThenLoginWorksAndWrongPasswordFails() throws Exception {
        register("login_user");
        String creds = json.writeValueAsString(Map.of("username", "login_user", "password", "password123"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(creds))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        String wrong = json.writeValueAsString(Map.of("username", "login_user", "password", "wrong-password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateUsernameIsRejected() throws Exception {
        register("dupe_user");
        String body = json.writeValueAsString(Map.of(
                "username", "dupe_user", "email", "other@example.com", "password", "password123"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void createUpdateFilterAndDeleteApplication() throws Exception {
        String token = register("crud_user");
        String id = createApplication(token, "Capgemini", "APPLIED");
        createApplication(token, "Infosys", "WISHLIST");

        mvc.perform(put("/api/applications/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(application("Capgemini", "INTERVIEW")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("INTERVIEW")));

        mvc.perform(get("/api/applications?status=INTERVIEW").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].company", is("Capgemini")));

        mvc.perform(get("/api/applications/stats").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.INTERVIEW", is(1)))
                .andExpect(jsonPath("$.WISHLIST", is(1)))
                .andExpect(jsonPath("$.OFFER", is(0)));

        mvc.perform(delete("/api/applications/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/applications/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void usersCannotSeeEachOthersApplications() throws Exception {
        String alice = register("alice_owner");
        String bob = register("bob_other");
        String id = createApplication(alice, "Wipro", "APPLIED");

        mvc.perform(get("/api/applications/" + id).header("Authorization", "Bearer " + bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/applications").header("Authorization", "Bearer " + bob))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void invalidPayloadReturnsFieldErrors() throws Exception {
        String token = register("invalid_user");
        String bad = json.writeValueAsString(Map.of("company", "", "role", "Dev", "status", "APPLIED"));
        mvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.company").exists());
    }
}
