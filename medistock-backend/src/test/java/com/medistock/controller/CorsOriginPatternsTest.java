package com.medistock.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.medistock.config.CorsConfig;
import com.medistock.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import({CorsConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
    "app.cors.allowed-origins=http://localhost:5173,https://*.googleusercontent.com,https://*.aistudio.google.com,https://*.run.app"
})
class CorsOriginPatternsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void allowsGoogleAiStudioSubdomainOrigin() throws Exception {
        String previewOrigin = "https://medistock-demo-123.googleusercontent.com";

        mockMvc.perform(options("/api/health")
                        .header("Origin", previewOrigin)
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", previewOrigin));

        mockMvc.perform(get("/api/health").header("Origin", previewOrigin))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", previewOrigin))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void allowsLocalhostAndRejectsUnknownOrigin() throws Exception {
        mockMvc.perform(get("/api/health").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(options("/api/health")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
