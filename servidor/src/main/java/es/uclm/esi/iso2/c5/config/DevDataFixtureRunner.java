package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.model.Appointment;
import es.uclm.esi.iso2.c5.model.DiagnosticRoom;
import es.uclm.esi.iso2.c5.model.Patient;
import es.uclm.esi.iso2.c5.model.Prescription;
import es.uclm.esi.iso2.c5.model.PrescriptionPriority;
import es.uclm.esi.iso2.c5.model.RoomStatus;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AppointmentRepository;
import es.uclm.esi.iso2.c5.repository.DiagnosticRoomRepository;
import es.uclm.esi.iso2.c5.repository.PatientRepository;
import es.uclm.esi.iso2.c5.repository.PrescriptionRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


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
    private final PatientRepository patientRepository;
    private final DiagnosticRoomRepository diagnosticRoomRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataFixtureRunner(UserRepository userRepository, ProcedureRepository procedureRepository,
                                PasswordEncoder passwordEncoder) {
        this(userRepository, procedureRepository, null, null, null, null, passwordEncoder);
    }

    public DevDataFixtureRunner(UserRepository userRepository, ProcedureRepository procedureRepository,
                                PatientRepository patientRepository, PasswordEncoder passwordEncoder) {
        this(userRepository, procedureRepository, patientRepository, null, null, null, passwordEncoder);
    }

    @Autowired
    public DevDataFixtureRunner(UserRepository userRepository, ProcedureRepository procedureRepository,
                                PatientRepository patientRepository,
                                DiagnosticRoomRepository diagnosticRoomRepository,
                                PrescriptionRepository prescriptionRepository,
                                AppointmentRepository appointmentRepository,
                                PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.procedureRepository = procedureRepository;
        this.patientRepository = patientRepository;
        this.diagnosticRoomRepository = diagnosticRoomRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.appointmentRepository = appointmentRepository;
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

        // Pacientes de prueba (CU-ADM-10)
        seedPatient("12345678Z", "12345678", "Juan", "Pérez García", LocalDate.of(1985, 5, 15),
                "MALE", "+34600112233", "juan.perez@example.com", "Calle Mayor 12, 1º B, Ciudad Real", true);
        seedPatient("11111111H", "23456789", "María", "García López", LocalDate.of(1990, 11, 20),
                "FEMALE", "+34611223344", "maria.garcia@example.com", "Avda. del Rey Santo 8, Ciudad Real", true);
        seedPatient("22222222J", "34567890", "Carlos", "Martínez Ruiz", LocalDate.of(1978, 3, 4),
                "MALE", "+34622334455", "carlos.martinez@example.com", "Calle Toledo 45, Ciudad Real", true);
        seedPatient("33333333P", "45678901", "Laura", "Sánchez Gómez", LocalDate.of(1995, 7, 29),
                "FEMALE", "+34633445566", "laura.sanchez@example.com", "Plaza del Pilar 3, Ciudad Real", true);
        seedPatient("44444444A", "56789012", "Antonio", "Fernández Díaz", LocalDate.of(1962, 1, 12),
                "MALE", "+34644556677", "antonio.fernandez@example.com", "Calle Calatrava 21, Ciudad Real", true);
        seedPatient("55555555K", "67890123", "Elena", "Jiménez Navarro", LocalDate.of(1988, 9, 17),
                "FEMALE", "+34655667788", "elena.jimenez@example.com", "Ronda de Granada 14, Ciudad Real", true);
        seedPatient("66666666Q", "78901234", "David", "Moreno Torres", LocalDate.of(2001, 12, 2),
                "MALE", "+34666778899", "david.moreno@example.com", "Calle Alarcos 19, Ciudad Real", true);
        seedPatient("77777777B", "89012345", "Sofía", "Romero Vázquez", LocalDate.of(1973, 6, 25),
                "FEMALE", "+34677889900", "sofia.romero@example.com", "Paseo Carlos Eraña 5, Ciudad Real", true);
        seedPatient("88888888Y", "90123456", "Javier", "Álvarez Castro", LocalDate.of(1955, 8, 9),
                "MALE", "+34688990011", "javier.alvarez@example.com", "Calle Ciruela 7, Ciudad Real", false);
        seedPatient("99999999R", "01234567", "Lucía", "Ortega Morales", LocalDate.of(1999, 4, 30),
                "OTHER", "+34699001122", "lucia.ortega@example.com", "Calle Paloma 10, Ciudad Real", false);

        seedRoomsAndAppointments();

        log.info("====================================================================");
    }

    private void seedRoomsAndAppointments() {
        if (diagnosticRoomRepository == null || prescriptionRepository == null
                || appointmentRepository == null || patientRepository == null) {
            return;
        }
        if (diagnosticRoomRepository.count() == 0) {
            diagnosticRoomRepository.save(new DiagnosticRoom(
                    "RX-01", "Sala Radiología Convencional 1", "Radiografía convencional",
                    RoomStatus.ACTIVE, true));
            diagnosticRoomRepository.save(new DiagnosticRoom(
                    "TAC-01", "Sala TAC Multicorte 1", "TAC",
                    RoomStatus.ACTIVE, true));
            log.info("  -> Creadas salas diagnósticas de prueba (RX-01, TAC-01)");
        }

        if (appointmentRepository.count() > 0 || prescriptionRepository.count() > 0) {
            return;
        }

        User doctor = userRepository.findByUsername("doctor.garcia").orElse(null);
        List<Patient> patients = patientRepository.findAll();
        List<Procedure> procedures = procedureRepository.findAll();
        List<DiagnosticRoom> rooms = diagnosticRoomRepository.findAll();
        if (doctor == null || patients.isEmpty() || procedures.isEmpty() || rooms.isEmpty()) {
            return;
        }

        for (int i = 0; i < Math.min(2, patients.size()); i++) {
            Patient patient = patients.get(i);
            Procedure procedure = procedures.get(i % procedures.size());
            DiagnosticRoom room = rooms.get(0);

            Prescription prescription = new Prescription(
                    patient.getId(),
                    doctor.getId(),
                    procedure.getId(),
                    PrescriptionPriority.NORMAL,
                    "Sintomatología de prueba para valoración diagnóstica.",
                    "Indicación clínica de desarrollo para estudio radiológico.",
                    "Fixture de desarrollo");
            prescription.markAsScheduled();
            Prescription savedPrescription = prescriptionRepository.save(prescription);

            LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10 + i).withMinute(0).withSecond(0).withNano(0);
            Appointment appointment = new Appointment(
                    savedPrescription.getId(),
                    patient.getId(),
                    room.getId(),
                    start,
                    start.plusMinutes(30),
                    "Cita de desarrollo lista para ejecución (CU-MED-05)",
                    "admision.lopez");
            Appointment savedAppointment = appointmentRepository.save(appointment);
            log.info("  -> Creada cita de prueba SCHEDULED: appointmentId={} (paciente={}, sala={})",
                    savedAppointment.getId(), patient.getDni(), room.getCode());
        }
    }

    private void seedPatient(String dni, String sip, String firstName, String lastName,
                             LocalDate birthDate, String gender, String phone,
                             String email, String address, boolean active) {
        if (patientRepository == null || patientRepository.existsByDni(dni) || patientRepository.existsBySip(sip)) {
            return;
        }
        Patient patient = new Patient();
        patient.setUsername("pat." + dni.toLowerCase());
        patient.setPasswordHash(passwordEncoder.encode("secret123"));
        patient.setFullName(firstName + " " + lastName);
        patient.setRole("PATIENT");
        patient.setAccountStatus(active ? User.STATUS_ACTIVE : User.STATUS_INACTIVE);
        patient.setDni(dni);
        patient.setSip(sip);
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setBirthDate(birthDate);
        patient.setGender(gender);
        patient.setPhone(phone);
        patient.setEmail(email);
        patient.setAddress(address);
        patient.setActive(active);
        patientRepository.save(patient);
    }
}
