package es.uclm.esi.iso2.c5.model;

import es.uclm.esi.iso2.c5.dto.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ModelAndDtoTest {

    @Test
    @DisplayName("Verificación completa de getters, setters y lógica de dominio de User")
    void testUserEntity() {
        User user = new User();
        user.setId(10L);
        user.setUsername("test.user");
        user.setPasswordHash("hash123");
        user.setFullName("Nombre Completo");
        user.setRole("DOCTOR");
        user.setAccountStatus(User.STATUS_ACTIVE);
        user.setFailedAttempts(2);

        assertEquals(10L, user.getId());
        assertEquals("test.user", user.getUsername());
        assertEquals("hash123", user.getPasswordHash());
        assertEquals("Nombre Completo", user.getFullName());
        assertEquals("DOCTOR", user.getRole());
        assertEquals(User.STATUS_ACTIVE, user.getAccountStatus());
        assertEquals(2, user.getFailedAttempts());
        assertTrue(user.isAccountActive());

        // Constructor con parámetros
        User paramUser = new User("usr", "pwd", "Nom", "PATIENT", null);
        assertEquals(User.STATUS_ACTIVE, paramUser.getAccountStatus());

        // Incremento y reseteo
        paramUser.incrementFailedAttempts();
        assertEquals(1, paramUser.getFailedAttempts());
        paramUser.resetFailedAttempts();
        assertEquals(0, paramUser.getFailedAttempts());
    }

    @Test
    @DisplayName("Verificación completa de getters, setters y constructores de AuditLog")
    void testAuditLogEntity() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog audit = new AuditLog();
        audit.setId(1L);
        audit.setTimestamp(now);
        audit.setUsername("audit.user");
        audit.setEventType("LOGIN_SUCCESS");
        audit.setSuccess(true);
        audit.setDetails("Detalle auditoría");

        assertEquals(1L, audit.getId());
        assertEquals(now, audit.getTimestamp());
        assertEquals("audit.user", audit.getUsername());
        assertEquals("LOGIN_SUCCESS", audit.getEventType());
        assertTrue(audit.isSuccess());
        assertEquals("Detalle auditoría", audit.getDetails());

        // Constructor con parámetros
        AuditLog paramAudit = new AuditLog("user2", "LOGIN_FAILED", false, "Error");
        assertNotNull(paramAudit.getTimestamp());
        assertEquals("user2", paramAudit.getUsername());
        assertEquals("LOGIN_FAILED", paramAudit.getEventType());
        assertFalse(paramAudit.isSuccess());
        assertEquals("Error", paramAudit.getDetails());
    }

    @Test
    @DisplayName("Verificación completa de DTOs: LoginRequest y AuthResponse")
    void testAuthDtos() {
        LoginRequest req = new LoginRequest();
        req.setUsername("myuser");
        req.setPassword("mypass");

        assertEquals("myuser", req.getUsername());
        assertEquals("mypass", req.getPassword());

        AuthResponse resp = new AuthResponse();
        resp.setToken("tok123");
        resp.setRole("ADMIN");
        resp.setName("Admin Name");

        assertEquals("tok123", resp.getToken());
        assertEquals("ADMIN", resp.getRole());
        assertEquals("Admin Name", resp.getName());
    }

    @Test
    @DisplayName("Verificación exhaustiva de RoleEntity: constructores, getters, setters, equals y hashCode")
    void testRoleEntityContract() {
        RoleEntity role1 = new RoleEntity();
        role1.setId(1L);
        role1.setName("ROLE_ADMIN");
        role1.setDescription("Administrador del sistema");
        role1.setActive(true);
        role1.setProtected(true);

        PermissionEntity p1 = new PermissionEntity(10L, "P_KEY", "Permiso 1", "MOD");
        Set<PermissionEntity> perms = new HashSet<>();
        perms.add(p1);
        role1.setPermissions(perms);

        assertEquals(1L, role1.getId());
        assertEquals("ROLE_ADMIN", role1.getName());
        assertEquals("Administrador del sistema", role1.getDescription());
        assertTrue(role1.isActive());
        assertTrue(role1.isProtected());
        assertEquals(1, role1.getPermissions().size());

        RoleEntity roleParam = new RoleEntity("ROLE_DOCTOR", "Médico", false, false);
        assertEquals("ROLE_DOCTOR", roleParam.getName());
        assertEquals("Médico", roleParam.getDescription());
        assertFalse(roleParam.isActive());
        assertFalse(roleParam.isProtected());

        // equals & hashCode branches
        // 1. this == o
        assertTrue(role1.equals(role1));

        // 2. o == null
        assertFalse(role1.equals(null));

        // 3. getClass() != o.getClass()
        assertFalse(role1.equals("Not a RoleEntity"));

        // 4. Same id
        RoleEntity roleSameId = new RoleEntity();
        roleSameId.setId(1L);
        roleSameId.setName("DIFFERENT_NAME");
        assertTrue(role1.equals(roleSameId));

        // 5. Different id, same name -> false because both have distinct IDs
        RoleEntity roleSameName = new RoleEntity();
        roleSameName.setId(2L);
        roleSameName.setName("ROLE_ADMIN");
        assertFalse(role1.equals(roleSameName));

        // 6. One id null, same name -> true
        RoleEntity roleNullIdSameName = new RoleEntity();
        roleNullIdSameName.setName("ROLE_ADMIN");
        assertTrue(role1.equals(roleNullIdSameName));

        // 7. Different id, different name
        RoleEntity roleDifferent = new RoleEntity();
        roleDifferent.setId(3L);
        roleDifferent.setName("ROLE_OTHER");
        assertFalse(role1.equals(roleDifferent));

        // 8. Both id null, same name
        RoleEntity nullId1 = new RoleEntity();
        nullId1.setName("ROLE_X");
        RoleEntity nullId2 = new RoleEntity();
        nullId2.setName("ROLE_X");
        assertTrue(nullId1.equals(nullId2));

        // 9. Both id null, different name
        RoleEntity nullId3 = new RoleEntity();
        nullId3.setName("ROLE_Y");
        assertFalse(nullId1.equals(nullId3));

        // 10. One id null, different name
        assertFalse(role1.equals(nullId3));

        // hashCode
        assertNotEquals(0, role1.hashCode());
        RoleEntity emptyRole = new RoleEntity();
        assertEquals(31, emptyRole.hashCode());
    }

    @Test
    @DisplayName("Verificación exhaustiva de PermissionEntity: constructores, getters, setters, equals y hashCode")
    void testPermissionEntityContract() {
        PermissionEntity p1 = new PermissionEntity();
        p1.setId(1L);
        p1.setKey("ROLES_READ");
        p1.setName("Lectura de roles");
        p1.setModule("SISTEMA");

        assertEquals(1L, p1.getId());
        assertEquals("ROLES_READ", p1.getKey());
        assertEquals("Lectura de roles", p1.getName());
        assertEquals("SISTEMA", p1.getModule());

        PermissionEntity pParam = new PermissionEntity(2L, "ROLES_WRITE", "Escritura de roles", "SISTEMA");
        assertEquals(2L, pParam.getId());
        assertEquals("ROLES_WRITE", pParam.getKey());

        // equals & hashCode branches
        // 1. this == o
        assertTrue(p1.equals(p1));

        // 2. o == null
        assertFalse(p1.equals(null));

        // 3. getClass() != o.getClass()
        assertFalse(p1.equals(new Object()));

        // 4. Same id
        PermissionEntity pSameId = new PermissionEntity(1L, "OTHER_KEY", "Otro", "MOD");
        assertTrue(p1.equals(pSameId));

        // 5. Different id, same key -> false because both have distinct IDs
        PermissionEntity pSameKey = new PermissionEntity(99L, "ROLES_READ", "Otro", "MOD");
        assertFalse(p1.equals(pSameKey));

        // 6. One id null, same key -> true
        PermissionEntity pNullIdSameKey = new PermissionEntity(null, "ROLES_READ", "Otro", "MOD");
        assertTrue(p1.equals(pNullIdSameKey));

        // 7. Different id, different key
        PermissionEntity pDiff = new PermissionEntity(99L, "OTHER_KEY", "Otro", "MOD");
        assertFalse(p1.equals(pDiff));

        // 8. Both id null, same key
        PermissionEntity nullId1 = new PermissionEntity();
        nullId1.setKey("KEY_A");
        PermissionEntity nullId2 = new PermissionEntity();
        nullId2.setKey("KEY_A");
        assertTrue(nullId1.equals(nullId2));

        // 9. Both id null, different key
        PermissionEntity nullId3 = new PermissionEntity();
        nullId3.setKey("KEY_B");
        assertFalse(nullId1.equals(nullId3));

        // 10. One id null, different key
        assertFalse(p1.equals(nullId3));

        // hashCode
        assertNotEquals(0, p1.hashCode());
        PermissionEntity emptyPerm = new PermissionEntity();
        assertEquals(31, emptyPerm.hashCode());
    }

    @Test
    @DisplayName("Verificación de constructores y ramas condicionales de los DTOs de RBAC")
    void testRbacDtosCoverage() {
        // RoleCreateRequestDTO
        RoleCreateRequestDTO create1 = new RoleCreateRequestDTO();
        create1.setName("ROLE_TEST");
        create1.setDescription("Desc test");
        create1.setPermissionIds(List.of(1L));
        assertEquals("ROLE_TEST", create1.getName());
        assertEquals("Desc test", create1.getDescription());
        assertEquals(1, create1.getPermissionIds().size());

        // Fallback null branch
        RoleCreateRequestDTO createNullList = new RoleCreateRequestDTO("ROLE_NULL", "Desc", null);
        assertNotNull(createNullList.getPermissionIds());
        assertTrue(createNullList.getPermissionIds().isEmpty());

        // RoleUpdateRequestDTO
        RoleUpdateRequestDTO update1 = new RoleUpdateRequestDTO();
        update1.setDescription("Nueva desc");
        update1.setActive(true);
        update1.setPermissionIds(List.of(2L));
        assertEquals("Nueva desc", update1.getDescription());
        assertTrue(update1.getActive());
        assertEquals(1, update1.getPermissionIds().size());

        // Fallback null branch
        RoleUpdateRequestDTO updateNullList = new RoleUpdateRequestDTO("Desc", false, null);
        assertNotNull(updateNullList.getPermissionIds());
        assertTrue(updateNullList.getPermissionIds().isEmpty());

        // RoleResponseDTO
        RoleResponseDTO resp1 = new RoleResponseDTO();
        resp1.setId(10L);
        resp1.setName("ROLE_RESP");
        resp1.setDescription("Desc");
        resp1.setActive(true);
        resp1.setProtected(false);
        resp1.setPermissions(List.of(new PermissionResponseDTO(1L, "KEY", "Name", "Mod")));

        assertEquals(10L, resp1.getId());
        assertEquals("ROLE_RESP", resp1.getName());
        assertEquals("Desc", resp1.getDescription());
        assertTrue(resp1.isActive());
        assertFalse(resp1.isProtected());
        assertEquals(1, resp1.getPermissions().size());

        // Fallback null branch
        RoleResponseDTO respNullList = new RoleResponseDTO(1L, "R", "D", true, false, null);
        assertNotNull(respNullList.getPermissions());
        assertTrue(respNullList.getPermissions().isEmpty());

        // PermissionResponseDTO
        PermissionResponseDTO permDto = new PermissionResponseDTO();
        permDto.setId(5L);
        permDto.setKey("PERM_KEY");
        permDto.setName("Perm Name");
        permDto.setModule("MOD");
        assertEquals(5L, permDto.getId());
        assertEquals("PERM_KEY", permDto.getKey());
        assertEquals("Perm Name", permDto.getName());
        assertEquals("MOD", permDto.getModule());

        // AssignRoleRequestDTO
        AssignRoleRequestDTO assignDto = new AssignRoleRequestDTO();
        assignDto.setRoleId(8L);
        assertEquals(8L, assignDto.getRoleId());
        AssignRoleRequestDTO assignParam = new AssignRoleRequestDTO(9L);
        assertEquals(9L, assignParam.getRoleId());

        // UserResponseDTO
        UserResponseDTO userDto = new UserResponseDTO();
        userDto.setId(20L);
        userDto.setUsername("jdoe");
        userDto.setEmail("jdoe@hospital.es");
        userDto.setActive(true);
        userDto.setRoleId(3L);
        userDto.setRoleName("ROLE_MEDICO");
        assertEquals(20L, userDto.getId());
        assertEquals("jdoe", userDto.getUsername());
        assertEquals("jdoe@hospital.es", userDto.getEmail());
        assertTrue(userDto.isActive());
        assertEquals(3L, userDto.getRoleId());
        assertEquals("ROLE_MEDICO", userDto.getRoleName());
    }

    @Test
    @DisplayName("Verificación completa de getters, setters y constructores de Procedure")
    void testProcedureEntity() {
        Procedure procedure = new Procedure();

        // Setters
        procedure.setId(1L);
        procedure.setName("Tórax");
        procedure.setType("Radiografía convencional");
        procedure.setEstimatedDuration(15);
        procedure.setPriorPreparation("No requiere preparación previa.");
        procedure.setRequiresContrast(false);
        procedure.setRequiresConsent(true);
        procedure.setActive(false);

        // Getters
        assertEquals(1L, procedure.getId());
        assertEquals("Tórax", procedure.getName());
        assertEquals("Radiografía convencional", procedure.getType());
        assertEquals(15, procedure.getEstimatedDuration());
        assertEquals("No requiere preparación previa.", procedure.getPriorPreparation());
        assertFalse(procedure.isRequiresContrast());
        assertTrue(procedure.isRequiresConsent());
        assertFalse(procedure.isActive());

        // Constructor con parámetros
        Procedure paramProcedure = new Procedure(
                "Abdominal",
                "Ecografía",
                30,
                "Puede requerir ayuno previo.",
                true,
                true
        );

        assertEquals("Abdominal", paramProcedure.getName());
        assertEquals("Ecografía", paramProcedure.getType());
        assertEquals(30, paramProcedure.getEstimatedDuration());
        assertEquals("Puede requerir ayuno previo.", paramProcedure.getPriorPreparation());
        assertTrue(paramProcedure.isRequiresContrast());
        assertTrue(paramProcedure.isRequiresConsent());

        // El constructor establece active = true por defecto
        assertTrue(paramProcedure.isActive());
    }

    @Test
    @DisplayName("Verificación de constructores, getters y setters de Procedure DTOs")
    void testProcedureDtos() {
        // ProcedureRequest: constructor vacío y setters
        ProcedureRequest request = new ProcedureRequest();

        assertTrue(request.isActive()); // Valor por defecto

        request.setName("Tórax");
        request.setType("Radiografía convencional");
        request.setEstimatedDuration(15);
        request.setPriorPreparation("No requiere preparación previa.");
        request.setRequiresContrast(false);
        request.setRequiresConsent(true);
        request.setActive(false);

        assertEquals("Tórax", request.getName());
        assertEquals("Radiografía convencional", request.getType());
        assertEquals(15, request.getEstimatedDuration());
        assertEquals("No requiere preparación previa.", request.getPriorPreparation());
        assertFalse(request.isRequiresContrast());
        assertTrue(request.isRequiresConsent());
        assertFalse(request.isActive());

        // ProcedureRequest: constructor con parámetros
        ProcedureRequest parameterRequest = new ProcedureRequest(
                "Abdominal", "Ecografía", 30,
                "Puede requerir ayuno previo.", true, true, true
        );

        assertEquals("Abdominal", parameterRequest.getName());
        assertEquals("Ecografía", parameterRequest.getType());
        assertEquals(30, parameterRequest.getEstimatedDuration());
        assertEquals("Puede requerir ayuno previo.", parameterRequest.getPriorPreparation());
        assertTrue(parameterRequest.isRequiresContrast());
        assertTrue(parameterRequest.isRequiresConsent());
        assertTrue(parameterRequest.isActive());

        // ProcedureResponse: constructor vacío y setters
        ProcedureResponse response = new ProcedureResponse();

        response.setId(1L);
        response.setName("Craneal");
        response.setType("Tomografía computarizada");
        response.setEstimatedDuration(20);
        response.setPriorPreparation("No requiere preparación previa.");
        response.setRequiresContrast(true);
        response.setRequiresConsent(false);
        response.setActive(true);

        assertEquals(1L, response.getId());
        assertEquals("Craneal", response.getName());
        assertEquals("Tomografía computarizada", response.getType());
        assertEquals(20, response.getEstimatedDuration());
        assertEquals("No requiere preparación previa.", response.getPriorPreparation());
        assertTrue(response.isRequiresContrast());
        assertFalse(response.isRequiresConsent());
        assertTrue(response.isActive());

        // ProcedureResponse: constructor con parámetros
        ProcedureResponse parameterResponse = new ProcedureResponse(
                2L, "Articular", "Resonancia magnética", 45,
                "Sin preparación especial.", false, true, false
        );

        assertEquals(2L, parameterResponse.getId());
        assertEquals("Articular", parameterResponse.getName());
        assertEquals("Resonancia magnética", parameterResponse.getType());
        assertEquals(45, parameterResponse.getEstimatedDuration());
        assertEquals("Sin preparación especial.", parameterResponse.getPriorPreparation());
        assertFalse(parameterResponse.isRequiresContrast());
        assertTrue(parameterResponse.isRequiresConsent());
        assertFalse(parameterResponse.isActive());
    }
}
