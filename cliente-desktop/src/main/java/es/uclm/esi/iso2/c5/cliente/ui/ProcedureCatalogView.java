package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Interfaz Humble View para el catálogo de tipos de prueba (CU-SYS-02).
 *
 * <p>Desacopla el controlador de Swing para poder probar la carga, el alta, la
 * edición, la baja lógica y el control de errores sin abrir ventanas.</p>
 */
public interface ProcedureCatalogView {

    void render();

    void displayProcedures(List<ProcedureModel> procedures);

    void setAvailableModalities(List<String> modalities);

    void setReadOnly(boolean readOnly);

    void setLoading(boolean loading);

    void showSuccessMessage(String message);

    void showErrorMessage(String message);

    void showWarningMessage(String message);

    void promptDeactivateConfirmation(ProcedureModel procedure, Runnable onConfirm);

    void openCreateProcedureDialog(List<String> modalities);

    void openEditProcedureDialog(ProcedureModel procedure, List<String> modalities);

    void closeProcedureDialog();

    // Eventos emitidos hacia el controlador
    void onRefreshRequested(Runnable handler);

    void onCreateRequested(Runnable handler);

    void onEditRequested(Consumer<ProcedureModel> handler);

    void onDeactivateRequested(Consumer<ProcedureModel> handler);

    void onFilterChanged(Consumer<ProcedureFilter> handler);

    void onSaveNewProcedure(Consumer<ProcedureCreateRequest> handler);

    void onSaveUpdatedProcedure(BiConsumer<Long, ProcedureUpdateRequest> handler);
}
