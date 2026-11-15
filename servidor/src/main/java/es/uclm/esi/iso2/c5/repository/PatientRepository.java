package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByDni(String dni);
    boolean existsBySip(String sip);
}