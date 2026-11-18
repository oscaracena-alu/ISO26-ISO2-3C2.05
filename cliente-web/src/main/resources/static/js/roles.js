/**
 * Bootstrap entry point for roles.html
 * Initializes RoleManagementView and RoleManagementController.
 */
import { RoleManagementView } from './views/RoleManagementView.js';
import { RoleManagementController } from './controllers/RoleManagementController.js';

document.addEventListener('DOMContentLoaded', () => {
  const view = new RoleManagementView();
  const controller = new RoleManagementController(view);
  controller.init();
});
