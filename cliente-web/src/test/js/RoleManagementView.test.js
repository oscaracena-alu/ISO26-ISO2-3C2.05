/**
 * Unit Tests for RoleManagementView and DOM/CSS Integrity
 * Ensures modal visibility lifecycle, HTML structure, and CSS hidden-override prevention.
 * Zero external dependencies.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { RoleManagementView } from '../../main/resources/static/js/views/RoleManagementView.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

describe('RoleManagementView y Verificación de Integridad DOM/CSS (DRY & Theme D-029)', () => {
  const staticDir = path.resolve(__dirname, '../../main/resources/static');
  const rolesHtmlPath = path.join(staticDir, 'roles.html');
  const dashboardHtmlPath = path.join(staticDir, 'dashboard.html');
  const themeCssPath = path.join(staticDir, 'css/theme.css');
  const dashboardCssPath = path.join(staticDir, 'css/dashboard.css');
  const rolesCssPath = path.join(staticDir, 'css/roles.css');

  it('DRY Enforcement (D-029): theme.css debe ser la única fuente de verdad para tokens de diseño (:root)', () => {
    assert.ok(fs.existsSync(themeCssPath), 'theme.css debe existir en static/css/');
    const themeContent = fs.readFileSync(themeCssPath, 'utf8');
    assert.match(themeContent, /:root\s*\{/, 'theme.css debe definir el bloque :root con las variables globales');

    const dashboardCssContent = fs.readFileSync(dashboardCssPath, 'utf8');
    assert.doesNotMatch(
      dashboardCssContent,
      /:root\s*\{/,
      'dashboard.css NO debe declarar :root (debe heredar de theme.css para cumplir DRY)'
    );

    const rolesCssContent = fs.readFileSync(rolesCssPath, 'utf8');
    assert.doesNotMatch(
      rolesCssContent,
      /:root\s*\{/,
      'roles.css NO debe declarar :root (debe heredar de theme.css para cumplir DRY)'
    );
  });

  it('DRY Enforcement (D-029): Todas las páginas HTML deben cargar theme.css como base común', () => {
    const rolesHtml = fs.readFileSync(rolesHtmlPath, 'utf8');
    assert.match(
      rolesHtml,
      /<link[^>]*href=["']css\/theme\.css["']/,
      'roles.html debe enlazar obligatoriamente css/theme.css'
    );

    const dashboardHtml = fs.readFileSync(dashboardHtmlPath, 'utf8');
    assert.match(
      dashboardHtml,
      /<link[^>]*href=["']css\/theme\.css["']/,
      'dashboard.html debe enlazar obligatoriamente css/theme.css'
    );
  });

  it('Verificación CSS: La regla [hidden] debe tener "display: none !important" en theme.css y roles.css', () => {
    const themeContent = fs.readFileSync(themeCssPath, 'utf8');
    assert.match(
      themeContent,
      /\[hidden\]\s*\{[^}]*display:\s*none\s*!important/i,
      'theme.css debe incluir [hidden] { display: none !important; } como regla base'
    );

    const rolesContent = fs.readFileSync(rolesCssPath, 'utf8');
    assert.match(
      rolesContent,
      /\.modal-backdrop[^{]*\{[\s\S]*?&\[hidden\]\s*\{[^}]*display:\s*none\s*!important/i,
      '.modal-backdrop debe forzar display: none !important cuando tiene [hidden]'
    );
  });

  it('Verificación HTML: Los modales de formulario y confirmación de borrado deben nacer con el atributo "hidden"', () => {
    const htmlContent = fs.readFileSync(rolesHtmlPath, 'utf8');

    // Modal de edición / alta
    assert.match(
      htmlContent,
      /<div[^>]*id="role-modal"[^>]*\bhidden\b/,
      'El modal #role-modal debe tener el atributo "hidden" por defecto en roles.html'
    );

    // Modal de borrado
    assert.match(
      htmlContent,
      /<div[^>]*id="delete-modal"[^>]*\bhidden\b/,
      'El modal #delete-modal debe tener el atributo "hidden" por defecto en roles.html'
    );

    // Tabla de roles inicialmente oculta mientras carga
    assert.match(
      htmlContent,
      /<section[^>]*id="roles-table-section"[^>]*\bhidden\b/,
      'La sección #roles-table-section debe tener el atributo "hidden" por defecto en roles.html'
    );
  });

  it('Estructura de Cabecera y Navegación: La cabecera es homogénea y las migas de pan van bajo ella sin desplazar la marca', () => {
    const rolesHtml = fs.readFileSync(rolesHtmlPath, 'utf8');
    assert.doesNotMatch(
      rolesHtml,
      /<header[^>]*>[\s\S]*?btn-nav-back[\s\S]*?<\/header>/,
      'La cabecera no debe contener botones de navegación que desplacen la marca del hospital'
    );
    assert.match(
      rolesHtml,
      /<nav[^>]*class=["'][^"']*breadcrumbs-nav[^"']*["']/,
      'roles.html debe disponer de navegación por migas de pan (.breadcrumbs-nav)'
    );
  });

  describe('Ciclo de vida de los Modales en RoleManagementView', () => {
    let view;
    let mockRoleModal;
    let mockDeleteModal;

    beforeEach(() => {
      mockRoleModal = { hidden: true };
      mockDeleteModal = { hidden: true };

      view = new RoleManagementView();
      view.roleModal = mockRoleModal;
      view.deleteModal = mockDeleteModal;
      view.inputRoleId = { value: '' };
      view.inputRoleName = { value: '', disabled: false, focus: () => {}, classList: { remove: () => {}, add: () => {} } };
      view.inputRoleDesc = { value: '', focus: () => {}, classList: { remove: () => {}, add: () => {} } };
      view.inputRoleActive = { checked: true };
      view.modalTitle = { textContent: '' };
      view.btnSubmitRoleLabel = { textContent: '' };
      view.permissionsCatalog = { querySelectorAll: () => [] };
      view.deleteRoleName = { textContent: '' };
      view.btnCancelDelete = { focus: () => {} };
    });

    it('openRoleModal({ isEdit: false }) pone hidden = false en #role-modal y mantiene #delete-modal oculto', () => {
      view.openRoleModal({ isEdit: false });

      assert.strictEqual(mockRoleModal.hidden, false, '#role-modal debe quedar visible al abrirlo');
      assert.strictEqual(mockDeleteModal.hidden, true, '#delete-modal debe permanecer oculto');
    });

    it('closeRoleModal() vuelve a poner hidden = true en #role-modal', () => {
      view.openRoleModal({ isEdit: false });
      assert.strictEqual(mockRoleModal.hidden, false);

      view.closeRoleModal();
      assert.strictEqual(mockRoleModal.hidden, true, '#role-modal debe quedar oculto al cerrarlo');
    });

    it('openDeleteModal() pone hidden = false en #delete-modal y mantiene #role-modal oculto', () => {
      view.openDeleteModal({ id: 1, name: 'ROLE_TEST' }, () => {});

      assert.strictEqual(mockDeleteModal.hidden, false, '#delete-modal debe quedar visible');
      assert.strictEqual(mockRoleModal.hidden, true, '#role-modal debe permanecer oculto');
    });

    it('closeDeleteModal() vuelve a poner hidden = true en #delete-modal', () => {
      view.openDeleteModal({ id: 1, name: 'ROLE_TEST' }, () => {});
      assert.strictEqual(mockDeleteModal.hidden, false);

      view.closeDeleteModal();
      assert.strictEqual(mockDeleteModal.hidden, true, '#delete-modal debe quedar oculto al cerrarlo');
    });
  });

  describe('Gestión de Estados Loading, Empty y Table en RoleManagementView', () => {
    let view;
    let mockLoading;
    let mockEmpty;
    let mockTable;

    beforeEach(() => {
      mockLoading = { hidden: false };
      mockEmpty = { hidden: true };
      mockTable = { hidden: true };

      view = new RoleManagementView();
      view.loadingElem = mockLoading;
      view.emptyElem = mockEmpty;
      view.tableSection = mockTable;
    });

    it('setEmpty(true) muestra el estado vacío y oculta la tarjeta de la tabla', () => {
      view.setEmpty(true);
      assert.strictEqual(mockEmpty.hidden, false, '#roles-empty debe ser visible');
      assert.strictEqual(mockTable.hidden, true, '#roles-table-section debe estar oculto');
    });

    it('setEmpty(false) oculta el estado vacío y muestra la tarjeta de la tabla', () => {
      view.setEmpty(false);
      assert.strictEqual(mockEmpty.hidden, true, '#roles-empty debe estar oculto');
      assert.strictEqual(mockTable.hidden, false, '#roles-table-section debe ser visible');
    });

    it('setLoading(false) tras setEmpty(true) no debe reactivar la tabla (evita dos cards simultáneas)', () => {
      // 1. Inicia carga
      view.setLoading(true);
      assert.strictEqual(mockLoading.hidden, false);
      assert.strictEqual(mockTable.hidden, true);
      assert.strictEqual(mockEmpty.hidden, true);

      // 2. No se encuentran datos
      view.setEmpty(true);
      assert.strictEqual(mockEmpty.hidden, false);
      assert.strictEqual(mockTable.hidden, true);

      // 3. Finaliza carga
      view.setLoading(false);
      assert.strictEqual(mockLoading.hidden, true);
      assert.strictEqual(mockEmpty.hidden, false, 'El estado vacío debe seguir visible');
      assert.strictEqual(mockTable.hidden, true, 'La tarjeta de tabla debe permanecer oculta');
    });
  });
});
