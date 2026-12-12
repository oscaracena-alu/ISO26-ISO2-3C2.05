package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingReportSummaryDTO;
import es.uclm.esi.iso2.c5.dto.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.exception.PacsIntegrationException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.ExecutionStatus;
import es.uclm.esi.iso2.c5.model.ImagingAccessAction;
import es.uclm.esi.iso2.c5.model.ImagingAccessLog;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.ImagingAccessLogRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.service.impl.ImagingStudyServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImagingStudyServiceImplTest {

    private static final String UID = "1.2.840.113619.2.55.3.1";

    @Mock
    private StudyExecutionRepository studyExecutionRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private ProcedureRepository procedureRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ImagingAccessLogRepository accessLogRepository;
    @Mock
    private IPacsClientPort pacsClientPort;

    private ImagingStudyServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ImagingStudyServiceImpl(
                studyExecutionRepository,
                appointmentRepository,
                prescriptionRepository,
                procedureRepository,
                patientRepository,
                accessLogRepository,
                pacsClientPort);
    }

    private Appointment appointment(Long id, Long patientId, Long prescriptionId, LocalDateTime start) {
        Appointment appointment = new Appointment(
                prescriptionId, patientId, 20L, start, start.plusMinutes(30), null, "admision1");
        appointment.setId(id);
        return appointment;
    }

    private Prescription prescription(Long testTypeId) {
        return new Prescription(
                101L, 2L, testTypeId, PrescriptionPriority.NORMAL,
                "Datos clínicos", "Justificación médica", null);
    }

    private Procedure procedure(Long id, String name) {
        Procedure procedure = new Procedure(
                name, "Tomografía computarizada", 30, null, false, false);
        procedure.setId(id);
        return procedure;
    }

    private StudyExecution execution(Long id,
                                     Long appointmentId,
                                     Long prescriptionId,
                                     String uid,
                                     LocalDateTime executedAt) {
        StudyExecution execution = new StudyExecution(
                appointmentId, prescriptionId, uid, ExecutionStatus.COMPLETED,
                false, null, null, executedAt, "dr.lopez");
        execution.setId(id);
        return execution;
    }

    @Test
    @DisplayName("TC-SRV-01: Lista los estudios del paciente ordenados por fecha descendente y audita LIST_STUDIES")
    void getPatientImagingStudies_returnsSortedStudiesAndAudits() {
        Long patientId = 101L;
        LocalDateTime older = LocalDateTime.of(2026, 11, 15, 9, 20);
        LocalDateTime newer = LocalDateTime.of(2026, 12, 1, 10, 50);
        Appointment olderAppointment = appointment(5002L, patientId, 1002L, older);
        Appointment newerAppointment = appointment(5001L, patientId, 1001L, newer);
        StudyExecution olderExecution = execution(7002L, 5002L, 1002L, "1.2.OLD", older);
        StudyExecution newerExecution = execution(7001L, 5001L, 1001L, "1.2.NEW", newer);

        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(appointmentRepository.findByPatientId(patientId))
                .thenReturn(List.of(olderAppointment, newerAppointment));
        when(studyExecutionRepository.findByAppointmentIdIn(any()))
                .thenReturn(List.of(olderExecution, newerExecution));

        Prescription olderPrescription = prescription(4L);
        Prescription newerPrescription = prescription(3L);
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.of(newerPrescription));
        when(prescriptionRepository.findById(1002L)).thenReturn(Optional.of(olderPrescription));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure(3L, "Angio-TC")));
        when(procedureRepository.findById(4L)).thenReturn(Optional.of(procedure(4L, "Tórax")));

        when(pacsClientPort.fetchReportSummary("1.2.NEW"))
                .thenReturn(new ImagingReportSummaryDTO(8001L, "SIGNED", "Resumen nuevo", 124));
        when(pacsClientPort.fetchReportSummary("1.2.OLD"))
                .thenReturn(new ImagingReportSummaryDTO(8002L, "PENDING", "Resumen antiguo", 2));

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(patientId, "dr.lopez");

        assertEquals(2, studies.size());
        ImagingStudySummaryDTO first = studies.get(0);
        assertEquals("1.2.NEW", first.getStudyUid());
        assertEquals(5001L, first.getAppointmentId());
        assertEquals(1001L, first.getPrescriptionId());
        assertEquals("Angio-TC", first.getTestTypeName());
        assertEquals(newer, first.getStudyDate());
        assertEquals(8001L, first.getReportId());
        assertEquals("SIGNED", first.getReportStatus());
        assertEquals("Resumen nuevo", first.getReportSummary());
        assertEquals(124, first.getDicomImageCount());
        assertEquals("1.2.OLD", studies.get(1).getStudyUid());

        ArgumentCaptor<ImagingAccessLog> captor = ArgumentCaptor.forClass(ImagingAccessLog.class);
        verify(accessLogRepository).save(captor.capture());
        ImagingAccessLog log = captor.getValue();
        assertEquals(patientId, log.getPatientId());
        assertNull(log.getStudyUid());
        assertEquals("dr.lopez", log.getDoctorUsername());
        assertEquals(ImagingAccessAction.LIST_STUDIES, log.getActionType());
    }

    @Test
    @DisplayName("TC-SRV-02: Un paciente sin estudios devuelve lista vacía y audita el acceso")
    void getPatientImagingStudies_withoutStudies_returnsEmptyListAndAudits() {
        Long patientId = 102L;
        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(appointmentRepository.findByPatientId(patientId)).thenReturn(List.of());

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(patientId, " dr.lopez ");

        assertTrue(studies.isEmpty());
        verifyNoInteractions(studyExecutionRepository, prescriptionRepository, procedureRepository, pacsClientPort);
        ArgumentCaptor<ImagingAccessLog> captor = ArgumentCaptor.forClass(ImagingAccessLog.class);
        verify(accessLogRepository).save(captor.capture());
        assertEquals(ImagingAccessAction.LIST_STUDIES, captor.getValue().getActionType());
        assertEquals("dr.lopez", captor.getValue().getDoctorUsername());
    }

    @Test
    @DisplayName("TC-SRV-01b: patientId=1 es el límite válido mínimo y devuelve lista vacía auditada")
    void getPatientImagingStudies_minimumValidPatientId_returnsEmptyList() {
        when(patientRepository.existsById(1L)).thenReturn(true);
        when(appointmentRepository.findByPatientId(1L)).thenReturn(List.of());

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(1L, "dr.lopez");

        assertTrue(studies.isEmpty());
        verify(accessLogRepository).save(any(ImagingAccessLog.class));
    }

    @Test
    @DisplayName("TC-SRV-06: Paciente inexistente devuelve PatientNotFoundException (404) sin auditar")
    void getPatientImagingStudies_patientNotFound_throwsAndDoesNotAudit() {
        when(patientRepository.existsById(999999L)).thenReturn(false);

        assertThrows(PatientNotFoundException.class,
                () -> service.getPatientImagingStudies(999999L, "dr.lopez"));
        verify(accessLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-SRV-04: patientId nulo, 0 o negativo se rechaza con IllegalArgumentException (400)")
    void getPatientImagingStudies_invalidPatientId_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getPatientImagingStudies(null, "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.getPatientImagingStudies(0L, "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.getPatientImagingStudies(-1L, "dr.lopez"));

        verifyNoInteractions(patientRepository, accessLogRepository, pacsClientPort);
    }

    @Test
    @DisplayName("TC-SRV-04b: Un doctorUsername nulo o en blanco se rechaza con IllegalArgumentException (400)")
    void imagingStudies_blankDoctorUsername_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getPatientImagingStudies(1L, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.getPatientImagingStudies(1L, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail(UID, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail(UID, "   "));

        verifyNoInteractions(patientRepository, studyExecutionRepository,
                accessLogRepository, pacsClientPort);
    }

    @Test
    @DisplayName("TC-SRV-07b: Un fallo del PACS degrada solo ese estudio del listado a UNAVAILABLE")
    void getPatientImagingStudies_pacsFailure_degradesSummary() {
        Long patientId = 103L;
        LocalDateTime date = LocalDateTime.of(2026, 12, 1, 10, 50);
        Appointment appointment = appointment(5001L, patientId, 1001L, date);
        StudyExecution execution = execution(7001L, 5001L, 1001L, "PACS-FAIL-1", date);

        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(appointmentRepository.findByPatientId(patientId)).thenReturn(List.of(appointment));
        when(studyExecutionRepository.findByAppointmentIdIn(any())).thenReturn(List.of(execution));
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.of(prescription(3L)));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure(3L, "Angio-TC")));
        when(pacsClientPort.fetchReportSummary("PACS-FAIL-1"))
                .thenThrow(new PacsIntegrationException("PACS caído"));

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(patientId, "dr.lopez");

        assertEquals(1, studies.size());
        ImagingStudySummaryDTO summary = studies.get(0);
        assertEquals(ImagingStudyServiceImpl.REPORT_STATUS_UNAVAILABLE, summary.getReportStatus());
        assertNull(summary.getReportId());
        assertNull(summary.getReportSummary());
        assertEquals(0, summary.getDicomImageCount());
        assertEquals("Angio-TC", summary.getTestTypeName());
        verify(accessLogRepository).save(any(ImagingAccessLog.class));
    }

    @Test
    @DisplayName("TC-SRV-01c: Si faltan prescripción o procedimiento el listado sigue siendo válido")
    void getPatientImagingStudies_missingCatalogData_usesFallbacks() {
        Long patientId = 104L;
        LocalDateTime date = LocalDateTime.of(2026, 12, 1, 10, 50);
        Appointment appointment = appointment(5001L, patientId, 1001L, date);
        StudyExecution execution = execution(7001L, 5001L, 1001L, UID, date);

        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(appointmentRepository.findByPatientId(patientId)).thenReturn(List.of(appointment));
        when(studyExecutionRepository.findByAppointmentIdIn(any())).thenReturn(List.of(execution));
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.empty());
        when(pacsClientPort.fetchReportSummary(UID))
                .thenReturn(new ImagingReportSummaryDTO(8001L, "SIGNED", "Resumen", 10));

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(patientId, "dr.lopez");

        assertEquals("Prueba no disponible", studies.get(0).getTestTypeName());
        verifyNoInteractions(procedureRepository);
    }

    @Test
    @DisplayName("TC-SRV-01d: Una ejecución sin cita asociada usa su propia fecha y prescripción")
    void getPatientImagingStudies_executionWithoutAppointment_usesExecutionData() {
        Long patientId = 105L;
        Appointment appointment = appointment(5001L, patientId, 1001L, LocalDateTime.now());
        StudyExecution execution = execution(7001L, 5999L, 1001L, UID, null);

        when(patientRepository.existsById(patientId)).thenReturn(true);
        when(appointmentRepository.findByPatientId(patientId)).thenReturn(List.of(appointment));
        when(studyExecutionRepository.findByAppointmentIdIn(List.of(5001L)))
                .thenReturn(List.of(execution));
        when(prescriptionRepository.findById(1001L)).thenReturn(Optional.of(prescription(3L)));
        when(procedureRepository.findById(3L)).thenReturn(Optional.of(procedure(3L, "Angio-TC")));
        when(pacsClientPort.fetchReportSummary(UID))
                .thenReturn(new ImagingReportSummaryDTO(8001L, "SIGNED", "Resumen", 10));

        List<ImagingStudySummaryDTO> studies = service.getPatientImagingStudies(patientId, "dr.lopez");

        assertEquals(1, studies.size());
        assertNull(studies.get(0).getStudyDate());
        assertEquals("Angio-TC", studies.get(0).getTestTypeName());
    }

    @Test
    @DisplayName("TC-SRV-03: El detalle devuelve metadatos, informe y audita VIEW_DICOM")
    void getDicomStudyDetail_returnsDetailAndAudits() {
        StudyExecution execution = execution(7001L, 5001L, 1001L, UID, LocalDateTime.now());
        Appointment appointment = appointment(5001L, 101L, 1001L, LocalDateTime.now());
        DicomStudyDetailDTO pacsDetail = new DicomStudyDetailDTO(
                UID, null, "CT", 3, List.of("/wado/1", "/wado/2", "/wado/3"),
                "Texto del informe", "dr.martinez", Instant.parse("2026-12-01T14:20:00Z"));

        when(studyExecutionRepository.findByDicomStudyUid(UID)).thenReturn(Optional.of(execution));
        when(appointmentRepository.findById(5001L)).thenReturn(Optional.of(appointment));
        when(pacsClientPort.fetchDicomStudy(UID)).thenReturn(pacsDetail);

        DicomStudyDetailDTO result = service.getDicomStudyDetail(" " + UID + " ", "dr.lopez");

        assertSame(pacsDetail, result);
        assertEquals(UID, result.getStudyUid());
        assertEquals(101L, result.getPatientId());
        ArgumentCaptor<ImagingAccessLog> captor = ArgumentCaptor.forClass(ImagingAccessLog.class);
        verify(accessLogRepository).save(captor.capture());
        assertEquals(101L, captor.getValue().getPatientId());
        assertEquals(UID, captor.getValue().getStudyUid());
        assertEquals(ImagingAccessAction.VIEW_DICOM, captor.getValue().getActionType());
        verify(studyExecutionRepository).findByDicomStudyUid(UID);
    }

    @Test
    @DisplayName("TC-SRV-03b: El detalle normaliza a lista vacía cuando el PACS no devuelve instancias")
    void getDicomStudyDetail_nullInstanceUrls_normalizesToEmptyList() {
        StudyExecution execution = execution(7001L, 5001L, 1001L, UID, LocalDateTime.now());
        Appointment appointment = appointment(5001L, 101L, 1001L, LocalDateTime.now());
        DicomStudyDetailDTO pacsDetail = new DicomStudyDetailDTO(
                UID, null, "CT", 1, null, "Informe", "dr.martinez", Instant.now());

        when(studyExecutionRepository.findByDicomStudyUid(UID)).thenReturn(Optional.of(execution));
        when(appointmentRepository.findById(5001L)).thenReturn(Optional.of(appointment));
        when(pacsClientPort.fetchDicomStudy(UID)).thenReturn(pacsDetail);

        DicomStudyDetailDTO result = service.getDicomStudyDetail(UID, "dr.lopez");

        assertTrue(result.getInstanceUrls().isEmpty());
    }

    @Test
    @DisplayName("TC-SRV-06b: Un estudio inexistente devuelve ResourceNotFoundException (404) sin consultar al PACS")
    void getDicomStudyDetail_unknownStudy_throwsAndDoesNotAudit() {
        when(studyExecutionRepository.findByDicomStudyUid("1.2.404")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getDicomStudyDetail("1.2.404", "dr.lopez"));
        verifyNoInteractions(pacsClientPort);
        verify(accessLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-SRV-07: Un fallo del PACS en el detalle lanza PacsIntegrationException (502) sin auditar")
    void getDicomStudyDetail_pacsFailure_throwsPacsIntegrationException() {
        StudyExecution execution = execution(7001L, 5001L, 1001L, "PACS-FAIL-1", LocalDateTime.now());
        Appointment appointment = appointment(5001L, 101L, 1001L, LocalDateTime.now());

        when(studyExecutionRepository.findByDicomStudyUid("PACS-FAIL-1"))
                .thenReturn(Optional.of(execution));
        when(appointmentRepository.findById(5001L)).thenReturn(Optional.of(appointment));
        when(pacsClientPort.fetchDicomStudy("PACS-FAIL-1"))
                .thenThrow(new PacsIntegrationException("PACS caído"));

        assertThrows(PacsIntegrationException.class,
                () -> service.getDicomStudyDetail("PACS-FAIL-1", "dr.lopez"));
        verify(accessLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-SRV-07c: Una respuesta nula del PACS se traduce en PacsIntegrationException (502)")
    void getDicomStudyDetail_nullPacsResponse_throwsPacsIntegrationException() {
        StudyExecution execution = execution(7001L, 5001L, 1001L, UID, LocalDateTime.now());
        Appointment appointment = appointment(5001L, 101L, 1001L, LocalDateTime.now());

        when(studyExecutionRepository.findByDicomStudyUid(UID)).thenReturn(Optional.of(execution));
        when(appointmentRepository.findById(5001L)).thenReturn(Optional.of(appointment));
        when(pacsClientPort.fetchDicomStudy(UID)).thenReturn(null);

        assertThrows(PacsIntegrationException.class,
                () -> service.getDicomStudyDetail(UID, "dr.lopez"));
        verify(accessLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-SRV-06c: Si falta la cita asociada el detalle devuelve 404 lógico")
    void getDicomStudyDetail_missingAppointment_throwsResourceNotFound() {
        StudyExecution execution = execution(7001L, 5999L, 1001L, UID, LocalDateTime.now());

        when(studyExecutionRepository.findByDicomStudyUid(UID)).thenReturn(Optional.of(execution));
        when(appointmentRepository.findById(5999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getDicomStudyDetail(UID, "dr.lopez"));
        verifyNoInteractions(pacsClientPort);
    }

    @Test
    @DisplayName("TC-SRV-05: studyUid nulo, vacío, en blanco o de 129 caracteres se rechaza (400)")
    void getDicomStudyDetail_invalidStudyUid_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail(null, "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail("", "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail("   ", "dr.lopez"));
        assertThrows(IllegalArgumentException.class,
                () -> service.getDicomStudyDetail("1".repeat(129), "dr.lopez"));

        verify(studyExecutionRepository, never()).findByDicomStudyUid(any());
        verifyNoInteractions(pacsClientPort, accessLogRepository);
    }

    @Test
    @DisplayName("TC-SRV-03c: Los UID de 1 y 128 caracteres son límites válidos y se auditan")
    void getDicomStudyDetail_boundaryStudyUidLengths_areAccepted() {
        for (String uid : List.of("A", "B".repeat(128))) {
            StudyExecution execution = execution(7001L, 5001L, 1001L, uid, LocalDateTime.now());
            Appointment appointment = appointment(5001L, 101L, 1001L, LocalDateTime.now());
            DicomStudyDetailDTO pacsDetail = new DicomStudyDetailDTO(
                    uid, null, "CT", 1, List.of("/wado/1"),
                    "Informe", "dr.martinez", Instant.now());

            when(studyExecutionRepository.findByDicomStudyUid(uid)).thenReturn(Optional.of(execution));
            when(appointmentRepository.findById(5001L)).thenReturn(Optional.of(appointment));
            when(pacsClientPort.fetchDicomStudy(uid)).thenReturn(pacsDetail);

            DicomStudyDetailDTO result = service.getDicomStudyDetail(uid, "dr.lopez");

            assertEquals(uid, result.getStudyUid());
            assertEquals(101L, result.getPatientId());
        }

        verify(accessLogRepository, times(2)).save(any(ImagingAccessLog.class));
    }
}
