package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando una sala no es compatible con la modalidad de la prueba (CU-ADM-04).
 */
public class RoomNotAvailableException extends RuntimeException {

    public RoomNotAvailableException(String message) {
        super(message);
    }
}
