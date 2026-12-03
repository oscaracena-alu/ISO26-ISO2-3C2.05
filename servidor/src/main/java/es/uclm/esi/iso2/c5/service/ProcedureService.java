package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.ProcedureRequest;
import es.uclm.esi.iso2.c5.dto.ProcedureResponse;
import es.uclm.esi.iso2.c5.exception.DuplicateProcedureException;
import es.uclm.esi.iso2.c5.exception.ProcedureNotFoundException;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProcedureService implements IProcedureService {

    /**
     * Usuario que se anota en la auditoría mientras el servidor no propaga la
     * identidad del JWT al contexto de seguridad. Parche provisional: se
     * sustituirá por el usuario real cuando se implante la autenticación
     * stateless en el servidor (D-020).
     */
    private static final String SYSTEM_USERNAME = "sistema";

    private final ProcedureRepository procedureRepository;
    private final AuditLogRepository auditLogRepository;

    public ProcedureService(
            ProcedureRepository procedureRepository,
            AuditLogRepository auditLogRepository) {
        this.procedureRepository = procedureRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional
    public ProcedureResponse createProcedure(ProcedureRequest request) {

        String name = request.getName().trim();
        String type = request.getType().trim();

        if (procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(name, type)) {
            throw new DuplicateProcedureException(
                    "A procedure with that name and type already exists.");
        }

        Procedure procedure = new Procedure(
                name,
                type,
                request.getEstimatedDuration(),
                request.getPriorPreparation(),
                request.isRequiresContrast(),
                request.isRequiresConsent()
        );

        procedure.setActive(request.isActive());

        Procedure savedProcedure = procedureRepository.save(procedure);

        auditLogRepository.save(new AuditLog(
                getCurrentUsername(),
                "PROCEDURE_CREATED",
                true,
                "Created procedure: " + savedProcedure.getName()
                        + " (Type: " + savedProcedure.getType() + ")"
        ));

        return convertToResponse(savedProcedure);
    }

    @Override
    @Transactional
    public void deleteProcedure(Long id) {

        Procedure procedure = findProcedure(id);
        String procedureName = procedure.getName();
        String procedureType = procedure.getType();

        procedureRepository.delete(procedure);

        auditLogRepository.save(new AuditLog(
                getCurrentUsername(),
                "PROCEDURE_DELETED",
                true,
                "Deleted procedure: " + procedureName
                        + " (Type: " + procedureType + ")"
        ));
    }

    @Override
    @Transactional
    public ProcedureResponse updateProcedure(Long id, ProcedureRequest request) {

        Procedure existing = findProcedure(id);
        String name = request.getName().trim();
        String type = request.getType().trim();

        if (procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
                name, type, id)) {
            throw new DuplicateProcedureException(
                    "Another procedure with that name and type already exists.");
        }

        existing.setName(name);
        existing.setType(type);
        existing.setEstimatedDuration(request.getEstimatedDuration());
        existing.setPriorPreparation(request.getPriorPreparation());
        existing.setRequiresContrast(request.isRequiresContrast());
        existing.setRequiresConsent(request.isRequiresConsent());
        existing.setActive(request.isActive());

        Procedure updatedProcedure = procedureRepository.save(existing);

        auditLogRepository.save(new AuditLog(
                getCurrentUsername(),
                "PROCEDURE_UPDATED",
                true,
                "Updated procedure: " + updatedProcedure.getName()
                        + " (Type: " + updatedProcedure.getType() + ")"
        ));

        return convertToResponse(updatedProcedure);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureResponse> getAllProcedures() {
        return procedureRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureResponse> getProceduresByStatus(boolean active) {
        return procedureRepository.findByActive(active)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedureResponse> searchProceduresByName(String name) {
        return procedureRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProcedureResponse getProcedureById(Long id) {
        return convertToResponse(findProcedure(id));
    }

    private String getCurrentUsername() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            // TODO(D-020): extraer el usuario del JWT cuando el servidor aplique
            // la autenticación stateless; hasta entonces no se puede auditar al
            // usuario real y se registra el actor de sistema.
            return SYSTEM_USERNAME;
        }

        return authentication.getName();
    }

    private Procedure findProcedure(Long id) {
        Procedure procedure = procedureRepository.findProcedureById(id);

        if (procedure == null) {
            throw new ProcedureNotFoundException(
                    "No procedure found with ID: " + id);
        }

        return procedure;
    }

    private ProcedureResponse convertToResponse(Procedure procedure) {
        return new ProcedureResponse(
                procedure.getId(),
                procedure.getName(),
                procedure.getType(),
                procedure.getEstimatedDuration(),
                procedure.getPriorPreparation(),
                procedure.isRequiresContrast(),
                procedure.isRequiresConsent(),
                procedure.isActive()
        );
    }
}

