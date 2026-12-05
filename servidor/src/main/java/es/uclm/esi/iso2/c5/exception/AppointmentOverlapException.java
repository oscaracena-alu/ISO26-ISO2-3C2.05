package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando la sala ya tiene otra cita activa en el intervalo solicitado (CU-ADM-04).
 */
public class AppointmentOverlapException extends RuntimeException {

    public AppointmentOverlapException(String message) {
        super(message);
    }
}
