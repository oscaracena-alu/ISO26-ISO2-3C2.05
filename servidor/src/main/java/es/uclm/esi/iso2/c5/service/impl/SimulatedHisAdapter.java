package es.uclm.esi.iso2.c5.service.impl;

import es.uclm.esi.iso2.c5.service.IHisAdapter;
import org.springframework.stereotype.Component;

/**
 * Implementación simulada del adaptador HIS para entornos de desarrollo y pruebas (D-013).
 */
@Component
public class SimulatedHisAdapter implements IHisAdapter {

    @Override
    public void queryCensus(String dni, String sip, String name) {
        // Simulación determinista de consulta al censo externo HIS sin bloqueo de red.
    }
}
