package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando la cuenta de usuario se encuentra inactiva o bloqueada.
 * Se mapea a HTTP 403 Forbidden.
 */
public class AccountLockedException extends RuntimeException {

    public AccountLockedException(String message) {
        super(message);
    }
}
