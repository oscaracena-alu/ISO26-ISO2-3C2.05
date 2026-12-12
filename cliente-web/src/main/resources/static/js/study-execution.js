/**
 * Study Execution Entry Point (cliente-web) - CU-MED-05
 * Bootstraps the study execution form view and controller for
 * study-execution.html (MPA, D-024).
 */
import { StudyExecutionView } from './views/StudyExecutionView.js';
import { StudyExecutionController } from './controllers/StudyExecutionController.js';

document.addEventListener('DOMContentLoaded', () => {
  const view = new StudyExecutionView();
  const controller = new StudyExecutionController(view, {
    loginRoute: 'index.html'
  });
  controller.init();
});
