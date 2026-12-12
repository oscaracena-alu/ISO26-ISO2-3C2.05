package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.DiagnosticRoom;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.RoomStatus;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.DiagnosticRoomRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AppointmentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private DiagnosticRoomRepository diagnosticRoomRepository;
    @Autowired
    private PrescriptionRepository prescriptionRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private ProcedureRepository procedureRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;

    private Patient patient;
    private Procedure procedure;
    private DiagnosticRoom room;
    private String admissionToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        appointmentRepository.deleteAll();
        auditLogRepository.deleteAll();
        prescriptionRepository.deleteAll();
        diagnosticRoomRepository.deleteAll();
        procedureRepository.deleteAll();
        patientRepository.deleteAll();
        userRepository.deleteAll();

        User admission = new User("admision1", "hash", "Admisión Uno", "ADMISSION", User.STATUS_ACTIVE);
        admission = userRepository.save(admission);
        admissionToken = jwtTokenProvider.generateToken(admission);

        User patientUser = new User("paciente1", "hash", "Paciente Uno", "PATIENT", User.STATUS_ACTIVE);
        patientUser = userRepository.save(patientUser);
        patientToken = jwtTokenProvider.generateToken(patientUser);

        patient = new Patient();
        patient.setUsername("12345678Z");
        patient.setPasswordHash("!NO_PASSWORD");
        patient.setFullName("Ana Garcia Lopez");
        patient.setRole("PATIENT");
        patient.setAccountStatus(User.STATUS_ACTIVE);
        patient.setDni("12345678Z");
        patient.setSip("SIP123456");
        patient.setFirstName("Ana");
        patient.setLastName("Garcia Lopez");
        patient.setBirthDate(LocalDate.of(1990, 5, 15));
        patient.setGender("Femenino");
        patient.setPhone("600111222");
        patient.setEmail("ana@example.com");
        patient.setAddress("Calle Mayor 1");
        patient.setActive(true);
        patient = patientRepository.save(patient);

        procedure = new Procedure("TAC Torácico", "TAC", 30, "Ayuno 4h", true, true);
        procedure.setActive(true);
        procedure = procedureRepository.save(procedure);

        room = new DiagnosticRoom("SALA-5", "Sala 5", "TAC", RoomStatus.ACTIVE, true);
        room = diagnosticRoomRepository.save(room);
    }

    @Test
    @DisplayName("TC-SRV-01 integración: crea cita, actualiza prescripción y audita")
    void assignAppointmentIntegration() throws Exception {
        Prescription prescription = pendingPrescription();
        AppointmentCreateRequestDTO request = request(prescription, futureWeekdayAt(10, 0));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.prescriptionId", is(prescription.getId().intValue())))
                .andExpect(jsonPath("$.patientId", is(patient.getId().intValue())))
                .andExpect(jsonPath("$.roomId", is(room.getId().intValue())))
                .andExpect(jsonPath("$.scheduledEnd", notNullValue()))
                .andExpect(jsonPath("$.status", is("SCHEDULED")))
                .andExpect(jsonPath("$.assignedBy", is("admision1")));

        assertEquals(1, appointmentRepository.count());
        assertEquals(PrescriptionStatus.SCHEDULED,
                prescriptionRepository.findById(prescription.getId()).orElseThrow().getStatus());
        assertEquals(1, auditLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-02 integración: hueco adyacente exacto se acepta")
    void assignAdjacentAppointmentIntegration() throws Exception {
        Prescription first = pendingPrescription();
        Prescription second = pendingPrescription();

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(first, futureWeekdayAt(10, 0)))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(second, futureWeekdayAt(10, 30)))))
                .andExpect(status().isCreated());

        assertEquals(2, appointmentRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-03 integración: solapamiento parcial devuelve 409 y hace rollback")
    void assignOverlappingAppointmentIntegration() throws Exception {
        Prescription first = pendingPrescription();
        Prescription second = pendingPrescription();

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(first, futureWeekdayAt(10, 0)))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(second, futureWeekdayAt(10, 14)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        assertEquals(1, appointmentRepository.count());
        assertEquals(PrescriptionStatus.PENDING_APPOINTMENT,
                prescriptionRepository.findById(second.getId()).orElseThrow().getStatus());
        assertEquals(1, auditLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-04 integración: prescripción ya citada devuelve 409")
    void assignAlreadyScheduledPrescriptionIntegration() throws Exception {
        Prescription prescription = pendingPrescription();
        prescription.markAsScheduled();
        prescriptionRepository.save(prescription);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(prescription, futureWeekdayAt(10, 0)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        assertEquals(0, appointmentRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-05 integración: fecha pasada y notas largas devuelven 400")
    void assignInvalidAppointmentIntegration() throws Exception {
        Prescription prescription = pendingPrescription();

        AppointmentCreateRequestDTO past = request(prescription, LocalDateTime.now().minusMinutes(1));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(past)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        AppointmentCreateRequestDTO longNotes = request(prescription, futureWeekdayAt(10, 0));
        longNotes.setNotes("n".repeat(501));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(longNotes)))
                .andExpect(status().isBadRequest());

        assertEquals(0, appointmentRepository.count());
        assertEquals(PrescriptionStatus.PENDING_APPOINTMENT,
                prescriptionRepository.findById(prescription.getId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("TC-SRV-06 integración: prescripción o sala inexistente devuelve 404")
    void assignNotFoundIntegration() throws Exception {
        Prescription prescription = pendingPrescription();
        AppointmentCreateRequestDTO missingPrescription = new AppointmentCreateRequestDTO(
                999999L, room.getId(), futureWeekdayAt(10, 0), null);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingPrescription)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        AppointmentCreateRequestDTO missingRoom = new AppointmentCreateRequestDTO(
                prescription.getId(), 999999L, futureWeekdayAt(10, 0), null);
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingRoom)))
                .andExpect(status().isNotFound());

        assertEquals(0, appointmentRepository.count());
    }

    @Test
    @DisplayName("Sala bloqueada devuelve 404 y modalidad incompatible 409")
    void assignRoomStateIntegration() throws Exception {
        Prescription forBlocked = pendingPrescription();
        room.setStatus(RoomStatus.BLOCKED);
        diagnosticRoomRepository.save(room);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(forBlocked, futureWeekdayAt(10, 0)))))
                .andExpect(status().isNotFound());

        room.setStatus(RoomStatus.ACTIVE);
        room.setModality("RESONANCIA");
        diagnosticRoomRepository.save(room);

        Prescription forModality = pendingPrescription();
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(forModality, futureWeekdayAt(10, 0)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        assertEquals(0, appointmentRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-07 integración: sin token devuelve 401")
    void assignUnauthorizedIntegration() throws Exception {
        Prescription prescription = pendingPrescription();

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(prescription, futureWeekdayAt(10, 0)))))
                .andExpect(status().isUnauthorized());

        assertEquals(0, appointmentRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-08 integración: rol PATIENT devuelve 403")
    void assignForbiddenIntegration() throws Exception {
        Prescription prescription = pendingPrescription();

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(prescription, futureWeekdayAt(10, 0)))))
                .andExpect(status().isForbidden());

        assertEquals(0, appointmentRepository.count());
    }

    @Test
    @DisplayName("La cita persiste con el fin calculado y la auditoría registrada")
    void persistedAppointmentContainsCalculatedEnd() throws Exception {
        Prescription prescription = pendingPrescription();
        LocalDateTime start = futureWeekdayAt(12, 0);

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + admissionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(prescription, start))))
                .andExpect(status().isCreated());

        var saved = appointmentRepository.findAll().get(0);
        assertNotNull(saved.getCreatedAt());
        assertEquals(AppointmentStatus.SCHEDULED, saved.getStatus());
        assertEquals(start.plusMinutes(30), saved.getScheduledEnd());
        assertEquals("admision1", saved.getAssignedBy());
    }

    private Prescription pendingPrescription() {
        Prescription prescription = new Prescription(
                patient.getId(),
                999L,
                procedure.getId(),
                PrescriptionPriority.NORMAL,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);
        return prescriptionRepository.save(prescription);
    }

    private AppointmentCreateRequestDTO request(Prescription prescription, LocalDateTime start) {
        return new AppointmentCreateRequestDTO(
                prescription.getId(), room.getId(), start, "Silla de ruedas");
    }

    private static LocalDateTime futureWeekdayAt(int hour, int minute) {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }
}
