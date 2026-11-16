package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.AssignRoleRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleUpdateRequestDTO;
import es.uclm.esi.iso2.c5.service.IRoleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class RoleController {

    private final IRoleService roleService;

    public RoleController(IRoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RoleResponseDTO>> listRoles(@RequestParam(value = "active", required = false) Boolean active) {
        List<RoleResponseDTO> roles = roleService.getAllRoles(active);
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoleResponseDTO> getRoleById(@PathVariable("id") Long id) {
        RoleResponseDTO role = roleService.getRoleById(id);
        return ResponseEntity.ok(role);
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoleResponseDTO> createRole(@Valid @RequestBody RoleCreateRequestDTO request) {
        RoleResponseDTO created = roleService.createRole(request);
        URI location = URI.create("/api/v1/roles/" + created.getId());
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoleResponseDTO> updateRole(@PathVariable("id") Long id, @Valid @RequestBody RoleUpdateRequestDTO request) {
        RoleResponseDTO updated = roleService.updateRole(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRole(@PathVariable("id") Long id) {
        roleService.deleteRole(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/users/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> assignRoleToUser(@PathVariable("id") Long id, @Valid @RequestBody AssignRoleRequestDTO request) {
        roleService.assignRoleToUser(id, request.getRoleId());
        return ResponseEntity.ok().build();
    }
}
