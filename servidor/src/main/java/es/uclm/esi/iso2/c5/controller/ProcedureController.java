
package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.ProcedureRequest;
import es.uclm.esi.iso2.c5.dto.ProcedureResponse;
import es.uclm.esi.iso2.c5.service.IProcedureService;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller that exposes endpoints for managing the diagnostic procedure catalog.
 * Access is restricted to users with the ADMIN role.
 *
 * POST   /api/v1/procedures
 * GET    /api/v1/procedures
 * GET    /api/v1/procedures/{id}
 * PUT    /api/v1/procedures/{id}
 * DELETE /api/v1/procedures/{id}
 * GET    /api/v1/procedures/status/{active}
 * GET    /api/v1/procedures/search?name={name}
 */
@RestController
@RequestMapping("/api/v1/procedures")
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN')")
public class ProcedureController {

    private final IProcedureService procedureService;

    public ProcedureController(IProcedureService procedureService) {
        this.procedureService = procedureService;
    }

    @PostMapping
    public ResponseEntity<ProcedureResponse> createProcedure(
            @Valid @RequestBody ProcedureRequest request) {

        ProcedureResponse response = procedureService.createProcedure(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ProcedureResponse>> getAllProcedures() {
        List<ProcedureResponse> response = procedureService.getAllProcedures();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProcedureResponse> getProcedureById(
            @PathVariable("id") Long id) {

        ProcedureResponse response = procedureService.getProcedureById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProcedureResponse> updateProcedure(
            @PathVariable("id") Long id,
            @Valid @RequestBody ProcedureRequest request) {

        ProcedureResponse response = procedureService.updateProcedure(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProcedure(
            @PathVariable("id") Long id) {

        procedureService.deleteProcedure(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/status/{active}")
    public ResponseEntity<List<ProcedureResponse>> getProceduresByStatus(
            @PathVariable("active") boolean active) {

        List<ProcedureResponse> response =
                procedureService.getProceduresByStatus(active);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProcedureResponse>> searchProceduresByName(
            @RequestParam("name") String name) {

        List<ProcedureResponse> response =
                procedureService.searchProceduresByName(name);

        return ResponseEntity.ok(response);
    }
}
