package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByDni(String dni);
    boolean existsBySip(String sip);
    Optional<Patient> findByDni(String dni);
    Optional<Patient> findBySip(String sip);

    @Query("SELECT p FROM Patient p WHERE "
            + "(:dni IS NULL OR UPPER(p.dni) = UPPER(:dni)) AND "
            + "(:sip IS NULL OR p.sip = :sip) AND "
            + "(:name IS NULL OR "
            + "LOWER(CONCAT(p.firstName, ' ', p.lastName)) LIKE LOWER(CONCAT('%', :name, '%')) ESCAPE '\\' OR "
            + "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :name, '%')) ESCAPE '\\') AND "
            + "(:birthDate IS NULL OR p.birthDate = :birthDate) AND "
            + "(:active IS NULL OR p.active = :active)")
    List<Patient> findByCriteria(
            @Param("dni") String dni,
            @Param("sip") String sip,
            @Param("name") String name,
            @Param("birthDate") LocalDate birthDate,
            @Param("active") Boolean active);
}