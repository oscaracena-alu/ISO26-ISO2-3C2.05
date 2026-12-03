/**
 * Unit Tests for PatientSearchView and DOM/CSS Integrity (CU-ADM-10)
 * Verifies XSS protection (textContent), DRY CSS (D-029), semantic HTML and hidden modals.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { PatientSearchView } from '../../main/resources/static/js/views/PatientSearchView.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

function createFakeElement(tagName) {
  const children = [];
  const classSet = new Set();
    const el = {
    tagName: tagName.toUpperCase(),
    children,
    hidden: false,
    disabled: false,
    value: '',
    className: '',
    _textContent: '',
    _listeners: {},
    classList: {
      add: (c) => classSet.add(c),
      remove: (c) => classSet.delete(c),
      contains: (c) => classSet.has(c)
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
      el._listeners[ev] = fn;
    },
    click: () => {
      if (el._listeners.click) el._listeners.click();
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

describe('PatientSearchView e Integridad DOM/CSS (CU-ADM-10)', () => {
  const staticDir = path.resolve(__dirname, '../../main/resources/static');
  const patientsHtmlPath = path.join(staticDir, 'patients.html');
  const patientsCssPath = path.join(staticDir, 'css/patients.css');

  let view;
  let elementsById;

  beforeEach(() => {
    elementsById = {
      'user-display-name': createFakeElement('span'),
      'user-role-badge': createFakeElement('span'),
      'filter-dni': createFakeElement('input'),
      'filter-sip': createFakeElement('input'),
      'filter-name': createFakeElement('input'),
      'filter-birthdate': createFakeElement('input'),
      'filter-active': createFakeElement('select'),
      'form-validation-error': createFakeElement('p'),
      'status-banner': createFakeElement('div'),
      'patients-table-body': createFakeElement('tbody'),
      'results-table-wrapper': createFakeElement('div'),
      'empty-state': createFakeElement('div'),
      'empty-state-message': createFakeElement('p'),
      'results-count': createFakeElement('span'),
      'loading-indicator': createFakeElement('div'),
      'btn-search-patients': createFakeElement('button'),
      'btn-clear-filters': createFakeElement('button'),
      'patient-detail-modal': createFakeElement('div'),
      'btn-close-modal': createFakeElement('button'),
      'detail-id': createFakeElement('dd'),
      'detail-dni': createFakeElement('dd'),
      'detail-sip': createFakeElement('dd'),
      'detail-fullname': createFakeElement('dd'),
      'detail-birthdate': createFakeElement('dd'),
      'detail-gender': createFakeElement('dd'),
      'detail-phone': createFakeElement('dd'),
      'detail-email': createFakeElement('dd'),
      'detail-address': createFakeElement('dd'),
      'detail-active': createFakeElement('dd'),
      'detail-created-at': createFakeElement('dd'),
      'detail-updated-at': createFakeElement('dd')
    };

    globalThis.document = {
      getElementById: (id) => elementsById[id] || null,
      createElement: (tag) => createFakeElement(tag)
    };

    view = new PatientSearchView();
    view.render();
  });

  it('TC-WEB-11: renderPatientList protege contra XSS usando textContent sin crear nodos script', () => {
    const xssPayload = "<script>alert('xss')</script>";
    view.renderPatientList([
      {
        id: 1,
        dni: '12345678Z',
        sip: '12345678',
        firstName: xssPayload,
        lastName: 'Test',
        birthDate: '1985-05-15',
        gender: 'MALE',
        phone: '600112233',
        active: true
      }
    ]);

    const rows = elementsById['patients-table-body'].children;
    assert.equal(rows.length, 1);
    const nameCell = rows[0].children[2];
    assert.equal(nameCell.textContent, `${xssPayload} Test`);
    assert.equal(nameCell.children.length, 0);
    assert.equal(elementsById['results-table-wrapper'].hidden, false);
  });

  it('renderPatientDetailModal muestra los datos completos y closeDetailModal oculta el modal', () => {
    view.renderPatientDetailModal({
      id: 1,
      dni: '12345678Z',
      sip: '12345678',
      firstName: 'Juan',
      lastName: 'Pérez',
      birthDate: '1985-05-15',
      gender: 'MALE',
      phone: null,
      email: null,
      address: null,
      active: false,
      createdAt: '2026-11-07',
      updatedAt: null
    });

    assert.equal(elementsById['patient-detail-modal'].hidden, false);
    assert.equal(elementsById['detail-phone'].textContent, 'No disponible');
    assert.equal(elementsById['detail-active'].textContent, 'Inactivo');
    assert.equal(elementsById['detail-updated-at'].textContent, 'Sin modificaciones');

    view.closeDetailModal();
    assert.equal(elementsById['patient-detail-modal'].hidden, true);
  });

  it('Integridad HTML/CSS (D-029): patients.html carga theme.css, sin style inline, modal hidden y patients.css sin :root', () => {
    const html = fs.readFileSync(patientsHtmlPath, 'utf8');
    assert.match(html, /<link[^>]*href=["']css\/theme\.css["']/);
    assert.doesNotMatch(html, /\sstyle=["']/i, 'Prohibido CSS inline en HTML');
    assert.match(html, /id=["']patient-detail-modal["'][^>]*hidden/i);

    const css = fs.readFileSync(patientsCssPath, 'utf8');
    assert.doesNotMatch(css, /:root\s*\{/, 'patients.css no debe redeclarar :root');
    assert.match(css, /\.modal-backdrop[\s\S]*?&\[hidden\]\s*\{[^}]*display:\s*none\s*!important/i);
  });

  it('Integridad CU-ADM-01 + CU-ADM-10: patients.html conserva todos los IDs del modal de alta y de búsqueda', () => {
    const html = fs.readFileSync(patientsHtmlPath, 'utf8');
    const requiredIds = [
      'patient-dialog', 'new-patient-btn', 'close-patient-dialog-btn', 'patient-form',
      'dni', 'sip', 'first-name', 'last-name', 'birth-date', 'gender', 'phone', 'email', 'address',
      'register-patient-btn', 'submit-btn-text', 'clear-form-btn', 'feedback-banner', 'feedback-message',
      'patient-search-form', 'filter-dni', 'filter-sip', 'filter-name', 'filter-birthdate',
      'filter-active', 'patients-table-body', 'patient-detail-modal'
    ];
    for (const id of requiredIds) {
      assert.match(html, new RegExp(`id=["']${id}["']`), `Falta el elemento #${id} en patients.html`);
    }
  });

  it('Cobertura completa de métodos de PatientSearchView (filtros, estados, errores y click en Ver Ficha)', () => {
    view.setUserHeader('Ana', 'ADMISSION');
    assert.equal(elementsById['user-display-name'].textContent, 'Ana');
    assert.equal(elementsById['user-role-badge'].textContent, 'ADMISSION');

    elementsById['filter-dni'].value = ' 12345678Z ';
    elementsById['filter-sip'].value = ' 12345678 ';
    elementsById['filter-name'].value = ' Juan ';
    elementsById['filter-birthdate'].value = '1985-05-15';
    elementsById['filter-active'].value = 'true';
    assert.deepEqual(view.getFilterValues(), {
      dni: '12345678Z',
      sip: '12345678',
      name: 'Juan',
      birthDate: '1985-05-15',
      active: 'true'
    });

    view.showFieldError('DNI inválido', 'dni');
    assert.equal(elementsById['filter-dni'].classList.contains('is-invalid'), true);
    view.showFieldError('SIP inválido', 'sip');
    view.showFieldError('Fecha inválida', 'birthDate');
    view.clearFieldErrors();
    assert.equal(elementsById['form-validation-error'].hidden, true);

    view.showErrorMessage('Error');
    assert.equal(elementsById['status-banner'].hidden, false);
    view.showSuccessMessage('Paciente registrado correctamente.');
    assert.equal(elementsById['status-banner'].classList.contains('success'), true);
    view.hideErrorMessage();
    assert.equal(elementsById['status-banner'].hidden, true);
    view.setDniFilter('12345678Z');
    assert.equal(elementsById['filter-dni'].value, '12345678Z');

    view.setLoading(true);
    assert.equal(elementsById['btn-search-patients'].disabled, true);
    view.setLoading(false);
    assert.equal(elementsById['loading-indicator'].hidden, true);

    let selectedId = null;
    view.renderPatientList(
      [{ id: 7, dni: '', sip: '', firstName: '', lastName: '', birthDate: '', gender: '', phone: '', active: false }],
      (id) => { selectedId = id; }
    );
    const detailBtn = elementsById['patients-table-body'].children[0].children[7].children[0];
    detailBtn.click();
    assert.equal(selectedId, 7);

    view.renderPatientList([]);
    assert.equal(elementsById['empty-state'].hidden, false);

    view.clearFilters();
    assert.equal(elementsById['filter-dni'].value, '');
    assert.equal(elementsById['results-count'].textContent, '0 pacientes');
  });
});
