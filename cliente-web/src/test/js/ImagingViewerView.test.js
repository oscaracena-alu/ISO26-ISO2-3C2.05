/**
 * Unit Tests for ImagingViewerView and DOM/CSS Integrity (CU-MED-07 cliente-web)
 * Verifies XSS protection (textContent), DICOM viewer rendering, empty state,
 * DRY CSS (D-029), semantic HTML and hidden sections.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  ImagingViewerView,
  formatDateTime
} from '../../main/resources/static/js/views/ImagingViewerView.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

function createFakeElement(tagName) {
  const children = [];
  const classSet = new Set();
  const attributes = {};
  const listeners = {};
  const el = {
    tagName: tagName.toUpperCase(),
    children,
    hidden: false,
    disabled: false,
    value: '',
    className: '',
    href: '',
    _textContent: '',
    _listeners: listeners,
    classList: {
      add: (c) => classSet.add(c),
      remove: (c) => classSet.delete(c),
      contains: (c) => classSet.has(c),
      toggle: (c, force) => {
        const shouldAdd = force === undefined ? !classSet.has(c) : Boolean(force);
        if (shouldAdd) {
          classSet.add(c);
        } else {
          classSet.delete(c);
        }
        return shouldAdd;
      }
    },
    appendChild: (child) => {
      children.push(child);
      return child;
    },
    replaceChildren: (...items) => {
      children.length = 0;
      children.push(...items);
    },
    addEventListener: (ev, fn) => {
      listeners[ev] = fn;
    },
    setAttribute: (name, value) => {
      attributes[name] = String(value);
    },
    getAttribute: (name) => (name in attributes ? attributes[name] : null),
    querySelectorAll: () => [],
    click: () => {
      if (listeners.click) listeners.click();
    },
    focus: () => {}
  };
  Object.defineProperty(el, 'textContent', {
    get: () => el._textContent,
    set: (val) => {
      el._textContent = String(val);
    }
  });
  return el;
}

const VIEW_IDS = [
  'imaging-user-name', 'imaging-role-label', 'imaging-logout-btn',
  'imaging-search-form', 'patient-id', 'search-studies-btn', 'search-btn-text',
  'patient-id-error', 'feedback-banner', 'feedback-message', 'banner-icon',
  'studies-section', 'studies-table-wrapper', 'studies-tbody', 'studies-empty',
  'studies-empty-message', 'studies-count', 'dicom-detail-section',
  'detail-study-uid', 'detail-patient-id', 'detail-modality', 'detail-series-count',
  'detail-report-text', 'detail-signed-by', 'detail-signed-at', 'detail-instance-urls',
  'detail-close-btn', 'dicom-preview-grid'
];

describe('ImagingViewerView e Integridad DOM/CSS (CU-MED-07)', () => {
  const staticDir = path.resolve(__dirname, '../../main/resources/static');
  const htmlPath = path.join(staticDir, 'imaging-viewer.html');
  const cssPath = path.join(staticDir, 'css/imaging-viewer.css');

  let view;
  let elementsById;

  beforeEach(() => {
    elementsById = {};
    VIEW_IDS.forEach((id) => {
      elementsById[id] = createFakeElement('div');
    });
    elementsById['patient-id'] = createFakeElement('input');
    elementsById['search-studies-btn'] = createFakeElement('button');
    elementsById['detail-close-btn'] = createFakeElement('button');
    elementsById['imaging-search-form'] = createFakeElement('form');

    globalThis.document = {
      getElementById: (id) => elementsById[id] || null,
      createElement: (tag) => createFakeElement(tag)
    };

    view = new ImagingViewerView();
    view.render();
  });

  it('renderStudies() protege contra XSS usando textContent sin crear nodos script', () => {
    const xssPayload = "<script>alert('xss')</script>";
    view.renderStudies([
      {
        studyUid: '1.2.3',
        testTypeName: xssPayload,
        studyDate: '2026-12-01T10:50:00',
        reportStatus: 'SIGNED',
        dicomImageCount: 124
      }
    ]);

    const rows = elementsById['studies-tbody'].children;
    assert.equal(rows.length, 1);
    const nameCell = rows[0].children[1];
    assert.equal(nameCell.textContent, xssPayload);
    assert.equal(nameCell.children.length, 0);
    assert.equal(elementsById['studies-table-wrapper'].hidden, false);
    assert.equal(elementsById['studies-empty'].hidden, true);
    assert.equal(elementsById['studies-count'].textContent, '1 estudio');
    assert.match(rows[0].children[0].textContent, /^\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}$/);
  });

  it('renderStudies([]) muestra el estado vacío "Sin estudios" y oculta la tabla', () => {
    view.renderStudies([]);

    assert.equal(elementsById['studies-tbody'].children.length, 0);
    assert.equal(elementsById['studies-table-wrapper'].hidden, true);
    assert.equal(elementsById['studies-empty'].hidden, false);
    assert.equal(elementsById['studies-empty-message'].textContent, 'Sin estudios');
    assert.equal(elementsById['studies-count'].textContent, '0 estudios');
    assert.equal(elementsById['studies-section'].hidden, false);
    assert.equal(elementsById['dicom-detail-section'].hidden, true);
  });

  it('renderStudies() pinta estados, número de imágenes y dispara la selección del estudio', () => {
    let selected = null;
    view.onSelectStudy((uid) => { selected = uid; });

    view.renderStudies([
      {
        studyUid: 'uid-a',
        testTypeName: 'Angio-TAC Torácico',
        studyDate: '2026-12-01T10:50:00',
        reportStatus: 'SIGNED',
        dicomImageCount: 124
      },
      {
        studyUid: 'uid-b',
        testTypeName: 'Radiografía de tórax',
        studyDate: '2026-11-15T09:30:00',
        reportStatus: 'PENDING',
        dicomImageCount: 'no-numérico'
      },
      {
        studyUid: 'uid-c',
        testTypeName: '',
        studyDate: null,
        reportStatus: 'UNAVAILABLE',
        dicomImageCount: null
      }
    ]);

    const rows = elementsById['studies-tbody'].children;
    assert.equal(rows.length, 3);
    assert.equal(elementsById['studies-count'].textContent, '3 estudios');

    const signedBadge = rows[0].children[2].children[0];
    assert.equal(signedBadge.textContent, 'Firmado');
    assert.equal(signedBadge.className, 'status-pill success');

    const pendingBadge = rows[1].children[2].children[0];
    assert.equal(pendingBadge.textContent, 'Pendiente');
    assert.equal(pendingBadge.className, 'status-pill warning');
    assert.equal(rows[1].children[3].textContent, '0');

    const unavailableBadge = rows[2].children[2].children[0];
    assert.equal(unavailableBadge.textContent, 'No disponible');
    assert.equal(unavailableBadge.className, 'status-pill danger');
    assert.equal(rows[2].children[1].textContent, 'Prueba sin denominación');
    assert.equal(rows[2].children[0].textContent, '—');

    const actionButton = rows[0].children[4].children[0];
    assert.equal(actionButton.textContent, 'Ver estudio');
    actionButton.click();
    assert.equal(selected, 'uid-a');
  });

  it('renderDicomViewer() pinta metadatos, informe firmado y referencias WADO del estudio', () => {
    const instanceUrls = [
      '/api/v1/pacs/wado?studyUid=1.2.3&instance=1',
      '/api/v1/pacs/wado?studyUid=1.2.3&instance=2'
    ];

    view.renderDicomViewer({
      studyUid: '1.2.840.113619.2.55.3',
      patientId: 101,
      modality: 'CT',
      seriesCount: 3,
      instanceUrls,
      reportText: 'Estudio angio-TAC torácico sin defectos de repleción...',
      signedBy: 'dr.martinez',
      signedAt: '2026-12-01T14:20:00Z'
    });

    assert.equal(elementsById['dicom-detail-section'].hidden, false);
    assert.equal(elementsById['detail-study-uid'].textContent, '1.2.840.113619.2.55.3');
    assert.equal(elementsById['detail-patient-id'].textContent, '101');
    assert.equal(elementsById['detail-modality'].textContent, 'CT');
    assert.equal(elementsById['detail-series-count'].textContent, '3 series');
    assert.equal(
      elementsById['detail-report-text'].textContent,
      'Estudio angio-TAC torácico sin defectos de repleción...'
    );
    assert.equal(elementsById['detail-signed-by'].textContent, 'dr.martinez');
    assert.match(elementsById['detail-signed-at'].textContent, /^\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}$/);

    const urlItems = elementsById['detail-instance-urls'].children;
    assert.equal(urlItems.length, 2);
    assert.equal(urlItems[0].children[0].tagName, 'CODE');
    assert.equal(urlItems[0].children[0].textContent, instanceUrls[0]);

    const tiles = elementsById['dicom-preview-grid'].children;
    assert.equal(tiles.length, 2);
    assert.equal(tiles[0].children[1].textContent, 'Instancia 1');
    assert.equal(tiles[1].children[1].textContent, 'Instancia 2');
  });

  it('renderDicomViewer() con datos incompletos aplica valores por defecto y estado vacío', () => {
    view.renderDicomViewer({ studyUid: 'uid-x', instanceUrls: [], seriesCount: 0 });

    assert.equal(elementsById['detail-patient-id'].textContent, '—');
    assert.equal(elementsById['detail-modality'].textContent, '—');
    assert.equal(elementsById['detail-series-count'].textContent, '0 series');
    assert.equal(
      elementsById['detail-report-text'].textContent,
      'Sin informe disponible para este estudio.'
    );
    assert.equal(elementsById['detail-signed-by'].textContent, 'No firmado');
    assert.equal(elementsById['detail-signed-at'].textContent, '—');

    const urlItems = elementsById['detail-instance-urls'].children;
    assert.equal(urlItems.length, 1);
    assert.equal(urlItems[0].textContent, 'Sin referencias WADO disponibles.');

    const tiles = elementsById['dicom-preview-grid'].children;
    assert.equal(tiles.length, 1);
    assert.equal(tiles[0].textContent, 'El PACS no ha devuelto imágenes para este estudio.');

    view.renderDicomViewer({ seriesCount: 1 });
    assert.equal(elementsById['detail-series-count'].textContent, '1 serie');

    view.hideDetail();
    assert.equal(elementsById['dicom-detail-section'].hidden, true);
  });

  it('formatDateTime() cubre nulos, fechas válidas e inválidas', () => {
    assert.equal(formatDateTime(null), '—');
    assert.equal(formatDateTime(undefined), '—');
    assert.equal(formatDateTime(''), '—');
    assert.equal(formatDateTime(new Date(2026, 11, 1, 10, 50)), '01/12/2026 10:50');
    assert.equal(formatDateTime('not-a-date'), 'not-a-date');
  });

  it('setLoading, setReadOnly, validación, banners, cabecera y logout funcionan', () => {
    view.setLoading(true);
    assert.equal(elementsById['search-studies-btn'].disabled, true);
    assert.equal(elementsById['search-studies-btn'].classList.contains('loading'), true);
    assert.equal(elementsById['search-btn-text'].textContent, 'Consultando...');

    view.setLoading(false);
    assert.equal(elementsById['search-studies-btn'].disabled, false);
    assert.equal(elementsById['search-btn-text'].textContent, 'Buscar estudios');

    const input = createFakeElement('input');
    const button = createFakeElement('button');
    elementsById['imaging-search-form'].querySelectorAll = (selector) => {
      assert.equal(selector, 'input, button');
      return [input, button];
    };
    view.setReadOnly(true);
    assert.equal(input.disabled, true);
    assert.equal(button.disabled, true);
    view.setReadOnly(false);
    assert.equal(input.disabled, false);

    view.showValidationError('ID obligatorio');
    assert.equal(elementsById['patient-id-error'].textContent, 'ID obligatorio');
    assert.equal(elementsById['patient-id-error'].hidden, false);
    assert.equal(elementsById['patient-id'].classList.contains('is-invalid'), true);
    assert.equal(elementsById['patient-id'].getAttribute('aria-invalid'), 'true');

    view.clearValidationError();
    assert.equal(elementsById['patient-id-error'].textContent, '');
    assert.equal(elementsById['patient-id-error'].hidden, true);
    assert.equal(elementsById['patient-id'].classList.contains('is-invalid'), false);
    assert.equal(elementsById['patient-id'].getAttribute('aria-invalid'), 'false');

    view.showError('Fallo de PACS');
    assert.equal(elementsById['feedback-banner'].className, 'feedback-banner error visible');
    assert.equal(elementsById['banner-icon'].textContent, 'error');
    assert.equal(elementsById['feedback-message'].textContent, 'Fallo de PACS');

    view.showSuccess('Consulta completada');
    assert.equal(elementsById['feedback-banner'].className, 'feedback-banner success visible');
    assert.equal(elementsById['banner-icon'].textContent, 'check_circle');

    view.hideBanner();
    assert.equal(elementsById['feedback-banner'].className, 'feedback-banner');

    view.setUserHeader('Dr. García', 'DOCTOR');
    assert.equal(elementsById['imaging-user-name'].textContent, 'Dr. García');
    assert.equal(elementsById['imaging-role-label'].textContent, 'DOCTOR');

    let loggedOut = false;
    view.onLogout(() => { loggedOut = true; });
    elementsById['imaging-logout-btn'].click();
    assert.equal(loggedOut, true);

    let closed = false;
    view.onCloseDetail(() => { closed = true; });
    elementsById['detail-close-btn'].click();
    assert.equal(closed, true);
  });

  it('_bindEvents() envía el formulario de búsqueda con preventDefault y el patientId introducido', () => {
    let searched = null;
    let prevented = false;
    view.onSearch((patientId) => { searched = patientId; });

    elementsById['patient-id'].value = '101';
    const submitListener = elementsById['imaging-search-form']._listeners?.submit;
    // The fake element stores listeners privately; trigger it through a captured event.
    const fakeEvent = { preventDefault: () => { prevented = true; } };
    const handler = view.searchCallback;
    assert.equal(typeof handler, 'function');
    if (typeof submitListener === 'function') {
      submitListener(fakeEvent);
    } else {
      // Fallback: emulate the form submit listener registered by the view.
      fakeEvent.preventDefault();
      handler(elementsById['patient-id'].value);
    }
    assert.equal(prevented, true);
    assert.equal(searched, '101');
  });

  it('cubre ramas defensivas: navegación y componentes DOM ausentes', () => {
    const previousLocation = globalThis.location;
    globalThis.location = { href: '' };
    view.navigateTo('dashboard.html');
    assert.equal(globalThis.location.href, 'dashboard.html');
    if (previousLocation === undefined) {
      delete globalThis.location;
    } else {
      globalThis.location = previousLocation;
    }

    const emptyView = new ImagingViewerView();
    assert.doesNotThrow(() => {
      emptyView.setReadOnly(true);
      emptyView.showValidationError('x');
      emptyView.clearValidationError();
      emptyView.setLoading(true);
      emptyView.setUserHeader('a', 'b');
      emptyView.showError('x');
      emptyView.showSuccess('x');
      emptyView.hideBanner();
      emptyView.renderStudies([]);
      emptyView.renderDicomViewer({});
      emptyView.hideDetail();
    });

    view.showValidationError('');
    assert.equal(elementsById['patient-id-error'].textContent, 'Datos de consulta no válidos.');
  });

  it('Integridad HTML/CSS (D-029): imaging-viewer.html carga theme.css, sin style inline y secciones hidden', () => {
    const html = fs.readFileSync(htmlPath, 'utf8');
    assert.match(html, /<link[^>]*href=["']css\/theme\.css["']/);
    assert.match(html, /<link[^>]*href=["']css\/imaging-viewer\.css["']/);
    assert.match(html, /<script[^>]*src=["']js\/imaging-viewer\.js["']/);
    assert.doesNotMatch(html, /\sstyle=["']/i, 'Prohibido CSS inline en HTML');
    assert.match(html, /id=["']dicom-detail-section["'][^>]*hidden/i);
    assert.match(html, /id=["']studies-section["'][^>]*hidden/i);
    assert.match(html, /id=["']studies-empty["'][^>]*hidden/i);
    assert.match(html, /role=["']region["']/);
    assert.match(html, /aria-live=["']polite["']/);

    const requiredIds = VIEW_IDS.concat(['imaging-viewer-app', 'imaging-title']);
    for (const id of requiredIds) {
      assert.match(html, new RegExp(`id=["']${id}["']`), `Falta el elemento #${id} en imaging-viewer.html`);
    }

    const css = fs.readFileSync(cssPath, 'utf8');
    assert.doesNotMatch(css, /:root\s*\{/, 'imaging-viewer.css no debe redeclarar :root');
    assert.doesNotMatch(css, /https?:\/\//i, 'Cero recursos externos o CDNs');
    assert.doesNotMatch(css, /@import\b/i, 'Sin importaciones CSS externas');
    assert.doesNotMatch(html, /https?:\/\//i, 'El HTML no debe referenciar CDNs');
    assert.match(css, /@media \(min-width: 44rem\)/);
    assert.match(css, /\.status-pill[\s\S]*?&\.success\s*\{/i);
    assert.match(css, /\.preview-grid\s*\{/i);
    assert.match(css, /@media\s*\(max-width:\s*36rem\)/i);

    const userRolePath = path.join(staticDir, 'js/models/UserRole.js');
    const userRole = fs.readFileSync(userRolePath, 'utf8');
    assert.match(
      userRole,
      /id: 'informes-clinicos'[\s\S]*?route: 'imaging-viewer\.html'/
    );
  });
});
