package es.uclm.esi.iso2.c5.model;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.c5.dto.PatientResponse;

class PatientTest {

    @Test
    void defaultConstructor_setsPatientRoleAndActiveStatus() {
        Patient patient = new Patient();
        assertEquals("PATIENT", patient.getRole());
        assertEquals(User.STATUS_ACTIVE, patient.getAccountStatus());
        assertTrue(patient.isActive());
        assertNotNull(patient.getCreatedAt());
    }

    @Test
    void gettersSettersAndResponseMapping_preservePatientFields() {
        Patient patient = new Patient();
        patient.setId(5L);
        patient.setDni("22222222J");
        patient.setSip("SIP2222");
        patient.setFirstName("Juan");
        patient.setLastName("Pérez");
        patient.setBirthDate(LocalDate.of(1992, 3, 15));
        patient.setGender("MALE");
        patient.setPhone("699887766");
        patient.setEmail("juan@example.com");
        patient.setAddress("Calle Mayor 1");
        patient.onUpdate();

        assertEquals(5L, patient.getId());
        assertEquals("22222222J", patient.getDni());
        assertEquals("SIP2222", patient.getSip());
        assertEquals("Juan", patient.getFirstName());
        assertEquals("Pérez", patient.getLastName());
        assertEquals(LocalDate.of(1992, 3, 15), patient.getBirthDate());
        assertEquals("MALE", patient.getGender());
        assertEquals("699887766", patient.getPhone());
        assertEquals("juan@example.com", patient.getEmail());
        assertEquals("Calle Mayor 1", patient.getAddress());
        assertNotNull(patient.getUpdatedAt());

        PatientResponse dto = new PatientResponse(patient);
        assertEquals(5L, dto.getId());
        assertEquals("22222222J", dto.getDni());
        assertEquals("SIP2222", dto.getSip());
        assertEquals("Juan", dto.getFirstName());
        assertEquals("Pérez", dto.getLastName());
        assertEquals(LocalDate.of(1992, 3, 15), dto.getBirthDate());
        assertEquals("MALE", dto.getGender());
        assertEquals("699887766", dto.getPhone());
        assertEquals("juan@example.com", dto.getEmail());
        assertEquals("Calle Mayor 1", dto.getAddress());
        assertTrue(dto.isActive());
    }
}
