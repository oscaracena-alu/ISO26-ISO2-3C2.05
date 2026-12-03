
package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.Procedure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * JPA repository for data access operations on the Procedure entity.
 */
@Repository
public interface ProcedureRepository extends JpaRepository<Procedure, Long> {

    List<Procedure> findByActive(boolean active);

    boolean existsByNameIgnoreCaseAndTypeIgnoreCase(String name, String type);

    boolean existsByNameIgnoreCaseAndTypeIgnoreCaseAndIdNot(
        String name, String type, Long id);

    List<Procedure> findByNameContainingIgnoreCase(String name);
    
    Procedure findProcedureById(Long id);
}

