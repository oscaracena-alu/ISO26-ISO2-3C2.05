/**
 * Procedures Catalog Entry Point (cliente-web)
 * Bootstraps the catalog view and controller for procedures.html (MPA, D-024).
 */
import { ProcedureCatalogView } from './views/ProcedureCatalogView.js';
import { ProcedureCatalogController } from './controllers/ProcedureCatalogController.js';

document.addEventListener('DOMContentLoaded', () => {
  const catalogView = new ProcedureCatalogView();
  const catalogController = new ProcedureCatalogController(catalogView, {
    loginRoute: 'index.html'
  });
  catalogController.init();
});
