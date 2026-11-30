package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class PatientSearchRepositoryIntegrationTest {

    @Autowired
    private PatientRepository patientRepository;

    private Patient activePatient;
    private Patient inactivePatient;

    @BeforeEach
    void setUp() {
        activePatient = new Patient();
        activePatient.setUsername("12345678Z");
        activePatient.setPasswordHash("!NO_PASSWORD");
        activePatient.setFullName("Juan Pérez García");
        activePatient.setRole("PATIENT");
        activePatient.setAccountStatus(User.STATUS_ACTIVE);
        activePatient.setDni("12345678Z");
        activePatient.setSip("12345678");
        activePatient.setFirstName("Juan");
        activePatient.setLastName("Pérez García");
        activePatient.setBirthDate(LocalDate.of(1985, 5, 15));
        activePatient.setGender("MALE");
        activePatient.setPhone("+34600112233");
        activePatient.setActive(true);
        activePatient = patientRepository.saveAndFlush(activePatient);

        inactivePatient = new Patient();
        inactivePatient.setUsername("87654321X");
        inactivePatient.setPasswordHash("!NO_PASSWORD");
        inactivePatient.setFullName("María García López");
        inactivePatient.setRole("PATIENT");
        inactivePatient.setAccountStatus(User.STATUS_INACTIVE);
        inactivePatient.setDni("87654321X");
        inactivePatient.setSip("87654321");
        inactivePatient.setFirstName("María");
        inactivePatient.setLastName("García López");
        inactivePatient.setBirthDate(LocalDate.of(1990, 11, 20));
        inactivePatient.setGender("FEMALE");
        inactivePatient.setPhone("+34611223344");
        inactivePatient.setActive(false);
        inactivePatient = patientRepository.saveAndFlush(inactivePatient);
    }

    @Test
    @DisplayName("findByCriteria filtra correctamente por DNI, SIP, nombre parcial, fecha, estado y sanea inyección")
    void findByCriteriaFiltersCorrectly() {
        assertEquals(1, patientRepository.findByCriteria("12345678Z", null, null, null, null).size());
        assertEquals(1, patientRepository.findByCriteria("12345678z", null, null, null, null).size());
        assertEquals(1, patientRepository.findByCriteria(null, "87654321", null, null, null).size());
        assertEquals(2, patientRepository.findByCriteria(null, null, "garcía", null, null).size());
        assertEquals(1, patientRepository.findByCriteria(null, null, "garcía", null, true).size());
        assertEquals(1, patientRepository.findByCriteria(null, null, null, LocalDate.of(1990, 11, 20), false).size());
        assertEquals(0, patientRepository.findByCriteria("12345678Z", "87654321", null, null, null).size());
        assertEquals(0, patientRepository.findByCriteria(null, null, "\\%' OR 1=1 --", null, null).size());
    }

    @Test
    @DisplayName("findByDni y findBySip localizan pacientes exactos y @PreUpdate actualiza updatedAt")
    void findByDniSipAndPreUpdate() {
        assertTrue(patientRepository.findByDni("12345678Z").isPresent());
        assertTrue(patientRepository.findBySip("87654321").isPresent());
        assertTrue(patientRepository.findByDni("00000000T").isEmpty());

        assertNull(activePatient.getUpdatedAt());
        activePatient.setPhone("+34699887766");
        Patient updated = patientRepository.saveAndFlush(activePatient);
        assertNotNull(updated.getUpdatedAt());
    }
}
