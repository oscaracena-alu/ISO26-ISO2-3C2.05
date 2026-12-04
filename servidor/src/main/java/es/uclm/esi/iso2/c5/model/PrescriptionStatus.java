package es.uclm.esi.iso2.c5.model;

/**
 * Estado del ciclo de vida de una prescripción diagnóstica (CU-MED-01).
 */
public enum PrescriptionStatus {
    PENDING_APPOINTMENT,
    SCHEDULED,
    COMPLETED,
    CANCELLED
}
