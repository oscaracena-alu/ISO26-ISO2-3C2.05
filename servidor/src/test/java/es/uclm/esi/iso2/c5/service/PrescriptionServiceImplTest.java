package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.service.impl.PrescriptionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PrescriptionServiceImplTest {

    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProcedureRepository procedureRepository;
    @Mock
    private IHceIntegrationPort hceIntegrationPort;

    private PrescriptionServiceImpl prescriptionService;

    private Patient patient;
    private User doctor;
    private Procedure procedure;

    @BeforeEach
    void setUp() {
        prescriptionService = new PrescriptionServiceImpl(
                prescriptionRepository,
                patientRepository,
                userRepository,
                procedureRepository,
                hceIntegrationPort);

        patient = new Patient();
        patient.setId(101L);
        patient.setActive(true);

        doctor = new User();
        doctor.setId(12L);
        doctor.setUsername("dr.lopez");
        doctor.setRole("DOCTOR");
        doctor.setAccountStatus(User.STATUS_ACTIVE);

        procedure = new Procedure();
        procedure.setId(3L);
        procedure.setActive(true);
    }

    @Test
    @DisplayName("TC-SRV-01: crea prescripción válida, persiste y notifica HCE")
    void createPrescriptionValid() {
        PrescriptionCreateRequestDTO request = validRequest();
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.of(doctor));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(invocation -> {
            Prescription saved = invocation.getArgument(0);
            setId(saved, 1001L);
            setCreatedAt(saved, LocalDateTime.of(2026, 11, 24, 11, 15));
            return saved;
        });

        PrescriptionResponseDTO response = prescriptionService.createPrescription(request, "dr.lopez");

        assertNotNull(response);
        assertEquals(1001L, response.getId());
        assertEquals(101L, response.getPatientId());
        assertEquals(12L, response.getDoctorId());
        assertEquals(3L, response.getTestTypeId());
        assertEquals(PrescriptionPriority.URGENT, response.getPriority());
        assertEquals(PrescriptionStatus.PENDING_APPOINTMENT, response.getStatus());
        verify(prescriptionRepository).save(any(Prescription.class));
        verify(hceIntegrationPort).notifyPrescriptionCreated(any(PrescriptionResponseDTO.class));
    }

    @Test
    @DisplayName("TC-SRV-02: acepta límites inferiores válidos y normaliza observaciones vacías")
    void createPrescriptionLowerBounds() {
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                1L, 1L, PrescriptionPriority.NORMAL,
                "1234567890",
                "abcdefghij",
                "");
        patient.setId(1L);
        procedure.setId(1L);
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.of(doctor));
        when(procedureRepository.findById(1L)).thenReturn(Optional.of(procedure));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        prescriptionService.createPrescription(request, "dr.lopez");

        ArgumentCaptor<Prescription> captor = ArgumentCaptor.forClass(Prescription.class);
        verify(prescriptionRepository).save(captor.capture());
        assertNull(captor.getValue().getObservations());
        assertEquals(PrescriptionStatus.PENDING_APPOINTMENT, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("TC-SRV-03: acepta límites superiores válidos")
    void createPrescriptionUpperBounds() {
        String maxText = "a".repeat(2000);
        String maxObs = "b".repeat(1000);
        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                101L, 3L, PrescriptionPriority.PREFERENT, maxText, maxText, maxObs);
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.of(doctor));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure));
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PrescriptionResponseDTO response = prescriptionService.createPrescription(request, "dr.lopez");

        assertEquals(2000, response.getClinicalData().length());
        assertEquals(2000, response.getMedicalJustification().length());
        assertEquals(1000, response.getObservations().length());
    }

    @Test
    @DisplayName("TC-SRV-04: rechaza datos clínicos por debajo del mínimo")
    void createPrescriptionClinicalDataTooShort() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setClinicalData("123456789");

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        assertTrue(ex.getMessage().contains("10") && ex.getMessage().contains("2000"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("TC-SRV-04: rechaza justificación médica por encima del máximo")
    void createPrescriptionJustificationTooLong() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setMedicalJustification("a".repeat(2001));

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        assertTrue(ex.getMessage().contains("justificación") || ex.getMessage().toLowerCase().contains("justificacion"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("TC-SRV-05: rechaza observaciones por encima del máximo")
    void createPrescriptionObservationsTooLong() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setObservations("o".repeat(1001));

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        assertTrue(ex.getMessage().contains("1000"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("TC-SRV-06: rechaza prioridad nula")
    void createPrescriptionInvalidPriority() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setPriority(null);

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        assertTrue(ex.getMessage().toLowerCase().contains("prioridad"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("Conjetura: rechaza IDs no positivos")
    void createPrescriptionInvalidIds() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setPatientId(0L);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));

        request.setPatientId(101L);
        request.setTestTypeId(-1L);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("TC-SRV-07: paciente inexistente devuelve 404 lógico")
    void createPrescriptionPatientNotFound() {
        PrescriptionCreateRequestDTO request = validRequest();
        when(patientRepository.findById(999999L)).thenReturn(Optional.empty());
        request.setPatientId(999999L);

        assertThrows(ResourceNotFoundException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("TC-SRV-08: tipo de prueba inexistente devuelve 404 lógico")
    void createPrescriptionProcedureNotFound() {
        PrescriptionCreateRequestDTO request = validRequest();
        request.setTestTypeId(999999L);
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.of(doctor));
        when(procedureRepository.findById(999999L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        assertTrue(ex.getMessage().contains("modalidad diagnóstica") || ex.getMessage().toLowerCase().contains("modalidad"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("Conjetura: doctor no válido devuelve 404 lógico")
    void createPrescriptionDoctorNotFound() {
        PrescriptionCreateRequestDTO request = validRequest();
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("Rechaza paciente inactivo")
    void createPrescriptionInactivePatient() {
        patient.setActive(false);
        PrescriptionCreateRequestDTO request = validRequest();
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));

        assertThrows(ResourceNotFoundException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
    }

    @Test
    @DisplayName("Rechaza modalidad inactiva")
    void createPrescriptionInactiveProcedure() {
        procedure.setActive(false);
        PrescriptionCreateRequestDTO request = validRequest();
        when(patientRepository.findById(101L)).thenReturn(Optional.of(patient));
        when(userRepository.findByUsername("dr.lopez")).thenReturn(Optional.of(doctor));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure));

        assertThrows(ResourceNotFoundException.class,
                () -> prescriptionService.createPrescription(request, "dr.lopez"));
        verifyNoInteractions(prescriptionRepository, hceIntegrationPort);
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

    private void setId(Prescription prescription, Long id) {
        try {
            var field = Prescription.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(prescription, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private void setCreatedAt(Prescription prescription, LocalDateTime createdAt) {
        try {
            var field = Prescription.class.getDeclaredField("createdAt");
            field.setAccessible(true);
            field.set(prescription, createdAt);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
