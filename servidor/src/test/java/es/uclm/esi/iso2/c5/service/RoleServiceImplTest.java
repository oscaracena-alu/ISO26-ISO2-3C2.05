package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleUpdateRequestDTO;
import es.uclm.esi.iso2.c5.model.PermissionEntity;
import es.uclm.esi.iso2.c5.model.RoleEntity;
import es.uclm.esi.iso2.c5.exception.ProtectedRoleException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoleAlreadyExistsException;
import es.uclm.esi.iso2.c5.exception.RoleInUseException;
import es.uclm.esi.iso2.c5.repository.PermissionRepository;
import es.uclm.esi.iso2.c5.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RoleServiceImpl roleService;

    private PermissionEntity perm1;
    private PermissionEntity perm2;
    private RoleEntity adminRole;
    private RoleEntity doctorRole;
    private User testUser;

    @BeforeEach
    void setUp() {
        perm1 = new PermissionEntity(1L, "ROLES_GESTION", "Gestión de roles", "SISTEMA");
        perm2 = new PermissionEntity(2L, "PARAM_CONFIG", "Parámetros globales", "SISTEMA");

        adminRole = new RoleEntity("ROLE_ADMIN", "Administrador total", true, true);
        adminRole.setId(1L);
        adminRole.setPermissions(new HashSet<>(Set.of(perm1, perm2)));

        doctorRole = new RoleEntity("ROLE_MEDICO", "Facultativo clínico", true, false);
        doctorRole.setId(2L);
        doctorRole.setPermissions(new HashSet<>(Set.of(perm1)));

        testUser = new User("doctor_garcia", "hash123", "Dr. García", "ROLE_MEDICO", User.STATUS_ACTIVE);
        testUser.setId(10L);
    }

    @Test
    @DisplayName("Debe crear un rol satisfactoriamente cuando los datos son válidos")
    void shouldCreateRoleSuccessfully() {
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_TECNICO", "Personal de sala", List.of(1L, 2L));

        when(roleRepository.existsByName("ROLE_TECNICO")).thenReturn(false);
        when(permissionRepository.findAllById(any())).thenReturn(List.of(perm1, perm2));

        RoleEntity savedEntity = new RoleEntity("ROLE_TECNICO", "Personal de sala", true, false);
        savedEntity.setId(5L);
        savedEntity.setPermissions(new HashSet<>(Set.of(perm1, perm2)));
        when(roleRepository.save(any(RoleEntity.class))).thenReturn(savedEntity);

        RoleResponseDTO response = roleService.createRole(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("ROLE_TECNICO");
        assertThat(response.isActive()).isTrue();
        assertThat(response.isProtected()).isFalse();
        assertThat(response.getPermissions()).hasSize(2);
        verify(roleRepository, times(1)).save(any(RoleEntity.class));
    }

    @Test
    @DisplayName("Debe lanzar RoleAlreadyExistsException si el nombre ya está registrado")
    void shouldThrowRoleAlreadyExistsExceptionWhenNameDuplicated() {
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_ADMIN", "Duplicado", List.of(1L));
        when(roleRepository.existsByName("ROLE_ADMIN")).thenReturn(true);

        assertThrows(RoleAlreadyExistsException.class, () -> roleService.createRole(request));
        verify(roleRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException si algún permiso solicitado no existe")
    void shouldThrowResourceNotFoundExceptionWhenPermissionNotFound() {
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_NUEVO", "Desc", List.of(1L, 999L));
        when(roleRepository.existsByName("ROLE_NUEVO")).thenReturn(false);
        when(permissionRepository.findAllById(any())).thenReturn(List.of(perm1));

        assertThrows(ResourceNotFoundException.class, () -> roleService.createRole(request));
        verify(roleRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar la descripción, estado y permisos de un rol existente")
    void shouldUpdateRoleSuccessfully() {
        RoleUpdateRequestDTO updateRequest = new RoleUpdateRequestDTO("Descripción nueva", false, List.of(2L));

        when(roleRepository.findById(2L)).thenReturn(Optional.of(doctorRole));
        when(permissionRepository.findAllById(List.of(2L))).thenReturn(List.of(perm2));
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoleResponseDTO result = roleService.updateRole(2L, updateRequest);

        assertThat(result.getDescription()).isEqualTo("Descripción nueva");
        assertThat(result.isActive()).isFalse();
        assertThat(result.getPermissions()).hasSize(1);
        assertThat(result.getPermissions().get(0).getKey()).isEqualTo("PARAM_CONFIG");
    }

    @Test
    @DisplayName("Debe bloquear la eliminación de un rol protegido del sistema")
    void shouldThrowProtectedRoleExceptionWhenDeletingProtectedRole() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(adminRole));

        assertThrows(ProtectedRoleException.class, () -> roleService.deleteRole(1L));
        verify(roleRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Debe bloquear la eliminación de un rol que tiene usuarios asignados en UserRepository")
    void shouldThrowRoleInUseExceptionWhenDeletingRoleAssignedToUsers() {
        when(roleRepository.findById(2L)).thenReturn(Optional.of(doctorRole));
        when(userRepository.existsByRole("ROLE_MEDICO")).thenReturn(true);

        assertThrows(RoleInUseException.class, () -> roleService.deleteRole(2L));
        verify(roleRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Debe eliminar el rol satisfactoriamente cuando no es protegido y no tiene usuarios vinculados")
    void shouldDeleteRoleSuccessfullyWhenNotProtectedAndNotInUse() {
        when(roleRepository.findById(2L)).thenReturn(Optional.of(doctorRole));
        when(userRepository.existsByRole("ROLE_MEDICO")).thenReturn(false);

        roleService.deleteRole(2L);

        verify(roleRepository, times(1)).delete(doctorRole);
    }

    @Test
    @DisplayName("Debe listar roles filtrando por estado activo cuando se indica el parámetro")
    void shouldGetAllRolesWithActiveFilter() {
        when(roleRepository.findByActive(true)).thenReturn(List.of(adminRole, doctorRole));

        List<RoleResponseDTO> activeRoles = roleService.getAllRoles(true);

        assertThat(activeRoles).hasSize(2);
        verify(roleRepository, times(1)).findByActive(true);
    }

    @Test
    @DisplayName("Debe listar todos los permisos del catálogo mapeados a DTO")
    void shouldGetAllPermissions() {
        when(permissionRepository.findAll()).thenReturn(List.of(perm1, perm2));

        List<PermissionResponseDTO> permissions = roleService.getAllPermissions();

        assertThat(permissions).hasSize(2);
        assertThat(permissions).extracting(PermissionResponseDTO::getKey)
                .containsExactlyInAnyOrder("ROLES_GESTION", "PARAM_CONFIG");
    }

    @Test
    @DisplayName("Debe asignar un nuevo rol a un usuario existente")
    void shouldAssignRoleToUserSuccessfully() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(adminRole));
        when(userRepository.findById(10L)).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        roleService.assignRoleToUser(10L, 1L);

        assertThat(testUser.getRole()).isEqualTo("ROLE_ADMIN");
        verify(userRepository, times(1)).save(testUser);
    }

    @Test
    @DisplayName("Error-Guessing: Asignar un rol inexistente lanza ResourceNotFoundException")
    void shouldThrowWhenAssigningNonExistentRole() {
        when(roleRepository.findById(9999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> roleService.assignRoleToUser(10L, 9999L));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error-Guessing: Asignar rol a un usuario inexistente lanza ResourceNotFoundException")
    void shouldThrowWhenAssigningToNonExistentUser() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(adminRole));
        when(userRepository.findById(9999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> roleService.assignRoleToUser(9999L, 1L));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Error-Guessing: IDs de permisos duplicados en la petición se deduplican en el Set")
    void shouldDeduplicatePermissionsWhenDuplicateIdsSent() {
        // Petición con [1L, 1L, 2L]
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_AUDITOR", "Desc", List.of(1L, 1L, 2L));

        when(roleRepository.existsByName("ROLE_AUDITOR")).thenReturn(false);
        when(permissionRepository.findAllById(any())).thenReturn(List.of(perm1, perm2));

        RoleEntity savedEntity = new RoleEntity("ROLE_AUDITOR", "Desc", true, false);
        savedEntity.setId(8L);
        savedEntity.setPermissions(new HashSet<>(Set.of(perm1, perm2)));
        when(roleRepository.save(any(RoleEntity.class))).thenReturn(savedEntity);

        RoleResponseDTO response = roleService.createRole(request);

        assertThat(response.getPermissions()).hasSize(2);
    }

    @Test
    @DisplayName("Debe listar todos los roles sin filtro cuando active es null")
    void shouldGetAllRolesWhenActiveIsNull() {
        when(roleRepository.findAll()).thenReturn(List.of(adminRole, doctorRole));

        List<RoleResponseDTO> roles = roleService.getAllRoles(null);

        assertThat(roles).hasSize(2);
        verify(roleRepository, times(1)).findAll();
        verify(roleRepository, never()).findByActive(anyBoolean());
    }

    @Test
    @DisplayName("Debe listar roles inactivos cuando active es false")
    void shouldGetAllRolesWhenActiveIsFalse() {
        doctorRole.setActive(false);
        when(roleRepository.findByActive(false)).thenReturn(List.of(doctorRole));

        List<RoleResponseDTO> roles = roleService.getAllRoles(false);

        assertThat(roles).hasSize(1);
        assertThat(roles.get(0).isActive()).isFalse();
        verify(roleRepository, times(1)).findByActive(false);
    }

    @Test
    @DisplayName("Debe obtener un rol por su ID satisfactoriamente")
    void shouldGetRoleByIdSuccessfully() {
        when(roleRepository.findById(1L)).thenReturn(Optional.of(adminRole));

        RoleResponseDTO result = roleService.getRoleById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("ROLE_ADMIN");
        assertThat(result.getPermissions()).hasSize(2);
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException al consultar un ID de rol inexistente")
    void shouldThrowResourceNotFoundExceptionWhenRoleByIdNotFound() {
        when(roleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> roleService.getRoleById(999L));
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException al actualizar un rol inexistente")
    void shouldThrowResourceNotFoundExceptionWhenUpdatingNonExistentRole() {
        RoleUpdateRequestDTO dto = new RoleUpdateRequestDTO("Nueva desc", true, List.of(1L));
        when(roleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> roleService.updateRole(999L, dto));
        verify(roleRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar sólo los campos no nulos (description null, active null, permissionIds null o vacío)")
    void shouldUpdateOnlyNonNullFields() {
        // Objeto existente con valores iniciales
        RoleEntity existing = new RoleEntity("ROLE_TEST", "Desc original", true, false);
        existing.setId(5L);
        existing.setPermissions(new HashSet<>(Set.of(perm1)));

        when(roleRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(roleRepository.save(any(RoleEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // DTO con description null, active null, permissionIds null
        RoleUpdateRequestDTO dtoNullFields = new RoleUpdateRequestDTO();
        dtoNullFields.setDescription(null);
        dtoNullFields.setActive(null);
        dtoNullFields.setPermissionIds(null);

        RoleResponseDTO res1 = roleService.updateRole(5L, dtoNullFields);
        assertThat(res1.getDescription()).isEqualTo("Desc original");
        assertThat(res1.isActive()).isTrue();
        assertThat(res1.getPermissions()).hasSize(1);

        // DTO con permissionIds lista vacía
        RoleUpdateRequestDTO dtoEmptyPerms = new RoleUpdateRequestDTO("Nueva desc", false, List.of());
        RoleResponseDTO res2 = roleService.updateRole(5L, dtoEmptyPerms);
        assertThat(res2.getDescription()).isEqualTo("Nueva desc");
        assertThat(res2.isActive()).isFalse();
        assertThat(res2.getPermissions()).hasSize(1); // Permisos intactos
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException al actualizar si algún permiso no existe")
    void shouldThrowWhenUpdatingRoleWithNonExistentPermissions() {
        RoleUpdateRequestDTO dto = new RoleUpdateRequestDTO("Desc", true, List.of(1L, 999L));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(doctorRole));
        when(permissionRepository.findAllById(List.of(1L, 999L))).thenReturn(List.of(perm1));

        assertThrows(ResourceNotFoundException.class, () -> roleService.updateRole(2L, dto));
        verify(roleRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar ResourceNotFoundException al intentar eliminar un rol inexistente")
    void shouldThrowResourceNotFoundExceptionWhenDeletingNonExistentRole() {
        when(roleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> roleService.deleteRole(999L));
        verify(roleRepository, never()).delete(any());
    }
}
