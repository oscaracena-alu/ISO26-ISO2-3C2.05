package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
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
    private final ProcedureRepository procedureRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataFixtureRunner(UserRepository userRepository, ProcedureRepository procedureRepository,
                                PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.procedureRepository = procedureRepository;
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

        // Procedimientos de prueba
        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Tórax", "Radiografía convencional")) {
            procedureRepository.save(new Procedure("Tórax", "Radiografía convencional", 15,
                    "No requiere preparación previa.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Extremidades", "Radiografía convencional")) {
            procedureRepository.save(new Procedure("Extremidades", "Radiografía convencional", 15,
                    "Retirar objetos metálicos de la zona.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Columna", "Radiografía convencional")) {
            procedureRepository.save(new Procedure("Columna", "Radiografía convencional", 20,
                    "Retirar objetos metálicos de la zona.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Abdomen", "Radiografía convencional")) {
            procedureRepository.save(new Procedure("Abdomen", "Radiografía convencional", 20,
                    "Puede requerir ayuno según indicación médica.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Abdominal", "Ecografía")) {
            procedureRepository.save(new Procedure("Abdominal", "Ecografía", 30,
                    "Puede requerir ayuno previo.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Obstétrica", "Ecografía")) {
            procedureRepository.save(new Procedure("Obstétrica", "Ecografía", 30,
                    "No requiere preparación previa específica.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Doppler", "Ecografía")) {
            procedureRepository.save(new Procedure("Doppler", "Ecografía", 30,
                    "No requiere preparación previa específica.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Partes blandas", "Ecografía")) {
            procedureRepository.save(new Procedure("Partes blandas", "Ecografía", 20,
                    "No requiere preparación previa específica.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Mamografía", "Mamografía y tomosíntesis")) {
            procedureRepository.save(new Procedure("Mamografía", "Mamografía y tomosíntesis", 20,
                    "Evitar desodorantes o productos en la zona del pecho.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Tomosíntesis", "Mamografía y tomosíntesis")) {
            procedureRepository.save(new Procedure("Tomosíntesis", "Mamografía y tomosíntesis", 25,
                    "Evitar desodorantes o productos en la zona del pecho.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Cribado mamográfico periódico", "Mamografía y tomosíntesis")) {
            procedureRepository.save(new Procedure("Cribado mamográfico periódico", "Mamografía y tomosíntesis", 25,
                    "Seguir las indicaciones del programa de cribado.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Craneal", "Tomografía computarizada")) {
            procedureRepository.save(new Procedure("Craneal", "Tomografía computarizada", 15,
                    "Retirar objetos metálicos de la cabeza.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Torácica", "Tomografía computarizada")) {
            procedureRepository.save(new Procedure("Torácica", "Tomografía computarizada", 20,
                    "Puede requerir contraste intravenoso.", true, true));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Abdominal", "Tomografía computarizada")) {
            procedureRepository.save(new Procedure("Abdominal", "Tomografía computarizada", 25,
                    "Puede requerir ayuno y contraste intravenoso.", true, true));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Angio-TC", "Tomografía computarizada")) {
            procedureRepository.save(new Procedure("Angio-TC", "Tomografía computarizada", 30,
                    "Puede requerir contraste intravenoso.", true, true));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Cerebral", "Resonancia magnética")) {
            procedureRepository.save(new Procedure("Cerebral", "Resonancia magnética", 30,
                    "Retirar objetos metálicos y comunicar implantes.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Columna", "Resonancia magnética")) {
            procedureRepository.save(new Procedure("Columna", "Resonancia magnética", 35,
                    "Retirar objetos metálicos y comunicar implantes.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Articular", "Resonancia magnética")) {
            procedureRepository.save(new Procedure("Articular", "Resonancia magnética", 30,
                    "Retirar objetos metálicos y comunicar implantes.", false, false));
        }

        if (!procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase("Cardíaca", "Resonancia magnética")) {
            procedureRepository.save(new Procedure("Cardíaca", "Resonancia magnética", 60,
                    "Retirar objetos metálicos y comunicar implantes. Puede requerir contraste.",
                    true, true));
        }

        log.info("====================================================================");
    }
}
