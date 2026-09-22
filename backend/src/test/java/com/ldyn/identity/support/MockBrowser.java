package com.ldyn.identity.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** Exercises the real CSRF cookie/token exchange; no SecurityMockMvc csrf() bypass. */
public final class MockBrowser {
    private final MockMvc mvc;
    private final ObjectMapper mapper;
    private final Map<String, Cookie> jar = new HashMap<>();
    private String csrf;
    public MockBrowser(MockMvc mvc, ObjectMapper mapper) { this.mvc = mvc; this.mapper = mapper; }
    public MockHttpServletResponse getPath(String path) throws Exception { return send(get(path)); }
    public MockHttpServletResponse postJson(String path, Object body) throws Exception {
        refreshCsrf();
        return send(post(path).header("X-CSRF-TOKEN", csrf).contentType("application/json")
                .content(mapper.writeValueAsString(body)));
    }
    public MockHttpServletResponse postJson(String path, Object body, Map<String, String> headers) throws Exception {
        refreshCsrf();
        var request = post(path).header("X-CSRF-TOKEN", csrf).contentType("application/json")
                .content(mapper.writeValueAsString(body));
        headers.forEach(request::header);
        return send(request);
    }
    public MockHttpServletResponse postRaw(String path, String raw) throws Exception {
        refreshCsrf();
        return send(post(path).header("X-CSRF-TOKEN", csrf).contentType("application/json").content(raw));
    }
    public MockHttpServletResponse putJson(String path, Object body) throws Exception {
        refreshCsrf();
        return send(put(path).header("X-CSRF-TOKEN", csrf).contentType("application/json")
                .content(mapper.writeValueAsString(body)));
    }
    public MockHttpServletResponse putBinary(String path, String contentType, byte[] body) throws Exception {
        refreshCsrf();
        return send(put(path).header("X-CSRF-TOKEN", csrf).contentType(contentType).content(body));
    }
    public void refreshCsrf() throws Exception {
        var response = getPath("/api/v1/auth/csrf");
        if (response.getStatus() != 200) throw new AssertionError("CSRF bootstrap failed: " + response.getStatus());
        csrf = mapper.readTree(response.getContentAsString()).get("token").asText();
    }
    public MockHttpServletResponse deletePath(String path) throws Exception {
        refreshCsrf();
        return send(delete(path).header("X-CSRF-TOKEN", csrf));
    }
    public MockHttpServletResponse send(MockHttpServletRequestBuilder request) throws Exception {
        request.header("X-Request-ID", "auth-contract-test");
        if (!jar.isEmpty()) request.cookie(jar.values().toArray(Cookie[]::new));
        var response = mvc.perform(request).andReturn().getResponse();
        for (Cookie cookie : response.getCookies()) {
            if (cookie.getMaxAge() == 0) jar.remove(cookie.getName()); else jar.put(cookie.getName(), cookie);
        }
        return response;
    }
    public String session() { return jar.get("LDYN_SESSION").getValue(); }
    public void session(String value) { jar.put("LDYN_SESSION", new Cookie("LDYN_SESSION", value)); }
    public JsonNode json(MockHttpServletResponse response) throws Exception { return mapper.readTree(response.getContentAsString()); }
}
