package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.ServerApplication;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.model.Procedure;
import es.uclm.esi.iso2.c5.repository.ProcedureRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ConfigAndRunnerTest {

    @Test
    @DisplayName("Verificación de SecurityConfig y PasswordEncoder bean")
    void testSecurityConfig() {
        SecurityConfig config = new SecurityConfig();
        PasswordEncoder encoder = config.passwordEncoder();
        assertNotNull(encoder);
        assertTrue(encoder.matches("test", encoder.encode("test")));
    }

    @Test
    @DisplayName("DevDataFixtureRunner inserta los 4 usuarios si la base de datos está vacía")
    void testDevDataFixtureRunnerWhenEmpty() {
        UserRepository userRepository = mock(UserRepository.class);
        ProcedureRepository procedureRepository = mock(ProcedureRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(anyString(), anyString())).thenReturn(false);

        DevDataFixtureRunner runner = new DevDataFixtureRunner(userRepository, procedureRepository, passwordEncoder);
        runner.run();

        verify(userRepository, times(4)).save(any(User.class));
    }

    @Test
    @DisplayName("DevDataFixtureRunner no duplica usuarios si ya existen en la base de datos")
    void testDevDataFixtureRunnerWhenUsersAlreadyExist() {
        UserRepository userRepository = mock(UserRepository.class);
        ProcedureRepository procedureRepository = mock(ProcedureRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        User existingUser = new User("doctor.garcia", "hash", "Dr.", "DOCTOR", User.STATUS_ACTIVE);
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.of(existingUser));
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(anyString(), anyString())).thenReturn(false);

        DevDataFixtureRunner runner = new DevDataFixtureRunner(userRepository, procedureRepository, passwordEncoder);
        runner.run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("DevDataFixtureRunner inserta los procedimientos si no existen")
    void testDevDataFixtureRunnerWhenProceduresDoNotExist() {
        UserRepository userRepository = mock(UserRepository.class);
        ProcedureRepository procedureRepository = mock(ProcedureRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(anyString(), anyString()))
                .thenReturn(false);

        DevDataFixtureRunner runner = new DevDataFixtureRunner(userRepository, procedureRepository, passwordEncoder);
        runner.run();

        verify(procedureRepository, times(19)).save(any(Procedure.class));
    }

    @Test
    @DisplayName("DevDataFixtureRunner no duplica procedimientos si ya existen")
    void testDevDataFixtureRunnerWhenProceduresAlreadyExist() {
        UserRepository userRepository = mock(UserRepository.class);
        ProcedureRepository procedureRepository = mock(ProcedureRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(procedureRepository.existsByNameIgnoreCaseAndTypeIgnoreCase(anyString(), anyString()))
                .thenReturn(true);

        DevDataFixtureRunner runner = new DevDataFixtureRunner(userRepository, procedureRepository, passwordEncoder);
        runner.run();

        verify(procedureRepository, never()).save(any(Procedure.class));
    }

    @Test
    @DisplayName("Verificación de instanciación de ServerApplication")
    void testServerApplicationInstantiation() {
        ServerApplication app = new ServerApplication();
        assertNotNull(app);
    }
}
