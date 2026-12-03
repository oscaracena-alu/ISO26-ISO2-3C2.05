/**
 * Application Entry Point (cliente-web - Login)
 * Bootstraps the Login MVC components for index.html (MPA).
 */
import { LoginView } from './views/LoginView.js';
import { LoginController } from './controllers/LoginController.js';

document.addEventListener('DOMContentLoaded', () => {
  // If the user already has an active session, redirect to the dashboard
  if (sessionStorage.getItem('auth_token')) {
    window.location.replace('dashboard.html');
    return;
  }

  const loginView = new LoginView();
  const loginController = new LoginController(loginView, {
    roleRoutes: {
      PATIENT: 'dashboard.html',
      DOCTOR: 'dashboard.html',
      ADMISSION: 'dashboard.html',
      ADMIN: 'dashboard.html'
    }
  });
  loginController.init();
});
