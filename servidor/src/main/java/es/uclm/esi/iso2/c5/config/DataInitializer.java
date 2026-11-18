package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.model.PermissionEntity;
import es.uclm.esi.iso2.c5.model.RoleEntity;
import es.uclm.esi.iso2.c5.repository.PermissionRepository;
import es.uclm.esi.iso2.c5.repository.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Inicializador de datos maestros para el sistema de control de acceso RBAC (CU-SYS-03).
 * Garantiza que los permisos del sistema y los roles esenciales existan en la base de datos
 * de forma idempotente tanto en arranques iniciales como sucesivos.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    public DataInitializer(PermissionRepository permissionRepository, RoleRepository roleRepository) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Verificando catálogo maestro de permisos y roles RBAC...");
        seedPermissions();
        seedDefaultRoles();
        log.info("Catálogo maestro de permisos y roles verificado con éxito.");
    }

    private void seedPermissions() {
        // SYSTEM
        getOrCreatePermission("ROLE_READ", "Consultar roles y permisos", "SYSTEM");
        getOrCreatePermission("ROLE_MANAGE", "Crear, editar y eliminar roles", "SYSTEM");
        getOrCreatePermission("USER_ASSIGN_ROLE", "Asignar roles a usuarios", "SYSTEM");
        getOrCreatePermission("SYSTEM_CONFIG", "Configuración de parámetros generales", "SYSTEM");

        // AUDIT
        getOrCreatePermission("AUDIT_READ", "Consultar trazas y registros de auditoría", "AUDIT");

        // CARE (Asistencial)
        getOrCreatePermission("ROOM_READ", "Consultar salas de radiodiagnóstico", "CARE");
        getOrCreatePermission("ROOM_MANAGE", "Crear y modificar salas de radiodiagnóstico", "CARE");

        // CLINICAL (Clínico)
        getOrCreatePermission("PRESCRIPTION_CREATE", "Crear solicitudes y prescripciones médicas", "CLINICAL");
        getOrCreatePermission("REPORT_READ", "Consultar informes radiológicos", "CLINICAL");
        getOrCreatePermission("REPORT_SIGN", "Validar y firmar informes radiológicos", "CLINICAL");

        // IMAGING (Imagen Médica / PACS)
        getOrCreatePermission("IMAGE_VIEW", "Visualizar estudios DICOM y archivo PACS", "IMAGING");
    }

    private PermissionEntity getOrCreatePermission(String key, String name, String module) {
        return permissionRepository.findByKey(key).orElseGet(() -> {
            PermissionEntity permission = new PermissionEntity(null, key, name, module);
            PermissionEntity saved = permissionRepository.save(permission);
            log.info("Permiso registrado en catálogo: {} [{}]", key, module);
            return saved;
        });
    }

    private void seedDefaultRoles() {
        // 1. Rol de Administrador General (Protegido por el sistema)
        if (!roleRepository.existsByName("ROLE_ADMIN")) {
            RoleEntity adminRole = new RoleEntity(
                    "ROLE_ADMIN",
                    "Administrador con control total del sistema y gestión de accesos",
                    true,
                    true
            );
            adminRole.setPermissions(new HashSet<>(permissionRepository.findAll()));
            roleRepository.save(adminRole);
            log.info("Rol maestro del sistema creado: ROLE_ADMIN (con todos los permisos asignados).");
        }

        // 2. Rol de Médico Radiólogo (Personalizado / configurable)
        if (!roleRepository.existsByName("ROLE_MEDICO")) {
            RoleEntity medicoRole = new RoleEntity(
                    "ROLE_MEDICO",
                    "Facultativo especialista en radiodiagnóstico",
                    true,
                    false
            );
            Set<PermissionEntity> medicoPerms = new HashSet<>();
            permissionRepository.findByKey("PRESCRIPTION_CREATE").ifPresent(medicoPerms::add);
            permissionRepository.findByKey("REPORT_READ").ifPresent(medicoPerms::add);
            permissionRepository.findByKey("REPORT_SIGN").ifPresent(medicoPerms::add);
            permissionRepository.findByKey("IMAGE_VIEW").ifPresent(medicoPerms::add);
            permissionRepository.findByKey("ROOM_READ").ifPresent(medicoPerms::add);

            medicoRole.setPermissions(medicoPerms);
            roleRepository.save(medicoRole);
            log.info("Rol predeterminado creado: ROLE_MEDICO.");
        }
    }
}
