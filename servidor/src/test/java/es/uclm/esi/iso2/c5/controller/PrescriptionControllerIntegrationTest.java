package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.User;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PrescriptionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private PrescriptionRepository prescriptionRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProcedureRepository procedureRepository;

    private Patient patient;
    private Procedure procedure;
    private String doctorToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        prescriptionRepository.deleteAll();
        patientRepository.deleteAll();
        procedureRepository.deleteAll();
        userRepository.deleteAll();

        User doctor = new User("dr.lopez", "hash", "Dra. Lopez", "DOCTOR", User.STATUS_ACTIVE);
        doctor = userRepository.save(doctor);
        doctorToken = jwtTokenProvider.generateToken(doctor);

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

        procedure = new Procedure("TAC Torácico", "Radiografía", 30, "Ayuno 4h", true, true);
        procedure.setActive(true);
        procedure = procedureRepository.save(procedure);
    }

    @Test
    @DisplayName("TC-SRV-01 integración: crea prescripción válida, persiste y devuelve 201")
    void createPrescriptionIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                patient.getId(), procedure.getId(), PrescriptionPriority.URGENT,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                "Paciente con alergia leve a contrastes yodados.");

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.patientId", is(patient.getId().intValue())))
                .andExpect(jsonPath("$.testTypeId", is(procedure.getId().intValue())))
                .andExpect(jsonPath("$.status", is("PENDING_APPOINTMENT")))
                .andExpect(jsonPath("$.priority", is("URGENT")));

        assertEquals(1, prescriptionRepository.count());
        assertEquals("PENDING_APPOINTMENT", prescriptionRepository.findAll().get(0).getStatus().name());
    }

    @Test
    @DisplayName("TC-SRV-04 integración: validación Bean Validation devuelve 400")
    void createPrescriptionValidationIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                patient.getId(), procedure.getId(), PrescriptionPriority.NORMAL,
                "short", "", null);

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        assertEquals(0, prescriptionRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-06 integración: prioridad inválida devuelve 400")
    void createPrescriptionInvalidPriorityIntegration() throws Exception {
        String invalidJson = """
                {
                  "patientId": %d,
                  "testTypeId": %d,
                  "priority": "INVALID",
                  "clinicalData": "Dolor torácico agudo y disnea de 48 horas.",
                  "medicalJustification": "Descartar tromboembolismo pulmonar mediante prueba."
                }
                """.formatted(patient.getId(), procedure.getId());

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        assertEquals(0, prescriptionRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-07 integración: paciente inexistente devuelve 404")
    void createPrescriptionPatientNotFoundIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                999999L, procedure.getId(), PrescriptionPriority.NORMAL,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        assertEquals(0, prescriptionRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-08 integración: tipo de prueba inexistente devuelve 404")
    void createPrescriptionProcedureNotFoundIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                patient.getId(), 999999L, PrescriptionPriority.NORMAL,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        assertEquals(0, prescriptionRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-09 integración: sin token devuelve 401")
    void createPrescriptionUnauthorizedIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                patient.getId(), procedure.getId(), PrescriptionPriority.NORMAL,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);

        mockMvc.perform(post("/api/v1/prescriptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-SRV-10 integración: rol no DOCTOR devuelve 403")
    void createPrescriptionForbiddenIntegration() throws Exception {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                patient.getId(), procedure.getId(), PrescriptionPriority.NORMAL,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);

        mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + patientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        assertEquals(0, prescriptionRepository.count());
    }
}
