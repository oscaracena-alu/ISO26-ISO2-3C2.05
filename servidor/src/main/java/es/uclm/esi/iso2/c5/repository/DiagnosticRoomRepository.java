package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.DiagnosticRoom;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositorio JPA para salas diagnósticas (CU-ADM-04).
 */
@Repository
public interface DiagnosticRoomRepository extends JpaRepository<DiagnosticRoom, Long> {

    /**
     * Recupera la sala aplicando un bloqueo pesimista de escritura, serializando
     * las comprobaciones de disponibilidad concurrentes sobre la misma sala.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM DiagnosticRoom r WHERE r.id = :id")
    Optional<DiagnosticRoom> findByIdForUpdate(@Param("id") Long id);
}
