package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import es.uclm.esi.iso2.c5.model.ExecutionStatus;
import es.uclm.esi.iso2.c5.model.StudyExecution;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.StudyExecutionRepository;
import es.uclm.esi.iso2.c5.service.IRisStudyPort;
import es.uclm.esi.iso2.c5.service.IStudyExecutionService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación del servicio de registro de realización técnica de pruebas e incidencias (CU-MED-05).
 */
@Service
public class StudyExecutionServiceImpl implements IStudyExecutionService {

    private static final int MAX_TEXT_LENGTH = 2000;
    private static final int MAX_DICOM_UID_LENGTH = 128;

    private final StudyExecutionRepository studyExecutionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final IRisStudyPort risStudyPort;

    public StudyExecutionServiceImpl(StudyExecutionRepository studyExecutionRepository,
                                     AppointmentRepository appointmentRepository,
                                     PrescriptionRepository prescriptionRepository,
                                     IRisStudyPort risStudyPort) {
        this.studyExecutionRepository = studyExecutionRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.risStudyPort = risStudyPort;
    }

    @Override
    @Transactional
    public StudyExecutionResponseDTO recordExecution(Long appointmentId,
                                                     StudyExecutionRequestDTO request,
                                                     String doctorUsername) {
        validateInputs(appointmentId, request, doctorUsername);

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Cita no encontrada con id: " + appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("La cita no está en estado SCHEDULED");
        }
        if (studyExecutionRepository.existsByAppointmentId(appointmentId)) {
            throw new IllegalStateException("La cita ya tiene una ejecución registrada");
        }

        String trimmedUid = request.getDicomStudyUid().trim();
        if (studyExecutionRepository.existsByDicomStudyUid(trimmedUid)) {
            throw new IllegalStateException("Ya existe un estudio registrado con ese dicomStudyUid");
        }

        boolean hasIncidents = Boolean.TRUE.equals(request.getHasIncidents());
        ExecutionStatus status = hasIncidents ? ExecutionStatus.COMPLETED_WITH_INCIDENTS : ExecutionStatus.COMPLETED;
        String incidentDescription = normalizeOptionalText(request.getIncidentDescription());
        String technicalNotes = normalizeOptionalText(request.getTechnicalNotes());

        StudyExecution execution = new StudyExecution(
                appointment.getId(),
                appointment.getPrescriptionId(),
                trimmedUid,
                status,
                hasIncidents,
                incidentDescription,
                technicalNotes,
                request.getExecutedAt(),
                doctorUsername.trim());

        StudyExecution saved = studyExecutionRepository.save(execution);

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentRepository.save(appointment);

        if (appointment.getPrescriptionId() != null) {
            prescriptionRepository.findById(appointment.getPrescriptionId()).ifPresent(prescription -> {
                prescription.markAsCompleted();
                prescriptionRepository.save(prescription);
            });
        }

        StudyExecutionResponseDTO response = toResponseDTO(saved);
        risStudyPort.registerStudyExecution(response);
        return response;
    }

    private void validateInputs(Long appointmentId, StudyExecutionRequestDTO request, String doctorUsername) {
        if (appointmentId == null || appointmentId <= 0) {
            throw new IllegalArgumentException("El identificador de cita debe ser un entero positivo");
        }
        if (request == null) {
            throw new IllegalArgumentException("Los datos de ejecución son obligatorios");
        }
        if (doctorUsername == null || doctorUsername.trim().isEmpty()) {
            throw new IllegalArgumentException("El usuario facultativo es obligatorio");
        }
        if (request.getExecutedAt() == null) {
            throw new IllegalArgumentException("La fecha y hora de ejecución es obligatoria");
        }
        if (request.getHasIncidents() == null) {
            throw new IllegalArgumentException("Debe indicar si se produjeron incidencias");
        }

        String uid = request.getDicomStudyUid();
        if (uid == null || uid.trim().isEmpty()) {
            throw new IllegalArgumentException("El identificador DICOM del estudio es obligatorio");
        }
        if (uid.trim().length() > MAX_DICOM_UID_LENGTH) {
            throw new IllegalArgumentException("El identificador DICOM no puede superar los 128 caracteres");
        }

        if (request.getTechnicalNotes() != null && request.getTechnicalNotes().length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Las notas técnicas no pueden superar los 2000 caracteres");
        }

        if (Boolean.TRUE.equals(request.getHasIncidents())) {
            String description = request.getIncidentDescription();
            if (description == null || description.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "La descripción de la incidencia es obligatoria cuando hasIncidents es true");
            }
            if (description.length() > MAX_TEXT_LENGTH) {
                throw new IllegalArgumentException(
                        "La descripción de la incidencia no puede superar los 2000 caracteres");
            }
        } else if (request.getIncidentDescription() != null
                && request.getIncidentDescription().length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException(
                    "La descripción de la incidencia no puede superar los 2000 caracteres");
        }
    }

    private String normalizeOptionalText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }

    private StudyExecutionResponseDTO toResponseDTO(StudyExecution saved) {
        return new StudyExecutionResponseDTO(
                saved.getId(),
                saved.getAppointmentId(),
                saved.getPrescriptionId(),
                saved.getDicomStudyUid(),
                saved.getStatus(),
                saved.isHasIncidents(),
                saved.getIncidentDescription(),
                saved.getTechnicalNotes(),
                saved.getExecutedAt(),
                saved.getRecordedBy());
    }
}
