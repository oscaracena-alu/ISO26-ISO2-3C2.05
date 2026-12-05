package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando una prescripción no está pendiente de cita (CU-ADM-04).
 */
public class PrescriptionNotPendingException extends RuntimeException {

    public PrescriptionNotPendingException(String message) {
        super(message);
    }
}
