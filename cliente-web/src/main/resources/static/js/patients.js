
/**
 * Patients Entry Point (cliente-web)
 * Bootstraps the patient registration view and controller for patients.html (MPA).
 */
import { PatientView } from './views/PatientView.js';
import { PatientController } from './controllers/PatientController.js';

document.addEventListener('DOMContentLoaded', () => {
  const patientView = new PatientView();
  const patientController = new PatientController(patientView, {
    loginRoute: 'index.html'
  });
  patientController.init();
});
