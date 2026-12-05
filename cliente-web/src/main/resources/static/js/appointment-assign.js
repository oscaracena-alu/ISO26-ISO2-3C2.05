/**
 * Appointment Assignment Entry Point (cliente-web) - CU-ADM-04
 * Bootstraps the appointment assignment view and controller for
 * appointment-assign.html (MPA, D-024).
 */
import { AppointmentAssignView } from './views/AppointmentAssignView.js';
import { AppointmentAssignController } from './controllers/AppointmentAssignController.js';

document.addEventListener('DOMContentLoaded', () => {
  const appointmentView = new AppointmentAssignView();
  const appointmentController = new AppointmentAssignController(appointmentView, {
    loginRoute: 'index.html',
    dashboardRoute: 'dashboard.html'
  });
  appointmentController.init();
});
