package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JPA para prescripciones diagnósticas (CU-MED-01).
 */
@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
}
