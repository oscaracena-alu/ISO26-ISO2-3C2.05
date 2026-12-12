package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.security.AppointmentAuthInterceptor;
import es.uclm.esi.iso2.c5.service.IAppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para la asignación de citas diagnósticas (CU-ADM-04).
 */
@RestController
@RequestMapping("/api/v1/appointments")
@CrossOrigin(origins = "*")
public class AppointmentController {

    private final IAppointmentService appointmentService;

    public AppointmentController(IAppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponseDTO> assignAppointment(
            @Valid @RequestBody AppointmentCreateRequestDTO request,
            @RequestAttribute(AppointmentAuthInterceptor.AUTH_USERNAME_ATTRIBUTE) String staffUsername) {
        AppointmentResponseDTO response = appointmentService.assignAppointment(request, staffUsername);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
