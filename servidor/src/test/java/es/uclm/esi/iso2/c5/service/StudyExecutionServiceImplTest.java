package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.ExecutionStatus;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.service.impl.StudyExecutionServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyExecutionServiceImplTest {

    @Mock
    private StudyExecutionRepository studyExecutionRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private IRisStudyPort risStudyPort;

    private StudyExecutionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StudyExecutionServiceImpl(
                studyExecutionRepository,
                appointmentRepository,
                prescriptionRepository,
                risStudyPort);
    }

    private Appointment buildScheduledAppointment(Long id, Long prescriptionId) {
        Appointment appointment = new Appointment(
                prescriptionId,
                10L,
                20L,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 10, 30),
                "Notas cita",
                "admision1");
        appointment.setId(id);
        return appointment;
    }

    private Prescription buildScheduledPrescription(Long id) {
        Prescription prescription = new Prescription(
                10L, 2L, 3L, PrescriptionPriority.NORMAL,
                "Datos clínicos", "Justificación médica", null);
        prescription.markAsScheduled();
        return prescription;
    }

    @Test
    @DisplayName("TC-SRV-01: Registra ejecución sin incidencias, completa cita/prescripción y notifica RIS")
    void recordExecution_withoutIncidents_completesAndNotifiesRis() {
        Long appointmentId = 5001L;
        Long prescriptionId = 1001L;
        Appointment appointment = buildScheduledAppointment(appointmentId, prescriptionId);
        Prescription prescription = buildScheduledPrescription(prescriptionId);

        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                false,
                null,
                "   ",
                "1.2.840.1");

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(studyExecutionRepository.existsByAppointmentId(appointmentId)).thenReturn(false);
        when(studyExecutionRepository.existsByDicomStudyUid("1.2.840.1")).thenReturn(false);
        when(studyExecutionRepository.save(any(StudyExecution.class))).thenAnswer(inv -> {
            StudyExecution saved = inv.getArgument(0);
            saved.setId(7001L);
            return saved;
        });
        when(prescriptionRepository.findById(prescriptionId)).thenReturn(Optional.of(prescription));

        StudyExecutionResponseDTO response = service.recordExecution(appointmentId, request, "dr.lopez");

        assertNotNull(response);
        assertEquals(7001L, response.getId());
        assertEquals(appointmentId, response.getAppointmentId());
        assertEquals(prescriptionId, response.getPrescriptionId());
        assertEquals(ExecutionStatus.COMPLETED, response.getStatus());
        assertFalse(response.isHasIncidents());
        assertNull(response.getIncidentDescription());
        assertNull(response.getTechnicalNotes());
        assertEquals("1.2.840.1", response.getDicomStudyUid());
        assertEquals("dr.lopez", response.getRecordedBy());
        assertEquals(AppointmentStatus.COMPLETED, appointment.getStatus());
        assertEquals(PrescriptionStatus.COMPLETED, prescription.getStatus());

        verify(appointmentRepository).save(appointment);
        verify(prescriptionRepository).save(prescription);
        verify(risStudyPort).registerStudyExecution(response);
    }

    @Test
    @DisplayName("TC-SRV-02: Registra ejecución con incidencias en longitudes límite (2000/2000/128)")
    void recordExecution_withIncidentsAtMaxBoundary_savesCompletedWithIncidents() {
        Long appointmentId = 5002L;
        Appointment appointment = buildScheduledAppointment(appointmentId, 1002L);
        String maxIncident = "I".repeat(2000);
        String maxNotes = "N".repeat(2000);
        String maxUid = "1".repeat(128);

        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 11, 0),
                true,
                maxIncident,
                maxNotes,
                maxUid);

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(studyExecutionRepository.existsByAppointmentId(appointmentId)).thenReturn(false);
        when(studyExecutionRepository.existsByDicomStudyUid(maxUid)).thenReturn(false);
        when(studyExecutionRepository.save(any(StudyExecution.class))).thenAnswer(inv -> {
            StudyExecution saved = inv.getArgument(0);
            saved.setId(7002L);
            return saved;
        });
        when(prescriptionRepository.findById(1002L)).thenReturn(Optional.empty());

        StudyExecutionResponseDTO response = service.recordExecution(appointmentId, request, "dr.lopez");

        assertEquals(ExecutionStatus.COMPLETED_WITH_INCIDENTS, response.getStatus());
        assertTrue(response.isHasIncidents());
        assertEquals(2000, response.getIncidentDescription().length());
        assertEquals(2000, response.getTechnicalNotes().length());
        assertEquals(128, response.getDicomStudyUid().length());
        verify(risStudyPort).registerStudyExecution(response);
    }

    @Test
    @DisplayName("TC-SRV-03: Rechaza hasIncidents=true con descripción vacía o espacios")
    void recordExecution_incidentWithoutDescription_throwsIllegalArgument() {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.of(2026, 12, 1, 10, 50),
                true,
                "   ",
                null,
                "1.2.840.1");

        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(5001L, request, "dr.lopez"));
        verify(studyExecutionRepository, never()).save(any());
        verify(risStudyPort, never()).registerStudyExecution(any());
    }

    @Test
    @DisplayName("TC-SRV-04: Rechaza límites excedidos o parámetros obligatorios nulos")
    void recordExecution_invalidBoundaries_throwsIllegalArgument() {
        StudyExecutionRequestDTO uidTooLong = new StudyExecutionRequestDTO(
                LocalDateTime.now(), false, null, null, "1".repeat(129));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(1L, uidTooLong, "dr.lopez"));

        StudyExecutionRequestDTO notesTooLong = new StudyExecutionRequestDTO(
                LocalDateTime.now(), false, null, "N".repeat(2001), "1");
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(1L, notesTooLong, "dr.lopez"));

        StudyExecutionRequestDTO incidentTooLong = new StudyExecutionRequestDTO(
                LocalDateTime.now(), true, "I".repeat(2001), null, "1");
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(1L, incidentTooLong, "dr.lopez"));

        StudyExecutionRequestDTO validReq = new StudyExecutionRequestDTO(
                LocalDateTime.now(), false, null, null, "1");
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(0L, validReq, "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(-1L, validReq, "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.recordExecution(1L, validReq, "  "));
    }

    @Test
    @DisplayName("TC-SRV-05: Lanza EntityNotFoundException si la cita no existe")
    void recordExecution_appointmentNotFound_throwsEntityNotFound() {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.now(), false, null, null, "1.2.840.1");
        when(appointmentRepository.findById(999999L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.recordExecution(999999L, request, "dr.lopez"));
        verify(risStudyPort, never()).registerStudyExecution(any());
    }

    @Test
    @DisplayName("TC-SRV-06: Lanza IllegalStateException si la cita no está SCHEDULED, ya ejecutada o UID duplicado")
    void recordExecution_conflictStates_throwsIllegalState() {
        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                LocalDateTime.now(), false, null, null, "1.2.840.1");

        Appointment completed = buildScheduledAppointment(5003L, 1003L);
        completed.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(5003L)).thenReturn(Optional.of(completed));
        assertThrows(IllegalStateException.class,
                () -> service.recordExecution(5003L, request, "dr.lopez"));

        Appointment scheduled = buildScheduledAppointment(5004L, 1004L);
        when(appointmentRepository.findById(5004L)).thenReturn(Optional.of(scheduled));
        when(studyExecutionRepository.existsByAppointmentId(5004L)).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.recordExecution(5004L, request, "dr.lopez"));

        when(studyExecutionRepository.existsByAppointmentId(5004L)).thenReturn(false);
        when(studyExecutionRepository.existsByDicomStudyUid("1.2.840.1")).thenReturn(true);
        assertThrows(IllegalStateException.class,
                () -> service.recordExecution(5004L, request, "dr.lopez"));
    }
}
