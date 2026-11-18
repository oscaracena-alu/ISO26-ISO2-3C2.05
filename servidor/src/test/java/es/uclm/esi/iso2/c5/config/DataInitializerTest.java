package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.model.PermissionEntity;
import es.uclm.esi.iso2.c5.model.RoleEntity;
import es.uclm.esi.iso2.c5.repository.PermissionRepository;
import es.uclm.esi.iso2.c5.repository.RoleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private DataInitializer dataInitializer;

    @Test
    @DisplayName("Debe inicializar permisos y roles por defecto cuando la base de datos está vacía")
    void testRunInitializesWhenDatabaseEmpty() {
        when(permissionRepository.findByKey(anyString())).thenReturn(Optional.empty());
        when(permissionRepository.save(any(PermissionEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(permissionRepository.findAll()).thenReturn(Collections.emptyList());

        when(roleRepository.existsByName("ROLE_ADMIN")).thenReturn(false);
        when(roleRepository.existsByName("ROLE_MEDICO")).thenReturn(false);

        dataInitializer.run();

        // 11 permisos registrados
        verify(permissionRepository, times(11)).save(any(PermissionEntity.class));
        // 2 roles creados (ROLE_ADMIN, ROLE_MEDICO)
        verify(roleRepository, times(2)).save(any(RoleEntity.class));
    }

    @Test
    @DisplayName("Debe ser idempotente y no duplicar permisos ni roles si ya existen en la base de datos")
    void testRunDoesNotDuplicateWhenAlreadyExists() {
        PermissionEntity existing = new PermissionEntity(1L, "ROLE_READ", "Consultar roles", "SYSTEM");
        when(permissionRepository.findByKey(anyString())).thenReturn(Optional.of(existing));

        when(roleRepository.existsByName("ROLE_ADMIN")).thenReturn(true);
        when(roleRepository.existsByName("ROLE_MEDICO")).thenReturn(true);

        dataInitializer.run();

        verify(permissionRepository, never()).save(any(PermissionEntity.class));
        verify(roleRepository, never()).save(any(RoleEntity.class));
    }
}
