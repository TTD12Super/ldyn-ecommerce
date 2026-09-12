package com.ldyn;

import com.ldyn.common.error.ApiExceptionHandler;
import com.ldyn.common.web.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Fixtures exist only in tests; no runtime route/security policy is opened for them.
class ApiErrorContractIT {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ErrorFixtureController())
                .setControllerAdvice(new ApiExceptionHandler())
                .addFilters(new RequestIdFilter())
                .build();
    }

    @Test
    void unexpectedFailuresDoNotExposeInternalExceptionDetails() throws Exception {
        mvc.perform(get("/__test/failure").header("X-Request-ID", "error-123"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.requestId").value("error-123"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(content().string(not(containsString("internal-diagnostic-marker"))))
                .andExpect(content().string(not(containsString("IllegalStateException"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void beanValidationUsesFieldErrorsWithoutReturningTheRequestBody() throws Exception {
        mvc.perform(post("/__test/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"privateValue\":\"private-input-marker\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").isString())
                .andExpect(jsonPath("$.fieldErrors[0].rejectedValue").doesNotExist())
                .andExpect(content().string(not(containsString("private-input-marker"))));
    }

    @Test
    void malformedJsonHasSanitizedBadRequestEnvelope() throws Exception {
        mvc.perform(post("/__test/validate").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Request-ID", "json-123").content("{private-input-marker"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.requestId").value("json-123"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(content().string(not(containsString("private-input-marker"))))
                .andExpect(content().string(not(containsString("JsonParseException"))));
    }

    @Test
    void mvcMethodAndMediaFailuresKeepTheirStatusAndEnvelope() throws Exception {
        mvc.perform(post("/__test/failure"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.requestId").isString());
        mvc.perform(post("/__test/validate").contentType(MediaType.TEXT_PLAIN).content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void unmappedMvcRoutesUseTheSameEnvelope() throws Exception {
        mvc.perform(get("/__test/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.requestId").isString())
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @RestController
    @TestComponent
    static class ErrorFixtureController {

        @GetMapping("/__test/failure")
        String fail() {
            throw new IllegalStateException("internal-diagnostic-marker");
        }

        @PostMapping("/__test/validate")
        void validate(@Valid @RequestBody ValidationFixture body) {
        }
    }

    record ValidationFixture(@NotBlank String name, String privateValue) {
    }
}
