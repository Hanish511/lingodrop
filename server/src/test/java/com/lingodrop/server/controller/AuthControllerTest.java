package com.lingodrop.server.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.lingodrop.server.dto.AuthResponse;
import com.lingodrop.server.service.AuthService;

@WebMvcTest(AuthController.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean 
    private AuthService authService;

    @Test 
    void shouldRegisterUserSuccessfully() throws Exception{
        UUID userId = UUID.randomUUID();
        when(authService.register(any())).thenReturn(new AuthResponse(userId, "elena", "es"));

        String payload = """
            {
                "username": "elena",
                "password": "securePassword123",
                "nativeLanguage": "es"
            }
        """;

        mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("elena"))
                .andExpect(jsonPath("$.nativeLanguage").value("es"));
    }

    @Test
    void shouldRejectInvalidRegistrationPayload() throws Exception{
        String invalidPayload = """
            {
                "username": "a",
                "password": "123",
                "nativeLanguage": "" 
            }
        """;

        mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));   
    }
}
