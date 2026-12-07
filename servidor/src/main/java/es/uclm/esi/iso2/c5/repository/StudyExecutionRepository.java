package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.StudyExecution;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositorio JPA para ejecuciones de pruebas diagnósticas (CU-MED-05).
 */
public interface StudyExecutionRepository extends JpaRepository<StudyExecution, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    boolean existsByDicomStudyUid(String dicomStudyUid);
}
