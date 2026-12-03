package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.dto.PatientDetailResponseDTO;
import es.uclm.esi.iso2.c5.dto.PatientSummaryResponseDTO;
import es.uclm.esi.iso2.c5.exception.InvalidSearchCriteriaException;
import es.uclm.esi.iso2.c5.exception.PatientNotFoundException;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.service.IHisAdapter;
import es.uclm.esi.iso2.c5.service.IPatientSearchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Implementación del servicio de búsqueda multicriterio y consulta de pacientes (CU-ADM-10).
 */
@Service
public class PatientSearchServiceImpl implements IPatientSearchService {

    private static final String DNI_LETTERS = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final Pattern DNI_PATTERN = Pattern.compile("^\\d{8}[A-Z]$");
    private static final Pattern SIP_PATTERN = Pattern.compile("^\\d{6,15}$");
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_AGE_YEARS = 125;

    private final PatientRepository patientRepository;
    private final AuditLogRepository auditLogRepository;
    private final IHisAdapter hisAdapter;

    public PatientSearchServiceImpl(
            PatientRepository patientRepository,
            AuditLogRepository auditLogRepository,
            IHisAdapter hisAdapter) {
        this.patientRepository = patientRepository;
        this.auditLogRepository = auditLogRepository;
        this.hisAdapter = hisAdapter;
    }

    @Override
    @Transactional
    public List<PatientSummaryResponseDTO> searchPatients(
            String dni, String sip, String name, LocalDate birthDate, Boolean active) {

        String cleanDni = normalizeOptional(dni);
        if (cleanDni != null) {
            cleanDni = cleanDni.toUpperCase(Locale.ROOT);
        }
        String cleanSip = normalizeOptional(sip);
        String cleanName = normalizeOptional(name);

        validateSearchCriteria(cleanDni, cleanSip, cleanName, birthDate);

        String escapedName = cleanName != null ? escapeSqlWildcards(cleanName) : null;
        hisAdapter.queryCensus(cleanDni, cleanSip, cleanName);

        List<PatientSummaryResponseDTO> results = patientRepository
                .findByCriteria(cleanDni, cleanSip, escapedName, birthDate, active)
                .stream()
                .map(PatientSummaryResponseDTO::new)
                .toList();

        auditLogRepository.save(new AuditLog(
                "SYSTEM",
                "PATIENT_SEARCH",
                true,
                "Búsqueda de pacientes ejecutada. Resultados: " + results.size()));

        return results;
    }

    @Override
    @Transactional
    public PatientDetailResponseDTO getPatientById(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidSearchCriteriaException("El identificador de paciente debe ser un entero positivo");
        }
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException(
                        "No existe ningún paciente registrado con el identificador proporcionado"));
        recordDetailAudit("ID=" + id);
        return new PatientDetailResponseDTO(patient);
    }

    @Override
    @Transactional
    public PatientDetailResponseDTO getPatientByDni(String dni) {
        String cleanDni = normalizeOptional(dni);
        if (cleanDni == null) {
            throw new InvalidSearchCriteriaException("El DNI no puede estar vacío");
        }
        cleanDni = cleanDni.toUpperCase(Locale.ROOT);
        validateDni(cleanDni);

        Patient patient = patientRepository.findByDni(cleanDni)
                .orElseThrow(() -> new PatientNotFoundException(
                        "No se encontró ningún paciente con el DNI indicado"));
        recordDetailAudit("DNI=" + cleanDni);
        return new PatientDetailResponseDTO(patient);
    }

    @Override
    @Transactional
    public PatientDetailResponseDTO getPatientBySip(String sip) {
        String cleanSip = normalizeOptional(sip);
        if (cleanSip == null) {
            throw new InvalidSearchCriteriaException("El código SIP no puede estar vacío");
        }
        validateSip(cleanSip);

        Patient patient = patientRepository.findBySip(cleanSip)
                .orElseThrow(() -> new PatientNotFoundException(
                        "No se encontró ningún paciente con el código SIP indicado"));
        recordDetailAudit("SIP=" + cleanSip);
        return new PatientDetailResponseDTO(patient);
    }

    private void recordDetailAudit(String reference) {
        auditLogRepository.save(new AuditLog(
                "SYSTEM",
                "PATIENT_DETAIL_VIEW",
                true,
                "Consulta de ficha de paciente (" + reference + ")"));
    }

    private void validateSearchCriteria(String dni, String sip, String name, LocalDate birthDate) {
        if (dni != null) {
            validateDni(dni);
        }
        if (sip != null) {
            validateSip(sip);
        }
        if (name != null && name.length() > MAX_NAME_LENGTH) {
            throw new InvalidSearchCriteriaException(
                    "El parámetro name no puede superar los " + MAX_NAME_LENGTH + " caracteres");
        }
        if (birthDate != null) {
            LocalDate today = LocalDate.now();
            if (birthDate.isAfter(today)) {
                throw new InvalidSearchCriteriaException("La fecha de nacimiento no puede ser futura");
            }
            if (birthDate.isBefore(today.minusYears(MAX_AGE_YEARS))) {
                throw new InvalidSearchCriteriaException(
                        "La fecha de nacimiento excede el límite histórico permitido");
            }
        }
    }

    private void validateDni(String dni) {
        if (!DNI_PATTERN.matcher(dni).matches()) {
            throw new InvalidSearchCriteriaException("Formato de DNI inválido (se esperan 8 dígitos y 1 letra)");
        }
        int number = Integer.parseInt(dni.substring(0, 8));
        char expectedLetter = DNI_LETTERS.charAt(number % 23);
        if (dni.charAt(8) != expectedLetter) {
            throw new InvalidSearchCriteriaException("La letra de control del DNI no es válida");
        }
    }

    private void validateSip(String sip) {
        if (!SIP_PATTERN.matcher(sip).matches()) {
            throw new InvalidSearchCriteriaException("Formato de código SIP inválido (6 a 15 dígitos numéricos)");
        }
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String escapeSqlWildcards(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
