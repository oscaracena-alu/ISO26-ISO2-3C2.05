package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.PermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PermissionRepository extends JpaRepository<PermissionEntity, Long> {
    Optional<PermissionEntity> findByKey(String key);
    boolean existsByKey(String key);
}
