package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.AssignRoleRequestDTO;
import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleUpdateRequestDTO;
import es.uclm.esi.iso2.c5.exception.GlobalExceptionHandler;
import es.uclm.esi.iso2.c5.exception.ProtectedRoleException;
import es.uclm.esi.iso2.c5.exception.ResourceNotFoundException;
import es.uclm.esi.iso2.c5.exception.RoleAlreadyExistsException;
import es.uclm.esi.iso2.c5.exception.RoleInUseException;
import es.uclm.esi.iso2.c5.service.IRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RoleControllerTest {

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @Mock
    private IRoleService roleService;

    @InjectMocks
    private RoleController roleController;

    private RoleResponseDTO adminRoleDTO;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(roleController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        PermissionResponseDTO perm = new PermissionResponseDTO(1L, "ROLES_GESTION", "Gestión de roles", "SISTEMA");
        adminRoleDTO = new RoleResponseDTO(1L, "ROLE_ADMIN", "Administrador total", true, true, List.of(perm));
    }

    @Test
    @DisplayName("GET /api/v1/roles debe devolver lista de roles con HTTP 200 OK")
    void shouldReturnAllRoles() throws Exception {
        when(roleService.getAllRoles(null)).thenReturn(List.of(adminRoleDTO));

        mockMvc.perform(get("/api/v1/roles"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("GET /api/v1/roles/{id} debe devolver rol existente con HTTP 200 OK")
    void shouldReturnRoleById() throws Exception {
        when(roleService.getRoleById(1L)).thenReturn(adminRoleDTO);

        mockMvc.perform(get("/api/v1/roles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("ROLE_ADMIN")));
    }

    @Test
    @DisplayName("GET /api/v1/roles/{id} con ID inexistente debe devolver HTTP 404 Not Found")
    void shouldReturn404WhenRoleNotFound() throws Exception {
        when(roleService.getRoleById(999L)).thenThrow(new ResourceNotFoundException("No se encontró el rol con ID: 999"));

        mockMvc.perform(get("/api/v1/roles/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", is("Not Found")));
    }

    @Test
    @DisplayName("POST /api/v1/roles con datos válidos debe devolver HTTP 201 Created y cabecera Location")
    void shouldCreateRoleSuccessfully() throws Exception {
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_TECNICO", "Personal de sala", List.of(1L));
        RoleResponseDTO createdDTO = new RoleResponseDTO(5L, "ROLE_TECNICO", "Personal de sala", true, false, List.of());

        when(roleService.createRole(any(RoleCreateRequestDTO.class))).thenReturn(createdDTO);

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/roles/5"))
                .andExpect(jsonPath("$.id", is(5)))
                .andExpect(jsonPath("$.name", is("ROLE_TECNICO")));
    }

    @Test
    @DisplayName("POST /api/v1/roles con nombre duplicado debe devolver HTTP 409 Conflict")
    void shouldReturn409WhenRoleAlreadyExists() throws Exception {
        RoleCreateRequestDTO request = new RoleCreateRequestDTO("ROLE_ADMIN", "Duplicado", List.of(1L));
        when(roleService.createRole(any(RoleCreateRequestDTO.class)))
                .thenThrow(new RoleAlreadyExistsException("Ya existe un rol registrado con el nombre: ROLE_ADMIN"));

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("Conflict")));
    }

    @Test
    @DisplayName("POST /api/v1/roles con validación fallida en campos debe devolver HTTP 400 Bad Request")
    void shouldReturn400WhenValidationFails() throws Exception {
        RoleCreateRequestDTO invalidRequest = new RoleCreateRequestDTO("RO", "Desc", List.of()); // nombre corto y permisos vacíos

        mockMvc.perform(post("/api/v1/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.validationErrors").exists());
    }

    @Test
    @DisplayName("PUT /api/v1/roles/{id} debe actualizar y devolver HTTP 200 OK")
    void shouldUpdateRoleSuccessfully() throws Exception {
        RoleUpdateRequestDTO request = new RoleUpdateRequestDTO("Descripción editada", true, List.of(1L));
        RoleResponseDTO updatedDTO = new RoleResponseDTO(1L, "ROLE_ADMIN", "Descripción editada", true, true, List.of());

        when(roleService.updateRole(eq(1L), any(RoleUpdateRequestDTO.class))).thenReturn(updatedDTO);

        mockMvc.perform(put("/api/v1/roles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description", is("Descripción editada")));
    }

    @Test
    @DisplayName("DELETE /api/v1/roles/{id} sobre rol protegido debe devolver HTTP 400 Bad Request")
    void shouldReturn400WhenDeletingProtectedRole() throws Exception {
        doThrow(new ProtectedRoleException("No está permitido eliminar un rol protegido"))
                .when(roleService).deleteRole(1L);

        mockMvc.perform(delete("/api/v1/roles/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Bad Request")));
    }

    @Test
    @DisplayName("DELETE /api/v1/roles/{id} sobre rol en uso debe devolver HTTP 409 Conflict")
    void shouldReturn409WhenDeletingRoleInUse() throws Exception {
        doThrow(new RoleInUseException("No se puede eliminar el rol porque está asignado a usuarios"))
                .when(roleService).deleteRole(2L);

        mockMvc.perform(delete("/api/v1/roles/2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", is("Conflict")));
    }

    @Test
    @DisplayName("DELETE /api/v1/roles/{id} exitoso debe devolver HTTP 204 No Content")
    void shouldReturn204WhenDeletingRoleSuccessfully() throws Exception {
        doNothing().when(roleService).deleteRole(3L);

        mockMvc.perform(delete("/api/v1/roles/3"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("PUT /api/v1/users/{id}/role debe asignar rol y devolver HTTP 200 OK")
    void shouldAssignRoleToUser() throws Exception {
        AssignRoleRequestDTO request = new AssignRoleRequestDTO(2L);
        doNothing().when(roleService).assignRoleToUser(10L, 2L);

        mockMvc.perform(put("/api/v1/users/10/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
