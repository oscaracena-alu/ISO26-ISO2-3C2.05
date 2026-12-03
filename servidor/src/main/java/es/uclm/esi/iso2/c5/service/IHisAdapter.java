package es.uclm.esi.iso2.c5.service;

/**
 * Contrato de integración con el sistema hospitalario externo de Admisión / HIS (D-013, RES-12).
 */
public interface IHisAdapter {

    /**
     * Consulta o sincroniza criterios de búsqueda frente al censo hospitalario externo.
     *
     * @param dni  DNI normalizado (puede ser null)
     * @param sip  SIP normalizado (puede ser null)
     * @param name Nombre o apellidos normalizados (puede ser null)
     */
    void queryCensus(String dni, String sip, String name);
}
