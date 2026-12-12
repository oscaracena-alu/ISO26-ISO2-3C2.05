package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.dto.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.security.StudyExecutionAuthInterceptor;
import es.uclm.esi.iso2.c5.service.IStudyExecutionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para registrar la realización técnica de pruebas diagnósticas e incidencias (CU-MED-05).
 */
@RestController
@RequestMapping("/api/v1/appointments")
@CrossOrigin(origins = "*")
public class StudyExecutionController {

    private final IStudyExecutionService studyExecutionService;

    public StudyExecutionController(IStudyExecutionService studyExecutionService) {
        this.studyExecutionService = studyExecutionService;
    }

    @PostMapping("/{appointmentId}/execution")
    public ResponseEntity<StudyExecutionResponseDTO> recordExecution(
            @PathVariable("appointmentId") Long appointmentId,
            @Valid @RequestBody StudyExecutionRequestDTO request,
            @RequestAttribute(StudyExecutionAuthInterceptor.AUTH_USERNAME_ATTRIBUTE) String doctorUsername) {
        StudyExecutionResponseDTO response = studyExecutionService.recordExecution(
                appointmentId, request, doctorUsername);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
