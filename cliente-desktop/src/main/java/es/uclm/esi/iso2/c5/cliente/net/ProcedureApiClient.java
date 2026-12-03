package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;

import java.util.List;

/**
 * Contrato del cliente HTTP para el catálogo de tipos de prueba (CU-SYS-02).
 *
 * <p>La baja lógica se realiza con {@link #updateProcedure(Long,
 * ProcedureUpdateRequest, String)} y {@code active=false}, tal y como recoge
 * D-035, para no destruir el histórico asistencial.</p>
 */
public interface ProcedureApiClient {

    /**
     * Recupera el catálogo aplicando los filtros que admite el servidor.
     *
     * @param filter criterios de búsqueda; nunca {@code null}
     * @param token  token JWT Bearer del usuario autenticado
     * @return lista de tipos de prueba
     * @throws ProcedureApiException si la llamada falla
     */
    List<ProcedureModel> listProcedures(ProcedureFilter filter, String token) throws ProcedureApiException;

    /**
     * Crea un tipo de prueba ({@code POST /api/v1/procedures}).
     */
    ProcedureModel createProcedure(ProcedureCreateRequest request, String token) throws ProcedureApiException;

    /**
     * Actualiza un tipo de prueba ({@code PUT /api/v1/procedures/{id}}).
     */
    ProcedureModel updateProcedure(Long id, ProcedureUpdateRequest request, String token) throws ProcedureApiException;
}
