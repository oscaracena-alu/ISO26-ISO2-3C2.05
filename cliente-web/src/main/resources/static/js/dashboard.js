/**
 * Dashboard Entry Point (cliente-web)
 * Bootstraps the authenticated dashboard view and controller for dashboard.html (MPA).
 */
import { DashboardView } from './views/DashboardView.js';
import { DashboardController } from './controllers/DashboardController.js';

document.addEventListener('DOMContentLoaded', () => {
  const dashboardView = new DashboardView();
  const dashboardController = new DashboardController(dashboardView, {
    loginRoute: 'index.html'
  });
  dashboardController.init();
});
