package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.exception.AppointmentOverlapException;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.PrescriptionNotFoundException;
import es.uclm.esi.iso2.c5.exception.PrescriptionNotPendingException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoomNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoomNotAvailableException;
import es.uclm.esi.iso2.c5.exception.UnauthorizedException;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.DiagnosticRoom;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.RoomStatus;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.DiagnosticRoomRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.service.impl.AppointmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    private static final Long PRESCRIPTION_ID = 1001L;
    private static final Long ROOM_ID = 5L;
    private static final Long PATIENT_ID = 101L;
    private static final Long PROCEDURE_ID = 3L;
    private static final String STAFF = "admision1";

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private DiagnosticRoomRepository diagnosticRoomRepository;
    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private ProcedureRepository procedureRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private IHisAppointmentPort hisAppointmentPort;

    private AppointmentServiceImpl appointmentService;

    private Patient patient;
    private Procedure procedure;
    private Prescription prescription;
    private DiagnosticRoom room;

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentServiceImpl(
                appointmentRepository,
                diagnosticRoomRepository,
                prescriptionRepository,
                procedureRepository,
                patientRepository,
                auditLogRepository,
                hisAppointmentPort);

        patient = new Patient();
        patient.setId(PATIENT_ID);
        patient.setActive(true);

        procedure = new Procedure();
        procedure.setId(PROCEDURE_ID);
        procedure.setType("TAC");
        procedure.setEstimatedDuration(30);
        procedure.setActive(true);

        prescription = new Prescription(
                PATIENT_ID,
                12L,
                PROCEDURE_ID,
                PrescriptionPriority.URGENT,
                "Dolor torácico agudo y disnea de 48 horas.",
                "Descartar tromboembolismo pulmonar mediante prueba.",
                null);
        setId(prescription, PRESCRIPTION_ID);

        room = new DiagnosticRoom("SALA-5", "Sala 5", "TAC", RoomStatus.ACTIVE, true);
        room.setId(ROOM_ID);
    }

    @Test
    @DisplayName("TC-SRV-01: asigna cita válida, calcula fin, persiste, audita y notifica al HIS")
    void assignAppointmentValid() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();

        AppointmentResponseDTO response = appointmentService.assignAppointment(validRequest(start), STAFF);

        assertNotNull(response);
        assertEquals(5001L, response.getId());
        assertEquals(PRESCRIPTION_ID, response.getPrescriptionId());
        assertEquals(PATIENT_ID, response.getPatientId());
        assertEquals(ROOM_ID, response.getRoomId());
        assertEquals(start, response.getScheduledStart());
        assertEquals(start.plusMinutes(30), response.getScheduledEnd());
        assertEquals(AppointmentStatus.SCHEDULED, response.getStatus());
        assertEquals("Silla de ruedas", response.getNotes());
        assertEquals(STAFF, response.getAssignedBy());
        assertEquals(PrescriptionStatus.SCHEDULED, prescription.getStatus());

        verify(appointmentRepository).countOverlapping(
                eq(ROOM_ID), eq(AppointmentStatus.SCHEDULED), eq(start), eq(start.plusMinutes(30)));
        verify(prescriptionRepository).save(prescription);
        verify(hisAppointmentPort).notifyAppointmentScheduled(response);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertEquals(STAFF, auditCaptor.getValue().getUsername());
        assertEquals("APPOINTMENT_ASSIGNED", auditCaptor.getValue().getEventType());
        assertTrue(auditCaptor.getValue().isSuccess());
    }

    @Test
    @DisplayName("TC-SRV-02: permite un hueco adyacente exacto sin solapamiento")
    void assignAppointmentAdjacentSlot() {
        LocalDateTime start = futureWeekdayAt(10, 15);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();

        AppointmentResponseDTO response = appointmentService.assignAppointment(validRequest(start), STAFF);

        assertEquals(start, response.getScheduledStart());
        assertEquals(start.plusMinutes(30), response.getScheduledEnd());
        verify(appointmentRepository).countOverlapping(
                eq(ROOM_ID), eq(AppointmentStatus.SCHEDULED), eq(start), eq(start.plusMinutes(30)));
    }

    @Test
    @DisplayName("TC-SRV-03: rechaza solapamiento parcial en la sala")
    void assignAppointmentOverlap() {
        LocalDateTime start = futureWeekdayAt(10, 14);
        stubValidLookups();
        stubOverlapCount(1L);

        assertThrows(AppointmentOverlapException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        verify(appointmentRepository, never()).save(any(Appointment.class));
        verify(prescriptionRepository, never()).save(any(Prescription.class));
        verify(hisAppointmentPort, never()).notifyAppointmentScheduled(any());
    }

    @Test
    @DisplayName("TC-SRV-04: rechaza una prescripción que ya no está pendiente de cita")
    void assignAppointmentPrescriptionAlreadyScheduled() {
        prescription.markAsScheduled();
        when(prescriptionRepository.findById(PRESCRIPTION_ID)).thenReturn(Optional.of(prescription));

        assertThrows(PrescriptionNotPendingException.class,
                () -> appointmentService.assignAppointment(validRequest(futureWeekdayAt(10, 0)), STAFF));

        verifyNoInteractions(patientRepository, procedureRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("TC-SRV-06: prescripción inexistente devuelve 404 lógico")
    void assignAppointmentPrescriptionNotFound() {
        when(prescriptionRepository.findById(PRESCRIPTION_ID)).thenReturn(Optional.empty());

        assertThrows(PrescriptionNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(futureWeekdayAt(10, 0)), STAFF));

        verifyNoInteractions(patientRepository, procedureRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("TC-SRV-06: sala inexistente devuelve 404 lógico")
    void assignAppointmentRoomNotFound() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubPrescriptionPatientProcedure();
        when(diagnosticRoomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.empty());

        assertThrows(RoomNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        verify(appointmentRepository, never()).save(any(Appointment.class));
        verify(hisAppointmentPort, never()).notifyAppointmentScheduled(any());
    }

    @Test
    @DisplayName("Sala bloqueada o inactiva devuelve 404 lógico")
    void assignAppointmentRoomNotOperational() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubPrescriptionPatientProcedure();
        room.setStatus(RoomStatus.BLOCKED);
        when(diagnosticRoomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.of(room));

        assertThrows(RoomNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));
    }

    @Test
    @DisplayName("Sala con modalidad incompatible devuelve 409 lógico")
    void assignAppointmentIncompatibleRoom() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubPrescriptionPatientProcedure();
        room.setModality("RESONANCIA");
        when(diagnosticRoomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.of(room));

        assertThrows(RoomNotAvailableException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        room.setModality(null);
        assertThrows(RoomNotAvailableException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    @DisplayName("TC-SRV-05: rechaza fecha pasada")
    void assignAppointmentPastDate() {
        AppointmentCreateRequestDTO request = validRequest(LocalDateTime.now().minusMinutes(1));

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(request, STAFF));

        assertTrue(ex.getMessage().toLowerCase().contains("futuras"));
        verifyNoInteractions(prescriptionRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("TC-SRV-05: rechaza notas de más de 500 caracteres")
    void assignAppointmentNotesTooLong() {
        AppointmentCreateRequestDTO request = validRequest(futureWeekdayAt(10, 0));
        request.setNotes("n".repeat(501));

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(request, STAFF));

        assertTrue(ex.getMessage().contains("500"));
        verifyNoInteractions(prescriptionRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("Acepta notas de exactamente 500 caracteres y normaliza las vacías")
    void assignAppointmentNotesBoundaries() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();

        AppointmentCreateRequestDTO maxNotes = validRequest(start);
        maxNotes.setNotes("n".repeat(500));
        AppointmentResponseDTO response = appointmentService.assignAppointment(maxNotes, STAFF);
        assertEquals(500, response.getNotes().length());

        resetPrescriptionStatus();
        AppointmentCreateRequestDTO blankNotes = validRequest(start);
        blankNotes.setNotes("   ");
        AppointmentResponseDTO blankResponse = appointmentService.assignAppointment(blankNotes, STAFF);
        assertNull(blankResponse.getNotes());
    }

    @Test
    @DisplayName("Valores límite: IDs mínimos válidos, apertura exacta y notas vacías")
    void assignAppointmentMinimumValidBoundaries() {
        LocalDateTime start = futureWeekdayAt(8, 0);
        setId(prescription, 1L);
        room.setId(1L);
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(procedureRepository.findById(PROCEDURE_ID)).thenReturn(Optional.of(procedure));
        when(diagnosticRoomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(appointmentRepository.countOverlapping(
                eq(1L), eq(AppointmentStatus.SCHEDULED), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(0L);
        stubSave();

        AppointmentResponseDTO response = appointmentService.assignAppointment(
                new AppointmentCreateRequestDTO(1L, 1L, start, ""), STAFF);

        assertEquals(start, response.getScheduledStart());
        assertEquals(start.plusMinutes(30), response.getScheduledEnd());
        assertNull(response.getNotes());
    }

    @Test
    @DisplayName("Rechaza solicitud nula o identificadores no positivos")
    void assignAppointmentInvalidRequest() {
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(null, STAFF));

        AppointmentCreateRequestDTO nullPrescription = validRequest(futureWeekdayAt(10, 0));
        nullPrescription.setPrescriptionId(null);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(nullPrescription, STAFF));

        AppointmentCreateRequestDTO zeroPrescription = validRequest(futureWeekdayAt(10, 0));
        zeroPrescription.setPrescriptionId(0L);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(zeroPrescription, STAFF));

        AppointmentCreateRequestDTO nullRoom = validRequest(futureWeekdayAt(10, 0));
        nullRoom.setRoomId(null);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(nullRoom, STAFF));

        AppointmentCreateRequestDTO negativeRoom = validRequest(futureWeekdayAt(10, 0));
        negativeRoom.setRoomId(-1L);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(negativeRoom, STAFF));

        AppointmentCreateRequestDTO nullStart = validRequest(futureWeekdayAt(10, 0));
        nullStart.setScheduledStart(null);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(nullStart, STAFF));

        verifyNoInteractions(prescriptionRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("Acepta notas nulas y rechaza citas que cruzan la medianoche")
    void assignAppointmentNullNotesAndMidnightCrossing() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();

        AppointmentCreateRequestDTO nullNotes = validRequest(start);
        nullNotes.setNotes(null);
        AppointmentResponseDTO response = appointmentService.assignAppointment(nullNotes, STAFF);
        assertNull(response.getNotes());

        resetPrescriptionStatus();
        LocalDateTime lateStart = futureWeekdayAt(23, 30);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(validRequest(lateStart), STAFF));
    }

    @Test
    @DisplayName("Rechaza personal de admisión sin identificar")
    void assignAppointmentWithoutStaff() {
        assertThrows(UnauthorizedException.class,
                () -> appointmentService.assignAppointment(validRequest(futureWeekdayAt(10, 0)), "  "));
        verifyNoInteractions(prescriptionRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("Rechaza citas en fin de semana")
    void assignAppointmentWeekend() {
        LocalDateTime saturday = nextSaturdayAt(10, 0);
        stubPrescriptionPatientProcedure();

        InvalidSearchCriteriaException ex = assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(validRequest(saturday), STAFF));

        assertTrue(ex.getMessage().toLowerCase().contains("lunes a viernes"));
        verify(appointmentRepository, never()).save(any(Appointment.class));
    }

    @Test
    @DisplayName("Rechaza citas que empiezan antes de la franja operativa")
    void assignAppointmentBeforeOpening() {
        LocalDateTime start = futureWeekdayAt(7, 59);
        stubPrescriptionPatientProcedure();

        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));
    }

    @Test
    @DisplayName("Acepta el límite de cierre exacto y rechaza si el fin lo supera")
    void assignAppointmentClosingBoundary() {
        LocalDateTime exactClose = futureWeekdayAt(19, 30);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();
        AppointmentResponseDTO response = appointmentService.assignAppointment(validRequest(exactClose), STAFF);
        assertEquals(exactClose.plusMinutes(30), response.getScheduledEnd());

        resetPrescriptionStatus();
        LocalDateTime crossesClose = futureWeekdayAt(19, 45);
        assertThrows(InvalidSearchCriteriaException.class,
                () -> appointmentService.assignAppointment(validRequest(crossesClose), STAFF));
    }

    @Test
    @DisplayName("Paciente inexistente o inactivo devuelve 404 lógico")
    void assignAppointmentPatientInvalid() {
        when(prescriptionRepository.findById(PRESCRIPTION_ID)).thenReturn(Optional.of(prescription));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(futureWeekdayAt(10, 0)), STAFF));

        patient.setActive(false);
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(futureWeekdayAt(10, 0)), STAFF));

        verifyNoInteractions(procedureRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("Modalidad inexistente, inactiva o sin duración devuelve 404 lógico")
    void assignAppointmentProcedureInvalid() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        when(prescriptionRepository.findById(PRESCRIPTION_ID)).thenReturn(Optional.of(prescription));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));

        when(procedureRepository.findById(PROCEDURE_ID)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        procedure.setActive(false);
        when(procedureRepository.findById(PROCEDURE_ID)).thenReturn(Optional.of(procedure));
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        procedure.setActive(true);
        procedure.setEstimatedDuration(null);
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        procedure.setEstimatedDuration(0);
        assertThrows(ResourceNotFoundException.class,
                () -> appointmentService.assignAppointment(validRequest(start), STAFF));

        verifyNoInteractions(diagnosticRoomRepository, appointmentRepository, hisAppointmentPort);
    }

    @Test
    @DisplayName("Un fallo del HIS no revierte la cita (notificación best-effort)")
    void assignAppointmentHisFailureDoesNotRollback() {
        LocalDateTime start = futureWeekdayAt(10, 0);
        stubValidLookups();
        stubOverlapCount(0L);
        stubSave();
        doThrow(new IllegalStateException("HIS caído"))
                .when(hisAppointmentPort).notifyAppointmentScheduled(any());

        AppointmentResponseDTO response = appointmentService.assignAppointment(validRequest(start), STAFF);

        assertEquals(5001L, response.getId());
        verify(appointmentRepository).save(any(Appointment.class));
        verify(prescriptionRepository).save(prescription);
    }

    private AppointmentCreateRequestDTO validRequest(LocalDateTime start) {
        return new AppointmentCreateRequestDTO(
                PRESCRIPTION_ID, ROOM_ID, start, "Silla de ruedas");
    }

    private void stubValidLookups() {
        stubPrescriptionPatientProcedure();
        when(diagnosticRoomRepository.findByIdForUpdate(ROOM_ID)).thenReturn(Optional.of(room));
    }

    private void stubPrescriptionPatientProcedure() {
        when(prescriptionRepository.findById(PRESCRIPTION_ID)).thenReturn(Optional.of(prescription));
        when(patientRepository.findById(PATIENT_ID)).thenReturn(Optional.of(patient));
        when(procedureRepository.findById(PROCEDURE_ID)).thenReturn(Optional.of(procedure));
    }

    private void stubOverlapCount(long count) {
        when(appointmentRepository.countOverlapping(
                eq(ROOM_ID), eq(AppointmentStatus.SCHEDULED), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(count);
    }

    private void stubSave() {
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            setId(saved, 5001L);
            setCreatedAt(saved, LocalDateTime.of(2026, 12, 1, 9, 0));
            return saved;
        });
        when(prescriptionRepository.save(any(Prescription.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static LocalDateTime futureWeekdayAt(int hour, int minute) {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }

    private static LocalDateTime nextSaturdayAt(int hour, int minute) {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() != DayOfWeek.SATURDAY) {
            date = date.plusDays(1);
        }
        return LocalDateTime.of(date, LocalTime.of(hour, minute));
    }

    private static void setId(Appointment appointment, Long id) {
        setField(appointment, "id", id);
    }

    private static void setCreatedAt(Appointment appointment, LocalDateTime createdAt) {
        setField(appointment, "createdAt", createdAt);
    }

    private static void setId(Prescription prescription, Long id) {
        setField(prescription, "id", id);
    }

    private void resetPrescriptionStatus() {
        setField(prescription, "status", PrescriptionStatus.PENDING_APPOINTMENT);
    }

    private static void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
