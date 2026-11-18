/**
 * Test Types Catalog Entry Point (cliente-web)
 * Bootstraps the catalog view and controller for test-types.html (MPA, D-024).
 */
import { TestTypeCatalogView } from './views/TestTypeCatalogView.js';
import { TestTypeCatalogController } from './controllers/TestTypeCatalogController.js';

document.addEventListener('DOMContentLoaded', () => {
  const catalogView = new TestTypeCatalogView();
  const catalogController = new TestTypeCatalogController(catalogView, {
    loginRoute: 'index.html'
  });
  catalogController.init();
});
