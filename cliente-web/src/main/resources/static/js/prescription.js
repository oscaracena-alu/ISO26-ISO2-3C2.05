/**
 * Prescription Entry Point (cliente-web) - CU-MED-01
 * Bootstraps the prescription form view and controller for
 * prescription-create.html (MPA, D-024).
 */
import { PrescriptionView } from './views/PrescriptionView.js';
import { PrescriptionController } from './controllers/PrescriptionController.js';

document.addEventListener('DOMContentLoaded', () => {
  const prescriptionView = new PrescriptionView();
  const prescriptionController = new PrescriptionController(prescriptionView, {
    loginRoute: 'index.html',
    dashboardRoute: 'dashboard.html'
  });
  prescriptionController.init();
});
