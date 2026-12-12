package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.ExecutionStatus;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StudyExecutionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private StudyExecutionRepository studyExecutionRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private PrescriptionRepository prescriptionRepository;
    @Autowired
    private UserRepository userRepository;

    private String doctorToken;
    private String admissionToken;
    private Prescription prescription;
    private Appointment scheduledAppointment;

    @BeforeEach
    void setUp() {
        studyExecutionRepository.deleteAll();
        appointmentRepository.deleteAll();
        prescriptionRepository.deleteAll();
        userRepository.deleteAll();

        User doctor = userRepository.save(
                new User("dr.lopez", "hash", "Dr. López", "DOCTOR", User.STATUS_ACTIVE));
        doctorToken = jwtTokenProvider.generateToken(doctor);

        User admission = userRepository.save(
                new User("admision1", "hash", "Admisión Uno", "ADMISSION", User.STATUS_ACTIVE));
        admissionToken = jwtTokenProvider.generateToken(admission);

        prescription = new Prescription(
                10L, doctor.getId(), 3L, PrescriptionPriority.NORMAL,
                "Datos clínicos", "Justificación médica", null);
        prescription.markAsScheduled();
        prescription = prescriptionRepository.save(prescription);

        scheduledAppointment = appointmentRepository.save(new Appointment(
                prescription.getId(),
                10L,
                20L,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 10, 30),
                "Cita programada",
                "admision1"));
    }

    @Test
    @DisplayName("TC-SRV-01: POST execution sin incidencias devuelve 201 y actualiza cita y prescripción a COMPLETED")
    void recordExecution_withoutIncidents_returns201AndPersists() throws Exception {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                "Sin incidencias",
                "1.2.840.113619.2.55.3.1");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.appointmentId", is(scheduledAppointment.getId().intValue())))
                .andExpect(jsonPath("$.prescriptionId", is(prescription.getId().intValue())))
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andExpect(jsonPath("$.hasIncidents", is(false)))
                .andExpect(jsonPath("$.recordedBy", is("dr.lopez")));

        Appointment updatedAppointment = appointmentRepository.findById(scheduledAppointment.getId()).orElseThrow();
        Prescription updatedPrescription = prescriptionRepository.findById(prescription.getId()).orElseThrow();
        assertEquals(AppointmentStatus.COMPLETED, updatedAppointment.getStatus());
        assertEquals(PrescriptionStatus.COMPLETED, updatedPrescription.getStatus());
    }

    @Test
    @DisplayName("TC-SRV-02: POST execution con incidencias en límite devuelve 201 COMPLETED_WITH_INCIDENTS")
    void recordExecution_withIncidents_returns201WithIncidents() throws Exception {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                true,
                "I".repeat(2000),
                "N".repeat(2000),
                "1".repeat(128));

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("COMPLETED_WITH_INCIDENTS")))
                .andExpect(jsonPath("$.hasIncidents", is(true)));
    }

    @Test
    @DisplayName("TC-SRV-03 y TC-SRV-04: POST execution inválido devuelve 400 Bad Request")
    void recordExecution_invalidInputs_returns400() throws Exception {
        StudyExecutionRequestDTO missingIncidentDesc = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                true,
                "   ",
                null,
                "1.2.840.1");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingIncidentDesc)))
                .andExpect(status().isBadRequest());

        StudyExecutionRequestDTO exceededUid = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                "N".repeat(2001),
                "1".repeat(129));

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exceededUid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-05: POST execution sobre cita inexistente devuelve 404 Not Found")
    void recordExecution_nonExistentAppointment_returns404() throws Exception {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                null,
                "1.2.840.1");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", 999999L)
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-SRV-06: POST execution sobre cita ya completada o UID duplicado devuelve 409 Conflict")
    void recordExecution_completedAppointmentOrDuplicateUid_returns409() throws Exception {
        studyExecutionRepository.save(new StudyExecution(
                scheduledAppointment.getId(),
                prescription.getId(),
                "1.2.840.DUP",
                ExecutionStatus.COMPLETED,
                false,
                null,
                null,
                LocalDateTime.of(2026, 12, 1, 10, 45),
                "dr.lopez"));
        scheduledAppointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepository.save(scheduledAppointment);

        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                null,
                "1.2.840.DUP");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-SRV-07: POST execution sin token JWT devuelve 401 Unauthorized")
    void recordExecution_withoutAuth_returns401() throws Exception {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                null,
                "1.2.840.1");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-SRV-08: POST execution con rol distinto de DOCTOR devuelve 403 Forbidden")
    void recordExecution_nonDoctorRole_returns403() throws Exception {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                null,
                "1.2.840.1");

        mockMvc.perform(post("/api/v1/appointments/{appointmentId}/execution", scheduledAppointment.getId())
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
