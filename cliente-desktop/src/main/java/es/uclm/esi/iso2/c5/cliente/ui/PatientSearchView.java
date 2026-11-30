package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;

import java.util.List;
import java.util.function.Consumer;

/**
 * Contrato pasivo (Humble View, D-030) de la vista de búsqueda y consulta de pacientes (CU-ADM-10).
 */
public interface PatientSearchView {

    void setPatients(List<PatientSummaryModel> patients);

    void showPatientDetails(PatientDetailModel patient);

    void setLoading(boolean loading);

    void clearFilters();

    void showInfoMessage(String message);

    void showWarningMessage(String message);

    void showErrorMessage(String message);

    void navigateToLogin();

    boolean isViewActive();

    void bindEvents(
            Consumer<PatientSearchCriteria> onSearch,
            Consumer<Long> onViewDetail,
            Runnable onClearFilters);
}
