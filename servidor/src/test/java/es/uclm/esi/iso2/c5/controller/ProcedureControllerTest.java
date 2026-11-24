
package es.uclm.esi.iso2.c5.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.dto.ProcedureRequest;
import es.uclm.esi.iso2.c5.dto.ProcedureResponse;
import es.uclm.esi.iso2.c5.service.IProcedureService;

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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProcedureControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private IProcedureService procedureService;

    @InjectMocks
    private ProcedureController procedureController;

    private ProcedureRequest request;
    private ProcedureResponse response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(procedureController).build();

        request = new ProcedureRequest(
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false,
                true
        );

        response = new ProcedureResponse(
                1L,
                "Tórax",
                "Radiografía convencional",
                15,
                "No requiere preparación previa.",
                false,
                false,
                true
        );
    }

    // CREATE

    @Test
    @DisplayName("POST /api/v1/procedures debe crear un procedimiento y retornar 200 OK")
    void shouldCreateProcedure() throws Exception {
        when(procedureService.createProcedure(any(ProcedureRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/procedures")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Tórax")))
                .andExpect(jsonPath("$.type", is("Radiografía convencional")))
                .andExpect(jsonPath("$.estimatedDuration", is(15)))
                .andExpect(jsonPath("$.active", is(true)));

        verify(procedureService).createProcedure(any(ProcedureRequest.class));
    }

    // READ

    @Test
    @DisplayName("GET /api/v1/procedures debe retornar todos los procedimientos")
    void shouldReturnAllProcedures() throws Exception {
        when(procedureService.getAllProcedures()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/procedures"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Tórax")))
                .andExpect(jsonPath("$[0].type", is("Radiografía convencional")));

        verify(procedureService).getAllProcedures();
    }

    @Test
    @DisplayName("GET /api/v1/procedures/{id} debe retornar un procedimiento por ID")
    void shouldReturnProcedureById() throws Exception {
        when(procedureService.getProcedureById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/v1/procedures/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Tórax")))
                .andExpect(jsonPath("$.type", is("Radiografía convencional")));

        verify(procedureService).getProcedureById(1L);
    }

    @Test
    @DisplayName("GET /api/v1/procedures/status/{active} debe filtrar por estado")
    void shouldReturnProceduresByStatus() throws Exception {
        when(procedureService.getProceduresByStatus(true))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/procedures/status/true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].active", is(true)));

        verify(procedureService).getProceduresByStatus(true);
    }

    @Test
    @DisplayName("GET /api/v1/procedures/search debe buscar por nombre")
    void shouldSearchProceduresByName() throws Exception {
        when(procedureService.searchProceduresByName("Tórax"))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/procedures/search")
                .param("name", "Tórax"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Tórax")));

        verify(procedureService).searchProceduresByName("Tórax");
    }

    // UPDATE

    @Test
    @DisplayName("PUT /api/v1/procedures/{id} debe actualizar un procedimiento")
    void shouldUpdateProcedure() throws Exception {
        when(procedureService.updateProcedure(eq(1L), any(ProcedureRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/procedures/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Tórax")))
                .andExpect(jsonPath("$.type", is("Radiografía convencional")));

        verify(procedureService).updateProcedure(eq(1L), any(ProcedureRequest.class));
    }

    // DELETE

    @Test
    @DisplayName("DELETE /api/v1/procedures/{id} debe eliminar un procedimiento y retornar 204")
    void shouldDeleteProcedure() throws Exception {
        doNothing().when(procedureService).deleteProcedure(1L);

        mockMvc.perform(delete("/api/v1/procedures/1"))
                .andExpect(status().isNoContent());

        verify(procedureService).deleteProcedure(1L);
    }
}
