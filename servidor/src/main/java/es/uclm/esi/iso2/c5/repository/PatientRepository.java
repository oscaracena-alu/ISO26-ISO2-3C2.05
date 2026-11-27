package es.uclm.esi.iso2.c5.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import es.uclm.esi.iso2.c5.model.Patient;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByUsername(String username);

    @Query("SELECT COUNT(p) > 0 FROM Patient p WHERE p.dniOrSip = :dniOrSip")
    boolean existsByDniOrSip(@Param("dniOrSip") String dniOrSip);

    @Query("SELECT p FROM Patient p WHERE p.dniOrSip = :dniOrSip")
    Optional<Patient> findByDniOrSip(@Param("dniOrSip") String dniOrSip);
}