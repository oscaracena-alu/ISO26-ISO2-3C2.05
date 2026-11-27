package es.uclm.esi.iso2.c5.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.c5.dto.CreatePatientRequest;
import es.uclm.esi.iso2.c5.dto.PatientResponse;

class PatientTest {

    @Test
    void defaultConstructor_setsPatientRoleAndActiveStatus() {
        Patient patient = new Patient();
        assertEquals(Patient.ROLE_PATIENT, patient.getRole());
        assertEquals(User.STATUS_ACTIVE, patient.getAccountStatus());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "INACTIVE", "LOCKED"})
    void parameterizedConstructor_setsFieldsAndStatus(String status) {
        Patient patient = new Patient("j.perez", "hash123", "Juan Perez", status, "11111111H", "611223344");
        patient.setId(5L);
        patient.setDniOrSip("22222222J");
        patient.setPhone("699887766");

        assertEquals(5L, patient.getId());
        assertEquals("j.perez", patient.getUsername());
        assertEquals("hash123", patient.getPasswordHash());
        assertEquals("Juan Perez", patient.getFullName());
        assertEquals(Patient.ROLE_PATIENT, patient.getRole());
        assertEquals(status, patient.getAccountStatus());
        assertEquals("22222222J", patient.getDniOrSip());
        assertEquals("699887766", patient.getPhone());

        PatientResponse dto = PatientResponse.fromEntity(patient);
        assertEquals(5L, dto.id());
        assertEquals("j.perez", dto.username());
        assertEquals("Juan Perez", dto.fullName());
        assertEquals(Patient.ROLE_PATIENT, dto.role());
        assertEquals(status, dto.accountStatus());
        assertEquals("22222222J", dto.dniOrSip());
        assertEquals("699887766", dto.phone());
    }

    @Test
    void createPatientRequest_holdsExpectedValues() {
        CreatePatientRequest req = new CreatePatientRequest("user1", "pass123", "Nombre", "12345678Z", "600000000");
        assertEquals("user1", req.username());
        assertEquals("pass123", req.password());
        assertEquals("Nombre", req.fullName());
        assertEquals("12345678Z", req.dniOrSip());
        assertEquals("600000000", req.phone());
    }
}
