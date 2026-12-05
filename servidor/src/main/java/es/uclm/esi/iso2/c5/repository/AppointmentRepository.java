package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

/**
 * Repositorio JPA para citas diagnósticas (CU-ADM-04).
 */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /**
     * Cuenta las citas activas de una sala cuyo intervalo se solapa con el solicitado.
     *
     * <p>Dos intervalos {@code [inicio, fin)} se solapan cuando
     * {@code inicioExistente < finNuevo && finExistente > inicioNuevo}, por lo que
     * un hueco adyacente exacto (fin existente == inicio nuevo) no cuenta como solapamiento.</p>
     */
    @Query("SELECT COUNT(a) FROM Appointment a "
            + "WHERE a.roomId = :roomId "
            + "AND a.status = :status "
            + "AND a.scheduledStart < :end "
            + "AND a.scheduledEnd > :start")
    long countOverlapping(@Param("roomId") Long roomId,
                          @Param("status") AppointmentStatus status,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);
}
