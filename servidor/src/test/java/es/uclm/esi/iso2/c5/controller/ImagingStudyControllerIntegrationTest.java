package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.ExecutionStatus;
import es.uclm.esi.iso2.c5.model.ImagingAccessAction;
import es.uclm.esi.iso2.c5.model.ImagingAccessLog;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.ImagingAccessLogRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ImagingStudyControllerIntegrationTest {

    private static final String UID = "1.2.840.113619.2.55.3.604688119.868.1700000001.1";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private ImagingAccessLogRepository accessLogRepository;
    @Autowired
    private StudyExecutionRepository studyExecutionRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private PrescriptionRepository prescriptionRepository;
    @Autowired
    private ProcedureRepository procedureRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private UserRepository userRepository;

    private String doctorToken;
    private String admissionToken;
    private String patientToken;
    private Long doctorId;
    private Patient patient;
    private Procedure procedure;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        accessLogRepository.deleteAll();
        studyExecutionRepository.deleteAll();
        appointmentRepository.deleteAll();
        prescriptionRepository.deleteAll();
        procedureRepository.deleteAll();
        patientRepository.deleteAll();
        userRepository.deleteAll();

        User doctor = userRepository.save(
                new User("dr.lopez", "hash", "Dr. López", "DOCTOR", User.STATUS_ACTIVE));
        doctorId = doctor.getId();
        doctorToken = jwtTokenProvider.generateToken(doctor);

        User admission = userRepository.save(
                new User("admision1", "hash", "Admisión Uno", "ADMISSION", User.STATUS_ACTIVE));
        admissionToken = jwtTokenProvider.generateToken(admission);

        patient = new Patient();
        patient.setUsername("pat.cu-med-07");
        patient.setPasswordHash("hash");
        patient.setFullName("Paciente de Pruebas");
        patient.setDni("12345678Z");
        patient.setSip("12345678");
        patient.setFirstName("Paciente");
        patient.setLastName("de Pruebas");
        patient.setBirthDate(LocalDate.of(1985, 5, 15));
        patient.setGender("MALE");
        patient.setActive(true);
        patient = patientRepository.save(patient);
        patientToken = jwtTokenProvider.generateToken(patient);

        procedure = procedureRepository.save(new Procedure(
                "Angio-TC", "Tomografía computarizada", 30,
                "Puede requerir contraste intravenoso.", true, true));

        appointment = createAppointment();
        studyExecutionRepository.save(new StudyExecution(
                appointment.getId(),
                appointment.getPrescriptionId(),
                UID,
                ExecutionStatus.COMPLETED,
                false,
                null,
                null,
                LocalDateTime.of(2026, 12, 1, 10, 50),
                "dr.lopez"));
    }

    private Appointment createAppointment() {
        Prescription prescription = new Prescription(
                patient.getId(),
                doctorId,
                procedure.getId(),
                PrescriptionPriority.NORMAL,
                "Datos clínicos",
                "Justificación médica",
                null);
        prescription.markAsCompleted();
        prescription = prescriptionRepository.save(prescription);

        LocalDateTime start = LocalDateTime.of(2026, 12, 1, 10, 0);
        Appointment newAppointment = new Appointment(
                prescription.getId(),
                patient.getId(),
                20L,
                start,
                start.plusMinutes(30),
                "Cita de prueba CU-MED-07",
                "admision1");
        newAppointment.setStatus(AppointmentStatus.COMPLETED);
        return appointmentRepository.save(newAppointment);
    }

    private StudyExecution addStudy(LocalDateTime executedAt, String studyUid) {
        Appointment newAppointment = createAppointment();
        return studyExecutionRepository.save(new StudyExecution(
                newAppointment.getId(),
                newAppointment.getPrescriptionId(),
                studyUid,
                ExecutionStatus.COMPLETED,
                false,
                null,
                null,
                executedAt,
                "dr.lopez"));
    }

    @Test
    @DisplayName("TC-SRV-01: GET del listado devuelve los estudios ordenados y registra LIST_STUDIES")
    void getPatientImagingStudies_returnsSortedStudiesAndAudits() throws Exception {
        addStudy(LocalDateTime.of(2026, 12, 2, 8, 30), "1.2.840.113619.NEWER");

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId())
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].studyUid", is("1.2.840.113619.NEWER")))
                .andExpect(jsonPath("$[1].studyUid", is(UID)))
                .andExpect(jsonPath("$[1].testTypeName", is("Angio-TC")))
                .andExpect(jsonPath("$[1].appointmentId", is(appointment.getId().intValue())))
                .andExpect(jsonPath("$[1].reportStatus", notNullValue()))
                .andExpect(jsonPath("$[1].dicomImageCount", greaterThan(0)));

        List<ImagingAccessLog> logs = accessLogRepository.findByActionType(ImagingAccessAction.LIST_STUDIES);
        assertEquals(1, logs.size());
        assertEquals(patient.getId(), logs.get(0).getPatientId());
        assertNull(logs.get(0).getStudyUid());
        assertEquals("dr.lopez", logs.get(0).getDoctorUsername());
    }

    @Test
    @DisplayName("TC-SRV-02: Un paciente sin estudios devuelve 200 con lista vacía y audita el acceso")
    void getPatientImagingStudies_withoutStudies_returnsEmptyList() throws Exception {
        studyExecutionRepository.deleteAll();

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId())
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        assertEquals(1, accessLogRepository.findByActionType(ImagingAccessAction.LIST_STUDIES).size());
    }

    @Test
    @DisplayName("TC-SRV-06: Paciente inexistente devuelve 404 Not Found")
    void getPatientImagingStudies_unknownPatient_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 999999L)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isNotFound());

        assertEquals(0, accessLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-04: patientId nulo, 0, -1 o no numérico devuelve 400 Bad Request")
    void getPatientImagingStudies_invalidPatientId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", 0L)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", -1L)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", "abc")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-SRV-05: studyUid de 129 caracteres devuelve 400 Bad Request")
    void getDicomStudyDetail_tooLongStudyUid_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", "1".repeat(129))
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadRequest());

        assertEquals(0, accessLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-08: Sin token devuelve 401 y con rol ADMISSION o PATIENT devuelve 403")
    void getPatientImagingStudies_unauthorizedRoles() throws Exception {
        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId())
                        .header("Authorization", "Bearer " + admissionToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId())
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        assertEquals(0, accessLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-03: GET del detalle devuelve metadatos, informe y registra VIEW_DICOM")
    void getDicomStudyDetail_returnsDetailAndAudits() throws Exception {
        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", UID)
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studyUid", is(UID)))
                .andExpect(jsonPath("$.patientId", is(patient.getId().intValue())))
                .andExpect(jsonPath("$.modality", notNullValue()))
                .andExpect(jsonPath("$.seriesCount", greaterThan(0)))
                .andExpect(jsonPath("$.instanceUrls[0]", notNullValue()))
                .andExpect(jsonPath("$.reportText", notNullValue()))
                .andExpect(jsonPath("$.signedBy", notNullValue()))
                .andExpect(jsonPath("$.signedAt", notNullValue()));

        List<ImagingAccessLog> logs = accessLogRepository.findByActionType(ImagingAccessAction.VIEW_DICOM);
        assertEquals(1, logs.size());
        assertEquals(patient.getId(), logs.get(0).getPatientId());
        assertEquals(UID, logs.get(0).getStudyUid());
        assertEquals("dr.lopez", logs.get(0).getDoctorUsername());
    }

    @Test
    @DisplayName("TC-SRV-06b: Estudio inexistente devuelve 404 Not Found")
    void getDicomStudyDetail_unknownStudy_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", "1.2.404")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isNotFound());

        assertEquals(0, accessLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-07: Un fallo del PACS en el detalle devuelve 502 Bad Gateway")
    void getDicomStudyDetail_pacsFailure_returns502() throws Exception {
        addStudy(LocalDateTime.of(2026, 12, 2, 8, 30), "PACS-FAIL-1");

        mockMvc.perform(get("/api/v1/imaging-studies/{studyUid}/dicom", "PACS-FAIL-1")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadGateway());

        assertEquals(0, accessLogRepository.count());
    }

    @Test
    @DisplayName("TC-SRV-07b: Un fallo del PACS en el listado degrada el informe a UNAVAILABLE")
    void getPatientImagingStudies_pacsFailure_degradesReport() throws Exception {
        addStudy(LocalDateTime.of(2026, 12, 2, 8, 30), "PACS-FAIL-1");

        mockMvc.perform(get("/api/v1/patients/{patientId}/imaging-studies", patient.getId())
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].studyUid", is("PACS-FAIL-1")))
                .andExpect(jsonPath("$[0].reportStatus", is("UNAVAILABLE")))
                .andExpect(jsonPath("$[0].dicomImageCount", is(0)))
                .andExpect(jsonPath("$[1].reportStatus", notNullValue()));

        assertEquals(1, accessLogRepository.findByActionType(ImagingAccessAction.LIST_STUDIES).size());
    }
}
