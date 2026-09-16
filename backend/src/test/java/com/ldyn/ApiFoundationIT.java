package com.ldyn;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFoundationIT extends com.ldyn.support.PostgresBootstrapSupport {

    @Autowired private MockMvc mvc;

    @Test
    void healthIsPublicJsonWithRequestIdAndSecurityHeaders() throws Exception {
        mvc.perform(get("/api/v1/health").header("X-Request-ID", "smoke-123"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(content().json("{\"status\":\"UP\"}", JsonCompareMode.STRICT))
                .andExpect(header().string("X-Request-ID", "smoke-123"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void generatesAnIdWhenClientDoesNotProvideOne() throws Exception {
        var response = mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(UUID.fromString(response.getHeader("X-Request-ID"))).isNotNull();
    }

    @Test
    void rejectsUnconfiguredRoutesWithSanitizedEnvelope() throws Exception {
        var result = mvc.perform(get("/api/v1/unconfigured").header("X-Request-ID", "denied-123"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.requestId").value("denied-123"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(header().string("X-Request-ID", "denied-123"))
                .andExpect(header().doesNotExist("Location")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void csrfIsStillEnforcedForUnsafeRequests() throws Exception {
        mvc.perform(post("/api/v1/health").header("X-Request-ID", "csrf-123"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.requestId").value("csrf-123"));
    }

    @Test
    void doesNotExposeAFormLoginPageOrBroadCorsPolicy() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isUnauthorized());
        mvc.perform(get("/logout")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/health").header("Origin", "https://untrusted.invalid"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
