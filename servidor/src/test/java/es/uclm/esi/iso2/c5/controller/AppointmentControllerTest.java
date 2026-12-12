package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.exception.AppointmentOverlapException;
import es.uclm.esi.iso2.c5.exception.GlobalExceptionHandler;
import es.uclm.esi.iso2.c5.exception.PrescriptionNotFoundException;
import es.uclm.esi.iso2.c5.exception.PrescriptionNotPendingException;
import es.uclm.esi.iso2.c5.exception.RoomNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoomNotAvailableException;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.security.AppointmentAuthInterceptor;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import es.uclm.esi.iso2.c5.service.IAppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AppointmentControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Mock
    private IAppointmentService appointmentService;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        AppointmentController controller = new AppointmentController(appointmentService);
        AppointmentAuthInterceptor interceptor = new AppointmentAuthInterceptor(jwtTokenProvider);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .addInterceptors(interceptor)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("TC-SRV-01: POST válido con ADMISSION devuelve 201")
    void assignAppointmentCreated() throws Exception {
        stubAuthorized("ADMISSION");
        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenReturn(response());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(5001)))
                .andExpect(jsonPath("$.prescriptionId", is(1001)))
                .andExpect(jsonPath("$.roomId", is(5)))
                .andExpect(jsonPath("$.status", is("SCHEDULED")))
                .andExpect(jsonPath("$.assignedBy", is("admision1")));

        verify(appointmentService).assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1"));
    }

    @Test
    @DisplayName("POST válido con ADMIN también devuelve 201")
    void assignAppointmentCreatedAsAdmin() throws Exception {
        stubAuthorized("ADMIN");
        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenReturn(response());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated());

        verify(appointmentService).assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1"));
    }

    @Test
    @DisplayName("TC-SRV-05: fecha pasada devuelve 400")
    void assignAppointmentPastDate() throws Exception {
        stubAuthorized("ADMISSION");
        AppointmentCreateRequestDTO request = validRequest();
        request.setScheduledStart(LocalDateTime.now().minusMinutes(1));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.validationErrors.scheduledStart").exists());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("TC-SRV-05: notas de más de 500 caracteres devuelven 400")
    void assignAppointmentNotesTooLong() throws Exception {
        stubAuthorized("ADMISSION");
        AppointmentCreateRequestDTO request = validRequest();
        request.setNotes("n".repeat(501));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.notes").exists());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("Campos obligatorios nulos devuelven 400")
    void assignAppointmentMissingFields() throws Exception {
        stubAuthorized("ADMISSION");
        String json = """
                {
                  "prescriptionId": null,
                  "roomId": null,
                  "scheduledStart": null
                }
                """;

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.prescriptionId").exists())
                .andExpect(jsonPath("$.validationErrors.roomId").exists())
                .andExpect(jsonPath("$.validationErrors.scheduledStart").exists());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("Formato de fecha inválido devuelve 400")
    void assignAppointmentInvalidDateFormat() throws Exception {
        stubAuthorized("ADMISSION");
        String json = """
                {
                  "prescriptionId": 1001,
                  "roomId": 5,
                  "scheduledStart": "2026-13-45T99:00:00"
                }
                """;

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("TC-SRV-07: sin token devuelve 401")
    void assignAppointmentUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Basic abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("TC-SRV-07: token inválido o expirado devuelve 401")
    void assignAppointmentInvalidToken() throws Exception {
        when(jwtTokenProvider.validateToken("expired-token")).thenReturn(false);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer expired-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("TC-SRV-08: rol PATIENT o DOCTOR devuelve 403")
    void assignAppointmentForbidden() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("PATIENT");

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());

        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("DOCTOR");

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());

        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn(null);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("Token sin usuario identificado devuelve 401")
    void assignAppointmentTokenWithoutUsername() throws Exception {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn("ADMISSION");
        when(jwtTokenProvider.getUsernameFromToken("valid-token")).thenReturn(null);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(appointmentService);
    }

    @Test
    @DisplayName("TC-SRV-06: prescripción o sala inexistente devuelve 404")
    void assignAppointmentNotFound() throws Exception {
        stubAuthorized("ADMISSION");
        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenThrow(new PrescriptionNotFoundException("No existe la prescripción"));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenThrow(new RoomNotFoundException("No existe la sala"));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-SRV-03/04: solapamiento, prescripción ya citada o sala incompatible devuelven 409")
    void assignAppointmentConflict() throws Exception {
        stubAuthorized("ADMISSION");

        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenThrow(new AppointmentOverlapException("Solapamiento"));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenThrow(new PrescriptionNotPendingException("Prescripción ya citada"));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict());

        when(appointmentService.assignAppointment(any(AppointmentCreateRequestDTO.class), eq("admision1")))
                .thenThrow(new RoomNotAvailableException("Sala incompatible"));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isConflict());
    }

    private void stubAuthorized(String role) {
        when(jwtTokenProvider.validateToken("valid-token")).thenReturn(true);
        when(jwtTokenProvider.getRoleFromToken("valid-token")).thenReturn(role);
        when(jwtTokenProvider.getUsernameFromToken("valid-token")).thenReturn("admision1");
    }

    private AppointmentCreateRequestDTO validRequest() {
        return new AppointmentCreateRequestDTO(
                1001L, 5L, futureWeekdayAt(10, 0), "Silla de ruedas");
    }

    private AppointmentResponseDTO response() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        return new AppointmentResponseDTO(
                5001L,
                1001L,
                101L,
                5L,
                start,
                start.plusMinutes(30),
                AppointmentStatus.SCHEDULED,
                "Silla de ruedas",
                LocalDateTime.of(2026, 12, 1, 9, 0),
                "admision1");
    }

    private static LocalDateTime futureWeekdayAt(int hour, int minute) {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }
}
