/**
 * Patients Entry Point (cliente-web) - CU-ADM-01 + CU-ADM-10
 * Bootstraps patient registration and patient search/consultation for patients.html (MPA).
 */
import { PatientView } from './views/PatientView.js';
import { PatientController } from './controllers/PatientController.js';
import { PatientSearchView } from './views/PatientSearchView.js';
import { PatientSearchController } from './controllers/PatientSearchController.js';

document.addEventListener('DOMContentLoaded', () => {
  const searchView = new PatientSearchView();
  const searchController = new PatientSearchController(searchView);
  searchController.init();

  const patientView = new PatientView();
  const patientController = new PatientController(patientView, {
    loginRoute: 'index.html',
    onSuccess: async (createdPatient) => {
      patientView.closeDialog();
      searchView.clearFilters();
      searchView.setDniFilter(createdPatient.dni);
      await searchController.handleSearch(searchView.getFilterValues());
      searchView.showSuccessMessage(
        `Paciente con DNI ${createdPatient.dni} registrado correctamente.`
      );
    }
  });
  patientController.init();
});
