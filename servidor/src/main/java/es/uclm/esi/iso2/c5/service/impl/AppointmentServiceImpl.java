package es.uclm.esi.iso2.c5.service.impl;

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
import es.uclm.esi.iso2.c5.model.PrescriptionStatus;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.RoomStatus;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.DiagnosticRoomRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.service.IAppointmentService;
import es.uclm.esi.iso2.c5.service.IHisAppointmentPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Implementación del servicio de asignación de citas diagnósticas (CU-ADM-04).
 *
 * <p>La comprobación de solapamientos se ejecuta dentro de una transacción con
 * bloqueo pesimista sobre la sala, de forma que dos peticiones concurrentes para
 * el mismo hueco se serializan y la segunda recibe un conflicto.</p>
 */
@Service
public class AppointmentServiceImpl implements IAppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentServiceImpl.class);

    static final LocalTime OPERATING_START = LocalTime.of(8, 0);
    static final LocalTime OPERATING_END = LocalTime.of(20, 0);
    private static final int MAX_NOTES_LENGTH = 500;
    private static final String AUDIT_EVENT = "APPOINTMENT_ASSIGNED";

    private final AppointmentRepository appointmentRepository;
    private final DiagnosticRoomRepository diagnosticRoomRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ProcedureRepository procedureRepository;
    private final PatientRepository patientRepository;
    private final AuditLogRepository auditLogRepository;
    private final IHisAppointmentPort hisAppointmentPort;

    public AppointmentServiceImpl(AppointmentRepository appointmentRepository,
                                  DiagnosticRoomRepository diagnosticRoomRepository,
                                  PrescriptionRepository prescriptionRepository,
                                  ProcedureRepository procedureRepository,
                                  PatientRepository patientRepository,
                                  AuditLogRepository auditLogRepository,
                                  IHisAppointmentPort hisAppointmentPort) {
        this.appointmentRepository = appointmentRepository;
        this.diagnosticRoomRepository = diagnosticRoomRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.procedureRepository = procedureRepository;
        this.patientRepository = patientRepository;
        this.auditLogRepository = auditLogRepository;
        this.hisAppointmentPort = hisAppointmentPort;
    }

    @Override
    @Transactional
    public AppointmentResponseDTO assignAppointment(AppointmentCreateRequestDTO request, String staffUsername) {
        validateRequest(request);
        validateStaff(staffUsername);

        Prescription prescription = findPendingPrescription(request.getPrescriptionId());
        Patient patient = findActivePatient(prescription.getPatientId());
        Procedure procedure = findActiveProcedure(prescription.getTestTypeId());

        LocalDateTime scheduledStart = request.getScheduledStart();
        LocalDateTime scheduledEnd = scheduledStart.plusMinutes(procedure.getEstimatedDuration());
        validateOperatingHours(scheduledStart, scheduledEnd);

        DiagnosticRoom room = lockActiveRoom(request.getRoomId());
        validateRoomModality(room, procedure);

        long overlapping = appointmentRepository.countOverlapping(
                room.getId(), AppointmentStatus.SCHEDULED, scheduledStart, scheduledEnd);
        if (overlapping > 0) {
            throw new AppointmentOverlapException(
                    "La sala ya tiene otra cita activa que se solapa con el intervalo solicitado");
        }

        Appointment appointment = new Appointment(
                prescription.getId(),
                patient.getId(),
                room.getId(),
                scheduledStart,
                scheduledEnd,
                normalizeOptional(request.getNotes()),
                staffUsername.trim());

        Appointment saved = appointmentRepository.save(appointment);
        prescription.markAsScheduled();
        prescriptionRepository.save(prescription);

        auditLogRepository.save(new AuditLog(
                staffUsername.trim(),
                AUDIT_EVENT,
                true,
                "Cita " + saved.getId() + " asignada a la prescripción " + prescription.getId()
                        + " en la sala " + room.getCode()));

        AppointmentResponseDTO response = AppointmentResponseDTO.from(saved);
        notifyHis(response);
        return response;
    }

    private void validateRequest(AppointmentCreateRequestDTO request) {
        if (request == null) {
            throw new InvalidSearchCriteriaException("La solicitud de cita es obligatoria");
        }
        if (request.getPrescriptionId() == null || request.getPrescriptionId() <= 0) {
            throw new InvalidSearchCriteriaException("El identificador de prescripción debe ser positivo");
        }
        if (request.getRoomId() == null || request.getRoomId() <= 0) {
            throw new InvalidSearchCriteriaException("El identificador de sala debe ser positivo");
        }
        if (request.getScheduledStart() == null) {
            throw new InvalidSearchCriteriaException("La fecha y hora de inicio son obligatorias");
        }
        if (!request.getScheduledStart().isAfter(LocalDateTime.now())) {
            throw new InvalidSearchCriteriaException("La fecha y hora de inicio deben ser futuras");
        }
        if (request.getNotes() != null && request.getNotes().trim().length() > MAX_NOTES_LENGTH) {
            throw new InvalidSearchCriteriaException(
                    "Las notas no pueden superar los " + MAX_NOTES_LENGTH + " caracteres");
        }
    }

    private void validateStaff(String staffUsername) {
        if (staffUsername == null || staffUsername.trim().isEmpty()) {
            throw new UnauthorizedException("No se ha podido identificar al personal de admisión autenticado");
        }
    }

    private Prescription findPendingPrescription(Long prescriptionId) {
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new PrescriptionNotFoundException(
                        "No existe ninguna prescripción con el identificador proporcionado"));
        if (prescription.getStatus() != PrescriptionStatus.PENDING_APPOINTMENT) {
            throw new PrescriptionNotPendingException(
                    "La prescripción no está pendiente de cita (estado actual: " + prescription.getStatus() + ")");
        }
        return prescription;
    }

    private Patient findActivePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ningún paciente asociado a la prescripción"));
        if (!patient.isActive()) {
            throw new ResourceNotFoundException(
                    "El paciente asociado a la prescripción no está activo en el censo");
        }
        return patient;
    }

    private Procedure findActiveProcedure(Long procedureId) {
        Procedure procedure = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ninguna modalidad diagnóstica asociada a la prescripción"));
        if (!procedure.isActive()
                || procedure.getEstimatedDuration() == null
                || procedure.getEstimatedDuration() <= 0) {
            throw new ResourceNotFoundException(
                    "La modalidad diagnóstica no está activa o no tiene una duración estimada válida");
        }
        return procedure;
    }

    private DiagnosticRoom lockActiveRoom(Long roomId) {
        DiagnosticRoom room = diagnosticRoomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new RoomNotFoundException(
                        "No existe ninguna sala con el identificador proporcionado"));
        if (!room.isActive() || room.getStatus() != RoomStatus.ACTIVE) {
            throw new RoomNotFoundException("La sala indicada no está operativa");
        }
        return room;
    }

    private void validateRoomModality(DiagnosticRoom room, Procedure procedure) {
        String roomModality = room.getModality();
        String procedureType = procedure.getType();
        if (roomModality == null || procedureType == null
                || !roomModality.trim().equalsIgnoreCase(procedureType.trim())) {
            throw new RoomNotAvailableException(
                    "La sala indicada no es compatible con la modalidad de la prueba");
        }
    }

    private void validateOperatingHours(LocalDateTime start, LocalDateTime end) {
        DayOfWeek day = start.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            throw new InvalidSearchCriteriaException(
                    "La franja operativa de admisión es de lunes a viernes");
        }
        boolean crossesMidnight = !end.toLocalDate().equals(start.toLocalDate());
        if (crossesMidnight
                || start.toLocalTime().isBefore(OPERATING_START)
                || end.toLocalTime().isAfter(OPERATING_END)) {
            throw new InvalidSearchCriteriaException(
                    "La cita debe quedar dentro de la franja operativa de "
                            + OPERATING_START + " a " + OPERATING_END);
        }
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void notifyHis(AppointmentResponseDTO response) {
        try {
            hisAppointmentPort.notifyAppointmentScheduled(response);
        } catch (RuntimeException ex) {
            log.warn("No se pudo notificar la cita {} al HIS simulado: {}",
                    response.getId(), ex.getMessage());
        }
    }
}
