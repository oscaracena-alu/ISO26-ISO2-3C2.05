/**
 * Application Entry Point (cliente-web)
 * Bootstraps MVC components on DOMContentLoaded.
 */
import { LoginView } from './views/LoginView.js';
import { LoginController } from './controllers/LoginController.js';

document.addEventListener('DOMContentLoaded', () => {
  const loginView = new LoginView();
  const loginController = new LoginController(loginView);
  loginController.init();
});
