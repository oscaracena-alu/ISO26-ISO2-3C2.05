package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.AuthResponse;
import es.uclm.esi.iso2.c5.dto.LoginRequest;
import es.uclm.esi.iso2.c5.service.AuthServiceContract;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST que expone los endpoints de autenticación y sesión según el contrato de CU-COM-01.
 */
@RestController
@RequestMapping("/api/v1/auth")
@CrossOrigin(origins = "*")
public class AuthRestController {

    private final AuthServiceContract authService;

    public AuthRestController(AuthServiceContract authService) {
        this.authService = authService;
    }

    /**
     * Endpoint para autenticación e inicio de sesión de usuarios.
     *
     * @param request DTO con username y password
     * @return 200 OK con AuthResponse (token JWT, rol y nombre)
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}
