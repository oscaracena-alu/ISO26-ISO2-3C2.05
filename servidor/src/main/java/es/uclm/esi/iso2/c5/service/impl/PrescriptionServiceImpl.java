package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.service.IHceIntegrationPort;
import es.uclm.esi.iso2.c5.service.IPrescriptionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación del servicio de prescripciones diagnósticas (CU-MED-01).
 */
@Service
public class PrescriptionServiceImpl implements IPrescriptionService {

    private static final int MIN_TEXT_LENGTH = 10;
    private static final int MAX_TEXT_LENGTH = 2000;
    private static final int MAX_OBSERVATIONS_LENGTH = 1000;
    private static final String DOCTOR_ROLE = "DOCTOR";

    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final ProcedureRepository procedureRepository;
    private final IHceIntegrationPort hceIntegrationPort;

    public PrescriptionServiceImpl(PrescriptionRepository prescriptionRepository,
                                   PatientRepository patientRepository,
                                   UserRepository userRepository,
                                   ProcedureRepository procedureRepository,
                                   IHceIntegrationPort hceIntegrationPort) {
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.procedureRepository = procedureRepository;
        this.hceIntegrationPort = hceIntegrationPort;
    }

    @Override
    @Transactional
    public PrescriptionResponseDTO createPrescription(PrescriptionCreateRequestDTO request, String doctorUsername) {
        validateRequest(request);
        Patient patient = validatePatient(request.getPatientId());
        User doctor = validateDoctor(doctorUsername);
        Procedure procedure = validateProcedure(request.getTestTypeId());

        String clinicalData = request.getClinicalData().trim();
        String medicalJustification = request.getMedicalJustification().trim();
        String observations = normalizeOptional(request.getObservations());

        Prescription prescription = new Prescription(
                patient.getId(),
                doctor.getId(),
                procedure.getId(),
                request.getPriority(),
                clinicalData,
                medicalJustification,
                observations);

        Prescription saved = prescriptionRepository.save(prescription);
        PrescriptionResponseDTO response = PrescriptionResponseDTO.from(saved);
        hceIntegrationPort.notifyPrescriptionCreated(response);
        return response;
    }

    private void validateRequest(PrescriptionCreateRequestDTO request) {
        if (request == null) {
            throw new InvalidSearchCriteriaException("La solicitud de prescripción es obligatoria");
        }
        if (request.getPatientId() == null || request.getPatientId() <= 0) {
            throw new InvalidSearchCriteriaException("El identificador de paciente debe ser positivo");
        }
        if (request.getTestTypeId() == null || request.getTestTypeId() <= 0) {
            throw new InvalidSearchCriteriaException("El identificador de tipo de prueba debe ser positivo");
        }
        if (request.getPriority() == null) {
            throw new InvalidSearchCriteriaException("La prioridad es obligatoria");
        }
        validateRequiredText(request.getClinicalData(), "Los datos clínicos", MAX_TEXT_LENGTH);
        validateRequiredText(request.getMedicalJustification(), "La justificación médica", MAX_TEXT_LENGTH);
        validateOptionalText(request.getObservations(), "Las observaciones", MAX_OBSERVATIONS_LENGTH);
    }

    private void validateRequiredText(String value, String fieldLabel, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidSearchCriteriaException(fieldLabel + " son obligatorios");
        }
        String trimmed = value.trim();
        if (trimmed.length() < MIN_TEXT_LENGTH || trimmed.length() > maxLength) {
            throw new InvalidSearchCriteriaException(
                    fieldLabel + " deben tener entre " + MIN_TEXT_LENGTH + " y " + maxLength + " caracteres");
        }
    }

    private void validateOptionalText(String value, String fieldLabel, int maxLength) {
        if (value != null && value.trim().length() > maxLength) {
            throw new InvalidSearchCriteriaException(
                    fieldLabel + " no pueden superar los " + maxLength + " caracteres");
        }
    }

    private Patient validatePatient(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ningún paciente con el identificador proporcionado"));
        if (!patient.isActive()) {
            throw new ResourceNotFoundException(
                    "El paciente indicado no está activo en el censo");
        }
        return patient;
    }

    private User validateDoctor(String doctorUsername) {
        if (doctorUsername == null || doctorUsername.trim().isEmpty()) {
            throw new ResourceNotFoundException("No se ha podido identificar al facultativo autenticado");
        }
        User doctor = userRepository.findByUsername(doctorUsername.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el facultativo autenticado en el sistema"));
        if (!DOCTOR_ROLE.equalsIgnoreCase(doctor.getRole())) {
            throw new ResourceNotFoundException("El usuario autenticado no es un facultativo válido");
        }
        return doctor;
    }

    private Procedure validateProcedure(Long testTypeId) {
        Procedure procedure = procedureRepository.findById(testTypeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ninguna modalidad diagnóstica con el identificador proporcionado"));
        if (!procedure.isActive()) {
            throw new ResourceNotFoundException(
                    "La modalidad diagnóstica indicada no está activa en el catálogo");
        }
        return procedure;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
