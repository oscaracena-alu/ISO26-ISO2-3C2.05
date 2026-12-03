
package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Procedure;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@EntityScan(basePackages = "es.uclm.esi.iso2.c5.model")
class ProcedureRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProcedureRepository procedureRepository;

    @Test
    @DisplayName("Debe persistir una prueba y recuperarla por ID")
    void shouldSaveProcedureAndFindById() {
        Procedure procedure = new Procedure(
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false
        );

        Procedure savedProcedure = procedureRepository.save(procedure);
        entityManager.flush();
        entityManager.clear();

        Procedure found = procedureRepository.findProcedureById(savedProcedure.getId());

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(savedProcedure.getId());
        assertThat(found.getName()).isEqualTo("Tórax");
        assertThat(found.getType()).isEqualTo("Radiografía convencional");
        assertThat(found.getEstimatedDuration()).isEqualTo(15);
        assertThat(found.getPriorPreparation()).isEqualTo("No requiere preparación previa.");
        assertThat(found.isRequiresContrast()).isFalse();
        assertThat(found.isRequiresConsent()).isFalse();
        assertThat(found.isActive()).isTrue();
    }

    @Test
    @DisplayName("Debe devolver null cuando no existe una prueba con ese ID")
    void shouldReturnNullWhenProcedureDoesNotExist() {
        Procedure found = procedureRepository.findProcedureById(999L);

        assertThat(found).isNull();
    }

    @Test
    @DisplayName("Debe filtrar las pruebas por su estado de activación")
    void shouldFindByActive() {
        Procedure activeProcedure = new Procedure(
                "Tórax", "Radiografía convencional", 15,
                null, false, false
        );

        Procedure inactiveProcedure = new Procedure(
                "Craneal", "Tomografía computarizada", 20,
                null, true, false
        );
        inactiveProcedure.setActive(false);

        entityManager.persist(activeProcedure);
        entityManager.persist(inactiveProcedure);
        entityManager.flush();

        List<Procedure> activeProcedures = procedureRepository.findByActive(true);

        assertThat(activeProcedures)
                .extracting(Procedure::getName)
                .contains("Tórax")
                .doesNotContain("Craneal");

        List<Procedure> inactiveProcedures = procedureRepository.findByActive(false);

        assertThat(inactiveProcedures)
                .extracting(Procedure::getName)
                .contains("Craneal")
                .doesNotContain("Tórax");
    }

    @Test
    @DisplayName("Debe comprobar si existe una prueba por nombre y tipo ignorando mayúsculas")
    void shouldCheckIfExistsByNameAndTypeIgnoreCase() {
        Procedure procedure = new Procedure(
                "Tórax", "Radiografía convencional", 15,
                null, false, false
        );

        entityManager.persist(procedure);
        entityManager.flush();

        assertThat(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(
                "tórax", "RADIOGRAFÍA CONVENCIONAL"
        )).isTrue();

        assertThat(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(
                "Abdominal", "Ecografía"
        )).isFalse();
    }

    @Test
    @DisplayName("Debe comprobar si existe otra prueba con el mismo nombre y tipo")
    void shouldCheckIfExistsByNameAndTypeAndIdNot() {
        Procedure procedure1 = new Procedure(
                "Tórax", "Radiografía convencional", 15,
                null, false, false
        );

        Procedure procedure2 = new Procedure(
                "Abdominal", "Ecografía", 30,
                null, false, false
        );

        entityManager.persist(procedure1);
        entityManager.persist(procedure2);
        entityManager.flush();

        assertThat(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
                "Tórax", "Radiografía convencional", procedure2.getId()
        )).isTrue();

        assertThat(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
                "Tórax", "Radiografía convencional", procedure1.getId()
        )).isFalse();
    }

    @Test
    @DisplayName("Debe buscar pruebas por parte del nombre ignorando mayúsculas")
    void shouldFindByNameContainingIgnoreCase() {
        Procedure procedure1 = new Procedure(
                "Tórax", "Radiografía convencional", 15,
                null, false, false
        );

        Procedure procedure2 = new Procedure(
                "Abdominal", "Ecografía", 30,
                null, false, false
        );

        Procedure procedure3 = new Procedure(
                "Craneal", "Tomografía computarizada", 20,
                null, true, false
        );

        entityManager.persist(procedure1);
        entityManager.persist(procedure2);
        entityManager.persist(procedure3);
        entityManager.flush();

        List<Procedure> found = procedureRepository.findByNameContainingIgnoreCase("ÓR");

        assertThat(found)
                .extracting(Procedure::getName)
                .contains("Tórax")
                .doesNotContain("Abdominal", "Craneal");
    }

    @Test
    @DisplayName("Debe permitir el mismo nombre cuando el tipo es diferente")
    void shouldAllowSameNameWithDifferentType() {
        Procedure procedure1 = new Procedure(
                "Abdominal", "Ecografía", 30,
                null, false, false
        );

        Procedure procedure2 = new Procedure(
                "Abdominal", "Tomografía computarizada", 20,
                null, true, false
        );

        procedureRepository.save(procedure1);
        procedureRepository.saveAndFlush(procedure2);

        assertThat(procedureRepository.findAll())
                .filteredOn(procedure -> procedure.getName().equals("Abdominal"))
                .hasSize(2);
    }

    @Test
    @DisplayName("Debe impedir insertar dos pruebas con el mismo nombre y tipo")
    void shouldThrowExceptionWhenDuplicateNameAndType() {
        Procedure procedure1 = new Procedure(
                "Tórax", "Radiografía convencional", 15,
                null, false, false
        );

        entityManager.persistAndFlush(procedure1);

        Procedure procedure2 = new Procedure(
                "Tórax", "Radiografía convencional", 20,
                null, false, true
        );

        assertThrows(DataIntegrityViolationException.class, () ->
                procedureRepository.saveAndFlush(procedure2)
        );
    }
}
