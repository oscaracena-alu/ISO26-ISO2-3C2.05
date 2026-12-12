/**
 * Unit Tests for AppointmentAssignController (CU-ADM-04)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Zero external dependencies.
 *
 * Test value design (MINIMAX):
 * - Equivalence classes: valid payload / invalid payload / unauthorized /
 *   forbidden / missing resource / conflict / server failure / network failure.
 * - Boundary values: identifiers 0 and 1, scheduledStart now+1/now-1 minutes,
 *   operating hours 07:59/08:00/19:59/20:00, notes 0/500/501.
 * - Error guessing: whitespace-only notes, malformed date-time, NaN identifiers,
 *   weekend dates, corrupted JSON body, unknown HTTP status.
 * - Each choice: TC-WEB-01 to TC-WEB-06 from the CU-ADM-04 web issue.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  AppointmentAssignController
} from '../../main/resources/static/js/controllers/AppointmentAssignController.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const FIXED_NOW = new Date(2026, 11, 1, 9, 0, 0); // Tuesday 01/12/2026 09:00 local

const validForm = {
  prescriptionId: 1001,
  roomId: 5,
  scheduledStart: '2026-12-01T10:30:00',
  notes: ''
};

const createdAppointment = {
  id: 5001,
  prescriptionId: 1001,
  patientId: 101,
  roomId: 5,
  scheduledStart: '2026-12-01T10:30:00',
  scheduledEnd: '2026-12-01T10:45:00',
  status: 'SCHEDULED',
  notes: null,
  createdAt: '2026-11-24T12:00:00Z',
  assignedBy: 'admision1'
};

/**
 * Builds a minimal fetch Response double.
 * @param {number} status - HTTP status code
 * @param {*} body - Decoded JSON payload
 */
function jsonResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body
  };
}

describe('AppointmentAssignController Unit Tests (CU-ADM-04)', () => {
  let store;
  let mockView;
  let controller;

  function loginAs(role = 'ADMISSION') {
    store.auth_token = 'jwt.test.token';
    store.user_role = role;
    store.user_name = 'Ana Admisión';
  }

  beforeEach(() => {
    store = {};

    globalThis.sessionStorage = {
      getItem: (key) => (key in store ? store[key] : null),
      setItem: (key, value) => { store[key] = String(value); },
      removeItem: (key) => { delete store[key]; },
      clear: () => { store = {}; }
    };

    mockView = {
      rendered: false,
      userHeader: null,
      successMessage: null,
      errorMessage: null,
      validationErrors: null,
      loadingState: null,
      navigatedRoute: null,
      readOnlyState: null,
      formReset: false,
      errorsCleared: false,
      submitHandler: null,

      render() { this.rendered = true; },
      setUserHeader(name, role) { this.userHeader = { name, role }; },
      onSubmit(handler) { this.submitHandler = handler; },
      showSuccess(message) { this.successMessage = message; },
      showError(message) { this.errorMessage = message; },
      showValidationErrors(errors) { this.validationErrors = errors; },
      clearErrors() { this.errorsCleared = true; },
      setLoading(value) { this.loadingState = value; },
      setReadOnly(value) { this.readOnlyState = value; },
      resetForm() { this.formReset = true; },
      navigateTo(route) { this.navigatedRoute = route; }
    };

    controller = new AppointmentAssignController(mockView, {
      sessionStore: globalThis.sessionStorage,
      loginRoute: 'index.html',
      nowProvider: () => FIXED_NOW
    });
  });

  it('TC-WEB-01: submitAssignment() without token redirects to login without HTTP request', async () => {
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(201, createdAppointment);
    };

    const result = await controller.submitAssignment(validForm);

    assert.equal(result, false);
    assert.equal(fetchCalls, 0);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión no está iniciada/i);
  });

  it('TC-WEB-02: validateAssignment() accepts the nominal valid values', () => {
    const result = controller.validateAssignment(validForm);

    assert.equal(result.valid, true);
    assert.deepEqual(result.errors, []);
  });

  it('TC-WEB-03: validateAssignment() rejects lower limits and invalid fields', () => {
    const result = controller.validateAssignment({
      prescriptionId: 0,
      roomId: 0,
      scheduledStart: '2026-11-30T10:30:00',
      notes: 'x'.repeat(501)
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.some((message) => /prescripción/i.test(message)));
    assert.ok(result.errors.some((message) => /sala/i.test(message)));
    assert.ok(result.errors.some((message) => /futuras/i.test(message)));
    assert.ok(result.errors.some((message) => /notas/i.test(message)));
  });

  it('accepts the exact lower boundary identifiers 1 and one minute in the future', () => {
    const result = controller.validateAssignment({
      ...validForm,
      prescriptionId: 1,
      roomId: 1,
      scheduledStart: '2026-12-01T09:01:00'
    });

    assert.equal(result.valid, true);
    assert.deepEqual(result.errors, []);
  });

  it('rejects a start one minute in the past (upper boundary of the past class)', () => {
    const result = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-12-01T08:59:00'
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.some((message) => /futuras/i.test(message)));
  });

  it('accepts notes of 0 and 500 characters and rejects 501', () => {
    assert.equal(controller.validateAssignment({
      ...validForm,
      notes: ''
    }).valid, true);
    assert.equal(controller.validateAssignment({
      ...validForm,
      notes: 'x'.repeat(500)
    }).valid, true);
    assert.equal(controller.validateAssignment({
      ...validForm,
      notes: 'x'.repeat(501)
    }).valid, false);
  });

  it('rejects weekend dates and start times outside the operating hours', () => {
    const saturday = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-12-05T10:30:00'
    });
    const beforeOpening = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-12-01T07:59:00'
    });
    const atClosing = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-12-01T20:00:00'
    });
    const lastValidMinute = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-12-01T19:59:00'
    });

    assert.equal(saturday.valid, false);
    assert.ok(saturday.errors.some((message) => /lunes a viernes/i.test(message)));
    assert.equal(beforeOpening.valid, false);
    assert.equal(atClosing.valid, false);
    assert.ok(atClosing.errors.some((message) => /08:00 a 20:00/i.test(message)));
    assert.equal(lastValidMinute.valid, true);
  });

  it('rejects malformed date-times and non-numeric identifiers', () => {
    const malformed = controller.validateAssignment({
      ...validForm,
      scheduledStart: '2026-13-45T99:00'
    });
    assert.equal(malformed.valid, false);
    assert.ok(malformed.errors.some((message) => /fecha y hora/i.test(message)));

    assert.equal(controller.validateAssignment({
      ...validForm,
      prescriptionId: null
    }).valid, false);
    assert.equal(controller.validateAssignment({
      ...validForm,
      prescriptionId: Number.NaN
    }).valid, false);
    assert.equal(controller.validateAssignment({
      ...validForm,
      prescriptionId: 'abc'
    }).valid, false);
    assert.equal(controller.validateAssignment({
      ...validForm,
      roomId: undefined
    }).valid, false);
  });

  it('does not call the server when local validation fails', async () => {
    loginAs();
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(201, createdAppointment);
    };

    const result = await controller.submitAssignment({
      ...validForm,
      notes: 'x'.repeat(501)
    });

    assert.equal(result, false);
    assert.equal(fetchCalls, 0);
    assert.ok(Array.isArray(mockView.validationErrors));
    assert.ok(mockView.validationErrors.length > 0);
  });

  it('TC-WEB-04: submitAssignment() sends the POST with bearer token and shows the created id', async () => {
    loginAs();
    let captured = null;

    globalThis.fetch = async (url, options = {}) => {
      captured = { url, options };
      return jsonResponse(201, createdAppointment);
    };

    const created = await controller.submitAssignment(validForm);

    assert.equal(captured.url, '/api/v1/appointments');
    assert.equal(captured.options.method, 'POST');
    assert.equal(captured.options.headers.Accept, 'application/json');
    assert.equal(captured.options.headers['Content-Type'], 'application/json');
    assert.equal(captured.options.headers.Authorization, 'Bearer jwt.test.token');
    assert.deepEqual(JSON.parse(captured.options.body), {
      prescriptionId: 1001,
      roomId: 5,
      scheduledStart: '2026-12-01T10:30:00',
      notes: ''
    });
    assert.equal(created.id, 5001);
    assert.match(mockView.successMessage, /5001/);
    assert.match(mockView.successMessage, /asignada correctamente/i);
    assert.match(mockView.successMessage, /10:45/);
    assert.equal(mockView.formReset, true);
    assert.equal(mockView.loadingState, false);
  });

  it('TC-WEB-05: submitAssignment() reports the 409 conflict without leaking data', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(409, {});

    const result = await controller.submitAssignment(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /solapa|conflicto|ya está citada/i);
    assert.equal(mockView.successMessage, null);
    assert.equal(mockView.formReset, false);
  });

  it('TC-WEB-06a: submitAssignment() clears the session and redirects on 401', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(401, {});

    const result = await controller.submitAssignment(validForm);

    assert.equal(result, null);
    assert.equal(store.auth_token, undefined);
    assert.equal(store.user_role, undefined);
    assert.equal(store.user_name, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión ha caducado/i);
  });

  it('TC-WEB-06b: submitAssignment() reports missing permissions on 403', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(403, {});

    const result = await controller.submitAssignment(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /no tiene permisos/i);
    assert.match(mockView.errorMessage, /ADMISSION/);
    assert.equal(mockView.navigatedRoute, null);
    assert.equal(store.auth_token, 'jwt.test.token');
  });

  it('surfaces the server validation detail on 400', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(400, {
      message: 'La cita debe quedar dentro de la franja operativa de 08:00 a 20:00'
    });

    await controller.submitAssignment(validForm);

    assert.equal(
      mockView.errorMessage,
      'La cita debe quedar dentro de la franja operativa de 08:00 a 20:00'
    );
  });

  it('uses the generic 400 message when the server sends no detail', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(400, {});

    await controller.submitAssignment(validForm);

    assert.match(mockView.errorMessage, /datos de la cita no son válidos/i);
  });

  it('reports a missing prescription or room on 404', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(404, {});

    await controller.submitAssignment(validForm);

    assert.match(mockView.errorMessage, /no existe|no está operativa/i);
  });

  it('reports an internal server failure on 500 and an unknown status generically', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(500, {});
    await controller.submitAssignment(validForm);
    assert.match(mockView.errorMessage, /error interno del servidor/i);

    mockView.errorMessage = null;
    globalThis.fetch = async () => jsonResponse(418, {});
    await controller.submitAssignment(validForm);
    assert.match(mockView.errorMessage, /error inesperado/i);
  });

  it('catches network failures and restores the loading state', async () => {
    loginAs();
    globalThis.fetch = async () => {
      throw new TypeError('Failed to fetch');
    };

    const result = await controller.submitAssignment(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /error de conectividad/i);
    assert.equal(mockView.loadingState, false);
  });

  it('normalizes identifiers, the start date-time and the notes before sending', () => {
    const payload = controller.buildRequestPayload({
      prescriptionId: ' 1001 ',
      roomId: '5',
      scheduledStart: '2026-12-01T10:30',
      notes: '   '
    });

    assert.deepEqual(payload, {
      prescriptionId: 1001,
      roomId: 5,
      scheduledStart: '2026-12-01T10:30:00',
      notes: ''
    });
  });

  it('parses and formats local date-times and rejects overflow values', () => {
    const parsed = controller.parseScheduledStart('2026-12-01T10:30');
    assert.ok(parsed instanceof Date);
    assert.equal(parsed.getFullYear(), 2026);
    assert.equal(parsed.getMonth(), 11);
    assert.equal(parsed.getDate(), 1);
    assert.equal(controller.formatLocalDateTime(parsed), '2026-12-01T10:30:00');

    assert.equal(controller.parseScheduledStart('2026-02-30T10:00:00'), null);
    assert.equal(controller.parseScheduledStart('2026-12-01'), null);
    assert.equal(controller.parseScheduledStart(''), null);
    assert.equal(controller.parseScheduledStart(null), null);
    assert.equal(controller.parseScheduledStart(new Date('invalid')), null);
  });

  it('normalizes primitive values predictably', () => {
    assert.equal(controller.toPositiveInteger('1'), 1);
    assert.equal(controller.toPositiveInteger(0), null);
    assert.equal(controller.toPositiveInteger(-3), null);
    assert.equal(controller.toPositiveInteger('abc'), null);
    assert.equal(controller.toPositiveInteger(null), null);
    assert.equal(controller.normalizeText(null), '');
    assert.equal(controller.normalizeText(undefined), '');
    assert.equal(controller.normalizeText('  texto  '), 'texto');
  });

  it('init() redirects to login when the token is missing', async () => {
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(200, []);
    };

    const result = await controller.init();

    assert.equal(result, false);
    assert.equal(mockView.rendered, true);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.equal(fetchCalls, 0);
  });

  it('init() blocks non ADMISSION/ADMIN profiles and locks the form', async () => {
    loginAs('PATIENT');

    const result = await controller.init();

    assert.equal(result, false);
    assert.equal(mockView.readOnlyState, true);
    assert.match(mockView.errorMessage, /no permite asignar citas/i);
    assert.equal(mockView.submitHandler, null);
  });

  it('init() wires the submit handler for ADMISSION and ADMIN sessions', async () => {
    loginAs('ADMISSION');
    assert.equal(await controller.init(), true);
    assert.equal(mockView.userHeader.name, 'Ana Admisión');
    assert.equal(mockView.userHeader.role, 'ADMISSION');
    assert.equal(typeof mockView.submitHandler, 'function');

    mockView.submitHandler = null;
    loginAs('ADMIN');
    assert.equal(await controller.init(), true);
    assert.equal(typeof mockView.submitHandler, 'function');
  });

  it('isAdmissionRole() tolerates prefixes, accents and case variations', () => {
    assert.equal(controller.isAdmissionRole('ROLE_ADMISSION'), true);
    assert.equal(controller.isAdmissionRole('admision'), true);
    assert.equal(controller.isAdmissionRole('Admisión'), true);
    assert.equal(controller.isAdmissionRole('ADMINISTRADOR'), true);
    assert.equal(controller.isAdmissionRole('ADMINISTRATOR'), true);
    assert.equal(controller.isAdmissionRole('DOCTOR'), false);
    assert.equal(controller.isAdmissionRole(null), false);
  });
});

describe('Appointment HTML/CSS integrity (CU-ADM-04, D-023, D-029)', () => {
  const staticDir = path.resolve(__dirname, '../../main/resources/static');
  const htmlPath = path.join(staticDir, 'appointment-assign.html');
  const cssPath = path.join(staticDir, 'css/appointment.css');
  const userRolePath = path.join(staticDir, 'js/models/UserRole.js');

  it('appointment-assign.html loads theme.css, the specific CSS and the ES module', () => {
    const html = fs.readFileSync(htmlPath, 'utf8');

    assert.match(html, /<html lang="es">/);
    assert.match(html, /<link[^>]*href=["']css\/theme\.css["']/);
    assert.match(html, /<link[^>]*href=["']css\/appointment\.css["']/);
    assert.match(html, /<script type="module" src="js\/appointment-assign\.js"><\/script>/);
    assert.doesNotMatch(html, /\sstyle=["']/i, 'Prohibido CSS inline en HTML');
    assert.doesNotMatch(html, /\son[a-z]+=/i, 'Prohibidos los manejadores de eventos inline');
    assert.doesNotMatch(html, /https?:\/\//i, 'Cero recursos externos o CDNs');
  });

  it('appointment-assign.html keeps every required accessible control', () => {
    const html = fs.readFileSync(htmlPath, 'utf8');
    const requiredIds = [
      'appointment-app', 'appointment-user-name', 'appointment-role-label',
      'appointment-form', 'prescription-id', 'room-id', 'scheduled-start',
      'notes', 'notes-counter', 'validation-errors', 'feedback-banner',
      'feedback-message', 'banner-icon', 'submit-appointment-btn',
      'submit-btn-text', 'cancel-appointment-btn'
    ];

    for (const id of requiredIds) {
      assert.match(html, new RegExp(`id=["']${id}["']`), `Falta el elemento #${id}`);
    }

    assert.match(html, /<main[^>]*class="[^"]*dashboard-main/);
    assert.match(html, /<form[^>]*novalidate/);
    assert.match(html, /aria-live="polite"/);
    assert.match(html, /for="prescription-id"/);
    assert.match(html, /for="room-id"/);
    assert.match(html, /for="scheduled-start"/);
    assert.match(html, /for="notes"/);
  });

  it('appointment.css does not redeclare :root and stays mobile-first', () => {
    const css = fs.readFileSync(cssPath, 'utf8');

    assert.doesNotMatch(css, /:root\s*\{/, 'appointment.css no debe redeclarar :root');
    assert.doesNotMatch(css, /https?:\/\//i, 'Cero recursos externos o CDNs');
    assert.doesNotMatch(css, /@import\b/i, 'Sin importaciones CSS externas');
    assert.match(css, /@media \(min-width: 44rem\)/);
    assert.match(css, /var\(--color-primary-hover\)/);
    assert.match(css, /\.validation-errors[\s\S]*?&\[hidden\][\s\S]*?display:\s*none\s*!important/i);
  });

  it('the ADMISSION and ADMIN dashboards link to appointment-assign.html', () => {
    const userRole = fs.readFileSync(userRolePath, 'utf8');

    assert.match(
      userRole,
      /id: 'gestion-citas'[\s\S]*?route: 'appointment-assign\.html'/
    );
    const linkedModules = userRole.match(/route: 'appointment-assign\.html'/g) || [];
    assert.ok(linkedModules.length >= 2, 'ADMISSION y ADMIN deben enlazar la pantalla');
  });
});
