package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
import es.uclm.esi.iso2.c5.service.IRoleService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/permissions")
public class PermissionController {

    private final IRoleService roleService;

    public PermissionController(IRoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PermissionResponseDTO>> listPermissions() {
        List<PermissionResponseDTO> permissions = roleService.getAllPermissions();
        return ResponseEntity.ok(permissions);
    }
}
