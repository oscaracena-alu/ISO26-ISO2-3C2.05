package es.uclm.esi.iso2.c5.dto;

import es.uclm.esi.iso2.c5.model.Patient;

public record PatientResponse(
        Long id,
        String username,
        String fullName,
        String role,
        String accountStatus,
        String dniOrSip,
        String phone
) {
    public static PatientResponse fromEntity(Patient patient) {
        return new PatientResponse(
                patient.getId(),
                patient.getUsername(),
                patient.getFullName(),
                patient.getRole(),
                patient.getAccountStatus(),
                patient.getDniOrSip(),
                patient.getPhone()
        );
    }
}