package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.exception.ForbiddenAccessException;
import es.uclm.esi.iso2.c5.exception.GlobalExceptionHandler;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.exception.UnauthorizedException;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import es.uclm.esi.iso2.c5.security.PrescriptionAuthInterceptor;
import es.uclm.esi.iso2.c5.service.IPrescriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PrescriptionControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock
    private IPrescriptionService prescriptionService;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        PrescriptionController controller = new PrescriptionController(prescriptionService, jwtTokenProvider);
        PrescriptionAuthInterceptor interceptor = new PrescriptionAuthInterceptor(jwtTokenProvider);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("TC-SRV-01: POST válido con DOCTOR devuelve 201")
    void createPrescriptionCreated() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");
        when(jwtTokenProvider.getUsernameFromToken("valid-token")).thenReturn("dr.lopez");
        when(prescriptionService.createPrescription(any(PrescriptionCreateRequestDTO.class), eq("dr.lopez")))
                .thenReturn(response());

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1001)))
                .andExpect(jsonPath("$.status", is("PENDING_APPOINTMENT")))
                .andExpect(jsonPath("$.priority", is("URGENT")));

        verify(prescriptionService).createPrescription(any(PrescriptionCreateRequestDTO.class), eq("dr.lopez"));
    }

    @Test
    @DisplayName("TC-SRV-04: datos clínicos/justificación fuera de rango devuelven 400")
    void createPrescriptionBadRequest() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");

        PrescriptionCreateRequestDTO request = validRequest();
        request.setClinicalData("short");
        request.setMedicalJustification("");

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.validationErrors.clinicalData").exists());

        verifyNoInteractions(prescriptionService);
    }

    @Test
    @DisplayName("TC-SRV-05: observaciones excedidas devuelven 400")
    void createPrescriptionObservationsTooLong() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");

        PrescriptionCreateRequestDTO request = validRequest();
        request.setObservations("o".repeat(1001));

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verifyNoInteractions(prescriptionService);
    }

    @Test
    @DisplayName("TC-SRV-06: prioridad inválida o nula devuelve 400")
    void createPrescriptionInvalidPriority() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");

        String invalidPriorityJson = """
                {
                  "patientId": 101,
                  "testTypeId": 3,
                  "priority": "INVALID",
                  "clinicalData": "Dolor torácico agudo y disnea de 48 horas.",
                  "medicalJustification": "Descartar tromboembolismo pulmonar mediante prueba.",
                  "observations": "Paciente con alergia leve a contrastes yodados."
                }
                """;

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPriorityJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        String nullPriorityJson = """
                {
                  "patientId": 101,
                  "testTypeId": 3,
                  "priority": null,
                  "clinicalData": "Dolor torácico agudo y disnea de 48 horas.",
                  "medicalJustification": "Descartar tromboembolismo pulmonar mediante prueba.",
                  "observations": "Paciente con alergia leve a contrastes yodados."
                }
                """;

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nullPriorityJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verifyNoInteractions(prescriptionService);
    }

    @Test
    @DisplayName("TC-SRV-09: sin token devuelve 401")
    void createPrescriptionUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/prescriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(prescriptionService);
    }

    @Test
    @DisplayName("TC-SRV-10: rol no DOCTOR devuelve 403")
    void createPrescriptionForbidden() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("PATIENT");

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(prescriptionService);

        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("ADMIN");
        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(prescriptionService);
    }

    @Test
    @DisplayName("TC-SRV-07/08: recurso inexistente devuelve 404")
    void createPrescriptionNotFound() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");
        when(jwtTokenProvider.getUsernameFromToken("valid-token")).thenReturn("dr.lopez");
        when(prescriptionService.createPrescription(any(PrescriptionCreateRequestDTO.class), eq("dr.lopez")))
                .thenThrow(new ResourceNotFoundException("No existe ningún paciente con el identificador proporcionado"));

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    private PrescriptionCreateRequestDTO validRequest() {
        return new PrescriptionCreateRequestDTO(
                101L,
                3L,
                PrescriptionPriority.URGENT,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                "Paciente con alergia leve a contrastes yodados.");
    }

    private PrescriptionResponseDTO response() {
        return new PrescriptionResponseDTO(
                1001L, 101L, 12L, 3L,
                PrescriptionPriority.URGENT,
                PrescriptionStatus.PENDING_APPOINTMENT,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                "Paciente con alergia leve a contrastes yodados.",
                LocalDateTime.of(2026, 11, 24, 11, 15));
    }
}
