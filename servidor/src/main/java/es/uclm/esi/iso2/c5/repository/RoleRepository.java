package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {
    Optional<RoleEntity> findByName(String name);
    List<RoleEntity> findByActive(boolean active);
    boolean existsByName(String name);
}
