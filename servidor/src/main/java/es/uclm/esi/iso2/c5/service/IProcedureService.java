package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.ProcedureRequest;
import es.uclm.esi.iso2.c5.dto.ProcedureResponse;

import java.util.List;

public interface IProcedureService {

    ProcedureResponse createProcedure(ProcedureRequest request);

    void deleteProcedure(Long id);

    ProcedureResponse updateProcedure(Long id, ProcedureRequest request);

    List<ProcedureResponse> getAllProcedures();

    List<ProcedureResponse> getProceduresByStatus(boolean active);

    List<ProcedureResponse> searchProceduresByName(String name);

    ProcedureResponse getProcedureById(Long id);
}