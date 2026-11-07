package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JPA para registro y consulta de eventos de auditoría.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
