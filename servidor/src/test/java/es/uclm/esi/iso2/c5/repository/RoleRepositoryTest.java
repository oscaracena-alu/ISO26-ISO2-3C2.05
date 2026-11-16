package es.uclm.esi.iso2.c5.repository;

import es.uclm.esi.iso2.c5.model.PermissionEntity;
import es.uclm.esi.iso2.c5.model.RoleEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@EntityScan(basePackages = "es.uclm.esi.iso2.c5.model")
class RoleRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    private PermissionEntity permission1;
    private PermissionEntity permission2;

    @BeforeEach
    void setUp() {
        permission1 = new PermissionEntity(null, "SISTEMA_CONFIG", "Configurar parámetros del sistema", "SISTEMA");
        permission2 = new PermissionEntity(null, "AUDIT_VIEW", "Consultar logs de auditoría", "SISTEMA");
        entityManager.persist(permission1);
        entityManager.persist(permission2);
        entityManager.flush();
    }

    @Test
    @DisplayName("Debe persistir un nuevo rol asociado a permisos y recuperarlo por ID")
    void shouldSaveRoleWithPermissionsAndFindById() {
        RoleEntity role = new RoleEntity("ROLE_ADMIN", "Administrador total del sistema", true, true);
        role.setPermissions(Set.of(permission1, permission2));

        RoleEntity savedRole = roleRepository.save(role);
        entityManager.flush();
        entityManager.clear();

        Optional<RoleEntity> found = roleRepository.findById(savedRole.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("ROLE_ADMIN");
        assertThat(found.get().isProtected()).isTrue();
        assertThat(found.get().isActive()).isTrue();
        assertThat(found.get().getPermissions()).hasSize(2);
    }

    @Test
    @DisplayName("Debe buscar un rol por nombre exacto")
    void shouldFindByNameAndReturnPresent() {
        RoleEntity role = new RoleEntity("ROLE_MEDICO", "Facultativo radiólogo", true, false);
        role.setPermissions(Set.of(permission1));
        entityManager.persist(role);
        entityManager.flush();

        Optional<RoleEntity> found = roleRepository.findByName("ROLE_MEDICO");
        assertThat(found).isPresent();
        assertThat(found.get().getDescription()).isEqualTo("Facultativo radiólogo");
    }

    @Test
    @DisplayName("Debe filtrar roles por su estado de activación")
    void shouldFindByActive() {
        RoleEntity activeRole = new RoleEntity("ROLE_ACTIVE", "Rol activo", true, false);
        RoleEntity inactiveRole = new RoleEntity("ROLE_INACTIVE", "Rol inactivo", false, false);
        entityManager.persist(activeRole);
        entityManager.persist(inactiveRole);
        entityManager.flush();

        List<RoleEntity> activeRoles = roleRepository.findByActive(true);
        assertThat(activeRoles).extracting(RoleEntity::getName).contains("ROLE_ACTIVE").doesNotContain("ROLE_INACTIVE");

        List<RoleEntity> inactiveRoles = roleRepository.findByActive(false);
        assertThat(inactiveRoles).extracting(RoleEntity::getName).contains("ROLE_INACTIVE").doesNotContain("ROLE_ACTIVE");
    }

    @Test
    @DisplayName("Debe verificar si un rol existe por su nombre")
    void shouldCheckIfExistsByName() {
        RoleEntity role = new RoleEntity("ROLE_TECNICO", "Personal de sala", true, false);
        entityManager.persist(role);
        entityManager.flush();

        assertThat(roleRepository.existsByName("ROLE_TECNICO")).isTrue();
        assertThat(roleRepository.existsByName("ROLE_INEXISTENTE")).isFalse();
    }

    @Test
    @DisplayName("Debe fallar al intentar insertar dos roles con el mismo nombre (restricción de unicidad)")
    void shouldThrowExceptionWhenDuplicateRoleName() {
        RoleEntity role1 = new RoleEntity("ROLE_DUPLICADO", "Primer rol", true, false);
        entityManager.persist(role1);
        entityManager.flush();

        RoleEntity role2 = new RoleEntity("ROLE_DUPLICADO", "Segundo rol con mismo nombre", true, false);

        assertThrows(DataIntegrityViolationException.class, () -> {
            roleRepository.saveAndFlush(role2);
        });
    }
}
