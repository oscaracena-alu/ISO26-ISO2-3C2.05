package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.AuthResponse;
import es.uclm.esi.iso2.c5.dto.LoginRequest;
import es.uclm.esi.iso2.c5.exception.AccountLockedException;
import es.uclm.esi.iso2.c5.exception.BadCredentialsException;
import es.uclm.esi.iso2.c5.service.AuthServiceContract;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthRestController.class)
class AuthRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthServiceContract authService;

    @Test
    @DisplayName("POST /api/v1/auth/login con credenciales válidas retorna 200 OK con AuthResponse")
    void testLoginSuccessReturns200() throws Exception {
        LoginRequest request = new LoginRequest("doctor.garcia", "secret123");
        AuthResponse mockResponse = new AuthResponse("jwt.test.token", "DOCTOR", "Dr. García");

        when(authService.login(any(LoginRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt.test.token"))
                .andExpect(jsonPath("$.role").value("DOCTOR"))
                .andExpect(jsonPath("$.name").value("Dr. García"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login con credenciales erróneas retorna 401 Unauthorized")
    void testLoginInvalidCredentialsReturns401() throws Exception {
        LoginRequest request = new LoginRequest("doctor.garcia", "wrongpassword");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Credenciales no válidas"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Credenciales no válidas"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login con cuenta bloqueada retorna 403 Forbidden")
    void testLoginAccountLockedReturns403() throws Exception {
        LoginRequest request = new LoginRequest("doctor.garcia", "secret123");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new AccountLockedException("La cuenta se encuentra bloqueada o inactiva"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("La cuenta se encuentra bloqueada o inactiva"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/login con campos vacíos retorna 400 Bad Request")
    void testLoginMissingFieldsReturns400() throws Exception {
        LoginRequest invalidRequest = new LoginRequest("", "");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.validationErrors.username").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }
}
