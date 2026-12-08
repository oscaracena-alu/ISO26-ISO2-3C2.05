package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.ImagingAccessAction;
import es.uclm.esi.iso2.c5.model.ImagingAccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA del registro de auditoría de consultas DICOM (CU-MED-07, RNF-06).
 */
@Repository
public interface ImagingAccessLogRepository extends JpaRepository<ImagingAccessLog, Long> {

    List<ImagingAccessLog> findByPatientIdOrderByAccessedAtDesc(Long patientId);

    List<ImagingAccessLog> findByActionType(ImagingAccessAction actionType);
}
