package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import es.uclm.esi.iso2.c5.service.IPrescriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para la creación de prescripciones diagnósticas (CU-MED-01).
 */
@RestController
@RequestMapping("/api/v1/prescriptions")
@CrossOrigin(origins = "*")
public class PrescriptionController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final IPrescriptionService prescriptionService;
    private final JwtTokenProvider jwtTokenProvider;

    public PrescriptionController(IPrescriptionService prescriptionService,
                                  JwtTokenProvider jwtTokenProvider) {
        this.prescriptionService = prescriptionService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping
    public ResponseEntity<PrescriptionResponseDTO> createPrescription(
            @Valid @RequestBody PrescriptionCreateRequestDTO request,
            @RequestHeader("Authorization") String authorizationHeader) {
        String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
        String doctorUsername = jwtTokenProvider.getUsernameFromToken(token);
        PrescriptionResponseDTO response = prescriptionService.createPrescription(request, doctorUsername);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
