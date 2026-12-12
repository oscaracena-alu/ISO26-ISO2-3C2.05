package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.dto.ImagingReportSummaryDTO;
import es.uclm.esi.iso2.c5.dto.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.exception.PacsIntegrationException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.ImagingAccessAction;
import es.uclm.esi.iso2.c5.model.ImagingAccessLog;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.ImagingAccessLogRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.service.IImagingStudyService;
import es.uclm.esi.iso2.c5.service.IPacsClientPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implementación del servicio de consulta de informes e imágenes DICOM (CU-MED-07).
 *
 * <p>Los estudios provienen de {@link StudyExecution} (CU-MED-05) y se enriquecen con la
 * cita, la prescripción y el procedimiento. El informe y las referencias WADO se obtienen
 * del puerto {@link IPacsClientPort}. Cada consulta autorizada deja un registro inmutable
 * en {@code imaging_access_logs} ({@code RNF-06}).</p>
 */
@Service
public class ImagingStudyServiceImpl implements IImagingStudyService {

    public static final String REPORT_STATUS_UNAVAILABLE = "UNAVAILABLE";

    private static final int MAX_STUDY_UID_LENGTH = 128;

    private static final Logger log = LoggerFactory.getLogger(ImagingStudyServiceImpl.class);

    private final StudyExecutionRepository studyExecutionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ProcedureRepository procedureRepository;
    private final PatientRepository patientRepository;
    private final ImagingAccessLogRepository accessLogRepository;
    private final IPacsClientPort pacsClientPort;

    public ImagingStudyServiceImpl(StudyExecutionRepository studyExecutionRepository,
                                   AppointmentRepository appointmentRepository,
                                   PrescriptionRepository prescriptionRepository,
                                   ProcedureRepository procedureRepository,
                                   PatientRepository patientRepository,
                                   ImagingAccessLogRepository accessLogRepository,
                                   IPacsClientPort pacsClientPort) {
        this.studyExecutionRepository = studyExecutionRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.procedureRepository = procedureRepository;
        this.patientRepository = patientRepository;
        this.accessLogRepository = accessLogRepository;
        this.pacsClientPort = pacsClientPort;
    }

    @Override
    @Transactional
    public List<ImagingStudySummaryDTO> getPatientImagingStudies(Long patientId, String doctorUsername) {
        validatePatientId(patientId);
        String username = validateDoctorUsername(doctorUsername);

        if (!patientRepository.existsById(patientId)) {
            throw new PatientNotFoundException("Paciente no encontrado con id: " + patientId);
        }

        List<Appointment> appointments = appointmentRepository.findByPatientId(patientId);
        List<StudyExecution> executions = loadExecutions(appointments);
        executions.sort(Comparator.comparing(
                StudyExecution::getExecutedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));

        Map<Long, Appointment> appointmentsById = appointments.stream()
                .collect(Collectors.toMap(Appointment::getId, Function.identity()));

        List<ImagingStudySummaryDTO> studies = new ArrayList<>(executions.size());
        for (StudyExecution execution : executions) {
            studies.add(buildSummary(execution, appointmentsById.get(execution.getAppointmentId())));
        }

        accessLogRepository.save(new ImagingAccessLog(
                patientId,
                null,
                username,
                ImagingAccessAction.LIST_STUDIES));

        log.info("El facultativo {} consultó {} estudios del paciente {}",
                username, studies.size(), patientId);
        return studies;
    }

    @Override
    @Transactional
    public DicomStudyDetailDTO getDicomStudyDetail(String studyUid, String doctorUsername) {
        String uid = validateStudyUid(studyUid);
        String username = validateDoctorUsername(doctorUsername);

        StudyExecution execution = studyExecutionRepository.findByDicomStudyUid(uid)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Estudio no encontrado con uid: " + uid));

        Appointment appointment = appointmentRepository.findById(execution.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cita asociada no encontrada para el estudio: " + uid));

        DicomStudyDetailDTO detail = pacsClientPort.fetchDicomStudy(uid);
        if (detail == null) {
            throw new PacsIntegrationException(
                    "El PACS devolvió una respuesta vacía para el estudio " + uid);
        }
        detail.setStudyUid(uid);
        detail.setPatientId(appointment.getPatientId());
        if (detail.getInstanceUrls() == null) {
            detail.setInstanceUrls(List.of());
        }

        accessLogRepository.save(new ImagingAccessLog(
                appointment.getPatientId(),
                uid,
                username,
                ImagingAccessAction.VIEW_DICOM));

        log.info("El facultativo {} visualizó el estudio {} del paciente {}",
                username, uid, appointment.getPatientId());
        return detail;
    }

    private List<StudyExecution> loadExecutions(List<Appointment> appointments) {
        List<Long> appointmentIds = appointments.stream()
                .map(Appointment::getId)
                .toList();
        if (appointmentIds.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(studyExecutionRepository.findByAppointmentIdIn(appointmentIds));
    }

    private ImagingStudySummaryDTO buildSummary(StudyExecution execution, Appointment appointment) {
        Long prescriptionId = resolvePrescriptionId(execution, appointment);
        Prescription prescription = prescriptionId == null
                ? null
                : prescriptionRepository.findById(prescriptionId).orElse(null);
        Procedure procedure = prescription == null || prescription.getTestTypeId() == null
                ? null
                : procedureRepository.findById(prescription.getTestTypeId()).orElse(null);

        ImagingReportSummaryDTO report;
        try {
            report = pacsClientPort.fetchReportSummary(execution.getDicomStudyUid());
        } catch (PacsIntegrationException ex) {
            log.warn("PACS no disponible al listar el estudio {}: {}",
                    execution.getDicomStudyUid(), ex.getMessage());
            report = null;
        }

        String reportStatus = report == null || report.getReportStatus() == null
                ? REPORT_STATUS_UNAVAILABLE
                : report.getReportStatus();
        Long reportId = report == null ? null : report.getReportId();
        String reportSummary = report == null ? null : report.getReportSummary();
        int dicomImageCount = report == null ? 0 : report.getDicomImageCount();

        String testTypeName = procedure == null ? "Prueba no disponible" : procedure.getName();
        var studyDate = execution.getExecutedAt() != null
                ? execution.getExecutedAt()
                : appointment == null ? null : appointment.getScheduledStart();

        return new ImagingStudySummaryDTO(
                execution.getDicomStudyUid(),
                execution.getAppointmentId(),
                prescriptionId,
                testTypeName,
                studyDate,
                reportId,
                reportStatus,
                reportSummary,
                dicomImageCount);
    }

    private Long resolvePrescriptionId(StudyExecution execution, Appointment appointment) {
        if (execution.getPrescriptionId() != null) {
            return execution.getPrescriptionId();
        }
        return appointment == null ? null : appointment.getPrescriptionId();
    }

    private void validatePatientId(Long patientId) {
        if (patientId == null || patientId <= 0) {
            throw new IllegalArgumentException("El identificador de paciente debe ser un entero positivo");
        }
    }

    private String validateStudyUid(String studyUid) {
        if (studyUid == null || studyUid.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador del estudio es obligatorio");
        }
        String uid = studyUid.trim();
        if (uid.length() > MAX_STUDY_UID_LENGTH) {
            throw new IllegalArgumentException("El identificador del estudio no puede superar los 128 caracteres");
        }
        return uid;
    }

    private String validateDoctorUsername(String doctorUsername) {
        if (doctorUsername == null || doctorUsername.trim().isEmpty()) {
            throw new IllegalArgumentException("El usuario facultativo es obligatorio");
        }
        return doctorUsername.trim();
    }
}
