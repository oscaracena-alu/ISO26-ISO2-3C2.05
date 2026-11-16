package es.uclm.esi.iso2.c5.controller;

import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PermissionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IRoleService roleService;

    @InjectMocks
    private PermissionController permissionController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(permissionController).build();
    }

    @Test
    @DisplayName("GET /api/v1/permissions debe retornar lista completa con HTTP 200 OK")
    void shouldReturnAllPermissions() throws Exception {
        PermissionResponseDTO p1 = new PermissionResponseDTO(1L, "ROLES_GESTION", "Gestión de roles", "SISTEMA");
        PermissionResponseDTO p2 = new PermissionResponseDTO(2L, "PARAM_CONFIG", "Configuración global", "SISTEMA");

        when(roleService.getAllPermissions()).thenReturn(List.of(p1, p2));

        mockMvc.perform(get("/api/v1/permissions"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].key", is("ROLES_GESTION")))
                .andExpect(jsonPath("$[1].key", is("PARAM_CONFIG")));
    }
}
