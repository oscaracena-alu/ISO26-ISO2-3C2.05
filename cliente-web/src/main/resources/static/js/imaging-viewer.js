/**
 * Imaging Viewer Entry Point (cliente-web) - CU-MED-07
 * Bootstraps the DICOM reports and images consultation view and controller for
 * imaging-viewer.html (MPA, D-024).
 */
import { ImagingViewerView } from './views/ImagingViewerView.js';
import { ImagingViewerController } from './controllers/ImagingViewerController.js';

document.addEventListener('DOMContentLoaded', () => {
  const view = new ImagingViewerView();
  const controller = new ImagingViewerController(view, {
    loginRoute: 'index.html'
  });
  controller.init();
});
