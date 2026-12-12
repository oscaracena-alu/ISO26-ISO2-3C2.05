package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando no existe o no está operativa la sala indicada (CU-ADM-04).
 */
public class RoomNotFoundException extends RuntimeException {

    public RoomNotFoundException(String message) {
        super(message);
    }
}
