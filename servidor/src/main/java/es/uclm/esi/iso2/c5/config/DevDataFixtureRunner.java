package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Fixture de desarrollo que se ejecuta EXCLUSIVAMENTE bajo el perfil Spring 'dev'.
 * En producción o tests normales este componente queda completamente inactivo y desactivado.
 */
@Component
@Profile("dev")
public class DevDataFixtureRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataFixtureRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataFixtureRunner(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        log.info("====================================================================");
        log.info("[FIXTURES] Perfil 'dev' activo: Cargando usuarios de prueba...");
        log.info("====================================================================");

        if (userRepository.findByUsername("doctor.garcia").isEmpty()) {
            userRepository.save(new User(
                    "doctor.garcia",
                    passwordEncoder.encode("secret123"),
                    "Dr. Carlos García",
                    "DOCTOR",
                    User.STATUS_ACTIVE
            ));
            log.info("  -> Creado usuario de prueba: doctor.garcia (rol DOCTOR)");
        }

        if (userRepository.findByUsername("paciente.perez").isEmpty()) {
            userRepository.save(new User(
                    "paciente.perez",
                    passwordEncoder.encode("secret123"),
                    "Juan Pérez Gómez",
                    "PATIENT",
                    User.STATUS_ACTIVE
            ));
            log.info("  -> Creado usuario de prueba: paciente.perez (rol PATIENT)");
        }

        if (userRepository.findByUsername("admision.lopez").isEmpty()) {
            userRepository.save(new User(
                    "admision.lopez",
                    passwordEncoder.encode("secret123"),
                    "Ana López Martín",
                    "ADMISSION",
                    User.STATUS_ACTIVE
            ));
            log.info("  -> Creado usuario de prueba: admision.lopez (rol ADMISSION)");
        }

        if (userRepository.findByUsername("admin.sistema").isEmpty()) {
            userRepository.save(new User(
                    "admin.sistema",
                    passwordEncoder.encode("admin123"),
                    "Administrador General",
                    "ADMIN",
                    User.STATUS_ACTIVE
            ));
            log.info("  -> Creado usuario de prueba: admin.sistema (rol ADMIN)");
        }

        log.info("====================================================================");
    }
}
