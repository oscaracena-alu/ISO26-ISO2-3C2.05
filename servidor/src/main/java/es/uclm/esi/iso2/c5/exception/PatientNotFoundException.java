package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando no se encuentra un paciente por ID, DNI o SIP.
 */
public class PatientNotFoundException extends RuntimeException {

    public PatientNotFoundException(String message) {
        super(message);
    }
}
