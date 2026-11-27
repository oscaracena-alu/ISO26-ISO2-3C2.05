
package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.ProcedureRequest;
import es.uclm.esi.iso2.c5.dto.ProcedureResponse;
import es.uclm.esi.iso2.c5.exception.DuplicateProcedureException;
import es.uclm.esi.iso2.c5.exception.ProcedureNotFoundException;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcedureServiceTest {

    @Mock
    private ProcedureRepository procedureRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private ProcedureService procedureService;

    private Procedure procedure;
    private ProcedureRequest request;

    @BeforeEach
    void setUp() {
        procedure = new Procedure(
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false
        );
        procedure.setId(1L);

        request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false,
                true
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "test.admin",
                        "password",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
    }

    // CREATE

    @Test
    @DisplayName("Should create a procedure successfully")
    void testCreateProcedure() {
        authenticateUser();

        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(
                "Tórax", "Radiografía convencional"
        )).thenReturn(false);

        when(procedureRepository.save(any(Procedure.class))).thenAnswer(invocation -> {
            Procedure saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ProcedureResponse response = procedureService.createProcedure(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Tórax", response.getName());
        assertEquals("Radiografía convencional", response.getType());
        assertEquals(15, response.getEstimatedDuration());
        assertTrue(response.isActive());

        verify(procedureRepository).save(any(Procedure.class));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should audit with the system user when there is no authentication")
    void testCreateProcedureWithoutAuthenticationUsesSystemUser() {
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(
                "Tórax", "Radiografía convencional"
        )).thenReturn(false);

        when(procedureRepository.save(any(Procedure.class))).thenAnswer(invocation -> {
            Procedure saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        procedureService.createProcedure(request);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertEquals("sistema", captor.getValue().getUsername());
    }

    @Test
    @DisplayName("Should not create a duplicate procedure")
    void testCreateDuplicateProcedure() {
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(
                "Tórax", "Radiografía convencional"
        )).thenReturn(true);

        assertThrows(
                DuplicateProcedureException.class,
                () -> procedureService.createProcedure(request)
        );

        verify(procedureRepository, never()).save(any(Procedure.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // UPDATE

    @Test
    @DisplayName("Should update a procedure successfully")
    void testUpdateProcedure() {
        authenticateUser();

        when(procedureRepository.findProcedureById(1L)).thenReturn(procedure);
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
                "Tórax", "Radiografía convencional", 1L
        )).thenReturn(false);
        when(procedureRepository.save(any(Procedure.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProcedureResponse response = procedureService.updateProcedure(1L, request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Tórax", response.getName());
        assertEquals("Radiografía convencional", response.getType());

        verify(procedureRepository).save(procedure);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should not update a procedure that does not exist")
    void testUpdateProcedureNotFound() {
        when(procedureRepository.findProcedureById(99L)).thenReturn(null);

        assertThrows(
                ProcedureNotFoundException.class,
                () -> procedureService.updateProcedure(99L, request)
        );

        verify(procedureRepository, never()).save(any(Procedure.class));
    }

    @Test
    @DisplayName("Should not update a procedure with a duplicate name and type")
    void testUpdateDuplicateProcedure() {
        when(procedureRepository.findProcedureById(1L)).thenReturn(procedure);
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
                "Tórax", "Radiografía convencional", 1L
        )).thenReturn(true);

        assertThrows(
                DuplicateProcedureException.class,
                () -> procedureService.updateProcedure(1L, request)
        );

        verify(procedureRepository, never()).save(any(Procedure.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // DELETE

    @Test
    @DisplayName("Should delete a procedure successfully")
    void testDeleteProcedure() {
        authenticateUser();

        when(procedureRepository.findProcedureById(1L)).thenReturn(procedure);

        procedureService.deleteProcedure(1L);

        verify(procedureRepository).delete(procedure);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should not delete a procedure that does not exist")
    void testDeleteProcedureNotFound() {
        when(procedureRepository.findProcedureById(99L)).thenReturn(null);

        assertThrows(
                ProcedureNotFoundException.class,
                () -> procedureService.deleteProcedure(99L)
        );

        verify(procedureRepository, never()).delete(any(Procedure.class));
        verify(auditLogRepository, never()).save(any(AuditLog.class));
    }

    // READ

    @Test
    @DisplayName("Should return all procedures")
    void testGetAllProcedures() {
        when(procedureRepository.findAll()).thenReturn(List.of(procedure));

        List<ProcedureResponse> responses = procedureService.getAllProcedures();

        assertEquals(1, responses.size());
        assertEquals("Tórax", responses.get(0).getName());
        assertEquals("Radiografía convencional", responses.get(0).getType());
    }

    @Test
    @DisplayName("Should return procedures by active status")
    void testGetProceduresByStatus() {
        when(procedureRepository.findByActive(true)).thenReturn(List.of(procedure));

        List<ProcedureResponse> responses = procedureService.getProceduresByStatus(true);

        assertEquals(1, responses.size());
        assertTrue(responses.get(0).isActive());

        verify(procedureRepository).findByActive(true);
    }

    @Test
    @DisplayName("Should search procedures by name")
    void testSearchProceduresByName() {
        when(procedureRepository.findByNameContainingIgnoreCase("Tó"))
                .thenReturn(List.of(procedure));

        List<ProcedureResponse> responses =
                procedureService.searchProceduresByName("Tó");

        assertEquals(1, responses.size());
        assertEquals("Tórax", responses.get(0).getName());

        verify(procedureRepository).findByNameContainingIgnoreCase("Tó");
    }

    @Test
    @DisplayName("Should return a procedure by ID")
    void testGetProcedureById() {
        when(procedureRepository.findProcedureById(1L)).thenReturn(procedure);

        ProcedureResponse response = procedureService.getProcedureById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Tórax", response.getName());
    }

    @Test
    @DisplayName("Should throw an exception when the procedure ID does not exist")
    void testGetProcedureByIdNotFound() {
        when(procedureRepository.findProcedureById(99L)).thenReturn(null);

        assertThrows(ProcedureNotFoundException.class,() -> procedureService.getProcedureById(99L));
    }
}
