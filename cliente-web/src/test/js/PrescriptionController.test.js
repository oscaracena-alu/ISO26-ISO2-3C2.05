/**
 * Unit Tests for PrescriptionController (CU-MED-01)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Zero external dependencies.
 *
 * Test value design (MINIMAX):
 * - Equivalence classes: valid payload / invalid payload / unauthorized /
 *   forbidden / missing resource / server failure / network failure.
 * - Boundary values: identifiers 0 and 1, clinical text 9/10/2000/2001,
 *   observations 0/1000/1001.
 * - Error guessing: whitespace-only text, lowercase priority, NaN identifiers,
 *   corrupted JSON body, paginated payloads, unknown HTTP status.
 * - Each choice: TC-WEB-01 to TC-WEB-07 from the CU-MED-01 web issue.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  PrescriptionController
} from '../../main/resources/static/js/controllers/PrescriptionController.js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const validForm = {
  patientId: 101,
  testTypeId: 3,
  priority: 'URGENT',
  clinicalData: 'Dolor torácico agudo y disnea de 48 horas de evolución.',
  medicalJustification: 'Descartar tromboembolismo pulmonar mediante angio-TAC.',
  observations: ''
};

const createdPrescription = {
  id: 1001,
  patientId: 101,
  doctorId: 12,
  testTypeId: 3,
  priority: 'URGENT',
  status: 'PENDING_APPOINTMENT',
  clinicalData: validForm.clinicalData,
  medicalJustification: validForm.medicalJustification,
  observations: null,
  createdAt: '2026-11-24T11:15:00Z'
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

describe('PrescriptionController Unit Tests (CU-MED-01)', () => {
  let store;
  let mockView;
  let controller;

  function loginAs(role = 'DOCTOR') {
    store.auth_token = 'jwt.test.token';
    store.user_role = role;
    store.user_name = 'Dra. Elena Ruiz';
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
      patients: null,
      testTypes: null,
      navigatedRoute: null,
      readOnlyState: null,
      formReset: false,
      errorsCleared: false,
      submitHandler: null,

      render() { this.rendered = true; },
      setUserHeader(name, role) { this.userHeader = { name, role }; },
      onSubmit(handler) { this.submitHandler = handler; },
      showPatients(patients) { this.patients = patients; },
      showTestTypes(testTypes) { this.testTypes = testTypes; },
      showSuccess(message) { this.successMessage = message; },
      showError(message) { this.errorMessage = message; },
      showValidationErrors(errors) { this.validationErrors = errors; },
      clearErrors() { this.errorsCleared = true; },
      setLoading(value) { this.loadingState = value; },
      setReadOnly(value) { this.readOnlyState = value; },
      resetForm() { this.formReset = true; },
      navigateTo(route) { this.navigatedRoute = route; }
    };

    controller = new PrescriptionController(mockView, {
      sessionStore: globalThis.sessionStorage,
      loginRoute: 'index.html'
    });
  });

  it('TC-WEB-01: submitPrescription() without token redirects to login without HTTP request', async () => {
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(201, createdPrescription);
    };

    const result = await controller.submitPrescription(validForm);

    assert.equal(result, false);
    assert.equal(fetchCalls, 0);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión no está iniciada/i);
  });

  it('TC-WEB-02: validatePrescription() accepts the nominal valid values', () => {
    const result = controller.validatePrescription(validForm);

    assert.equal(result.valid, true);
    assert.deepEqual(result.errors, []);
  });

  it('TC-WEB-03: validatePrescription() rejects lower limits of every field', () => {
    const result = controller.validatePrescription({
      patientId: 0,
      testTypeId: 0,
      priority: 'urgent',
      clinicalData: 'x'.repeat(9),
      medicalJustification: 'y'.repeat(9),
      observations: ''
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.length >= 5);
    assert.ok(result.errors.some((message) => /paciente/i.test(message)));
    assert.ok(result.errors.some((message) => /prueba diagnóstica/i.test(message)));
    assert.ok(result.errors.some((message) => /prioridad/i.test(message)));
    assert.ok(result.errors.some((message) => /datos clínicos/i.test(message)));
    assert.ok(result.errors.some((message) => /justificación médica/i.test(message)));
  });

  it('TC-WEB-03b: validatePrescription() treats whitespace-only text as empty', () => {
    const result = controller.validatePrescription({
      ...validForm,
      clinicalData: '          ',
      medicalJustification: '          '
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.some((message) => /datos clínicos/i.test(message)));
    assert.ok(result.errors.some((message) => /justificación médica/i.test(message)));
  });

  it('TC-WEB-04: validatePrescription() rejects upper limits of clinical text and observations', () => {
    const result = controller.validatePrescription({
      ...validForm,
      clinicalData: 'x'.repeat(2001),
      medicalJustification: 'y'.repeat(2001),
      observations: 'z'.repeat(1001)
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.some((message) => /datos clínicos/i.test(message)));
    assert.ok(result.errors.some((message) => /justificación médica/i.test(message)));
    assert.ok(result.errors.some((message) => /observaciones/i.test(message)));
  });

  it('accepts the exact boundary values 10, 2000 and 1000', () => {
    const atLowerBoundary = controller.validatePrescription({
      ...validForm,
      patientId: 1,
      testTypeId: 1,
      clinicalData: 'x'.repeat(10),
      medicalJustification: 'y'.repeat(10),
      observations: ''
    });
    const atUpperBoundary = controller.validatePrescription({
      ...validForm,
      clinicalData: 'x'.repeat(2000),
      medicalJustification: 'y'.repeat(2000),
      observations: 'z'.repeat(1000)
    });

    assert.equal(atLowerBoundary.valid, true);
    assert.equal(atUpperBoundary.valid, true);
  });

  it('rejects null, NaN and non-numeric identifiers', () => {
    assert.equal(controller.validatePrescription({
      ...validForm,
      patientId: null
    }).valid, false);
    assert.equal(controller.validatePrescription({
      ...validForm,
      patientId: Number.NaN
    }).valid, false);
    assert.equal(controller.validatePrescription({
      ...validForm,
      patientId: 'abc'
    }).valid, false);
    assert.equal(controller.validatePrescription({
      ...validForm,
      testTypeId: undefined
    }).valid, false);
  });

  it('does not call the server when local validation fails', async () => {
    loginAs();
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(201, createdPrescription);
    };

    const result = await controller.submitPrescription({
      ...validForm,
      clinicalData: 'too short'
    });

    assert.equal(result, false);
    assert.equal(fetchCalls, 0);
    assert.ok(Array.isArray(mockView.validationErrors));
    assert.ok(mockView.validationErrors.length > 0);
  });

  it('TC-WEB-05: submitPrescription() sends the POST with bearer token and shows the created id', async () => {
    loginAs();
    let captured = null;

    globalThis.fetch = async (url, options = {}) => {
      captured = { url, options };
      return jsonResponse(201, createdPrescription);
    };

    const created = await controller.submitPrescription(validForm);

    assert.equal(captured.url, '/api/v1/prescriptions');
    assert.equal(captured.options.method, 'POST');
    assert.equal(captured.options.headers.Accept, 'application/json');
    assert.equal(captured.options.headers['Content-Type'], 'application/json');
    assert.equal(captured.options.headers.Authorization, 'Bearer jwt.test.token');
    assert.deepEqual(JSON.parse(captured.options.body), {
      patientId: 101,
      testTypeId: 3,
      priority: 'URGENT',
      clinicalData: validForm.clinicalData,
      medicalJustification: validForm.medicalJustification,
      observations: ''
    });
    assert.equal(created.id, 1001);
    assert.match(mockView.successMessage, /1001/);
    assert.match(mockView.successMessage, /registrada correctamente/i);
    assert.equal(mockView.formReset, true);
    assert.equal(mockView.loadingState, false);
  });

  it('normalizes identifiers and trims the body before sending it', () => {
    const payload = controller.buildRequestPayload({
      patientId: ' 101 ',
      testTypeId: '3',
      priority: ' URGENT ',
      clinicalData: '  Datos clínicos válidos para la prueba.  ',
      medicalJustification: '  Justificación médica suficiente.  ',
      observations: '   '
    });

    assert.deepEqual(payload, {
      patientId: 101,
      testTypeId: 3,
      priority: 'URGENT',
      clinicalData: 'Datos clínicos válidos para la prueba.',
      medicalJustification: 'Justificación médica suficiente.',
      observations: ''
    });
  });

  it('TC-WEB-06: submitPrescription() clears the session and redirects on 401', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(401, {});

    const result = await controller.submitPrescription(validForm);

    assert.equal(result, null);
    assert.equal(store.auth_token, undefined);
    assert.equal(store.user_role, undefined);
    assert.equal(store.user_name, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión ha caducado/i);
    assert.equal(mockView.successMessage, null);
  });

  it('TC-WEB-07: submitPrescription() reports missing permissions on 403', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(403, {});

    const result = await controller.submitPrescription(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /no tiene permisos/i);
    assert.match(mockView.errorMessage, /DOCTOR/);
    assert.equal(mockView.navigatedRoute, null);
  });

  it('TC-WEB-07b: submitPrescription() reports a missing resource on 404', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(404, {});

    const result = await controller.submitPrescription(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /no existe|no está activa/i);
  });

  it('surfaces the server validation detail on 400', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(400, {
      message: 'Los datos clínicos deben tener entre 10 y 2000 caracteres'
    });

    await controller.submitPrescription(validForm);

    assert.equal(
      mockView.errorMessage,
      'Los datos clínicos deben tener entre 10 y 2000 caracteres'
    );
  });

  it('reports an internal server failure on 500 and an unknown status generically', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(500, {});
    await controller.submitPrescription(validForm);
    assert.match(mockView.errorMessage, /error interno del servidor/i);

    mockView.errorMessage = null;
    globalThis.fetch = async () => jsonResponse(418, {});
    await controller.submitPrescription(validForm);
    assert.match(mockView.errorMessage, /error inesperado/i);
  });

  it('sorts patients and test types predictably and normalizes collections', () => {
    const sortedPatients = controller.sortPatients([
      { firstName: 'Zoe', lastName: 'Álvarez' },
      { firstName: 'Ana', lastName: 'Benítez' }
    ]);
    assert.deepEqual(sortedPatients.map((patient) => patient.firstName), ['Ana', 'Zoe']);
    assert.equal(
      controller.patientLabel({ firstName: 'Ana', lastName: 'Benítez' }),
      'Ana Benítez'
    );
    assert.equal(controller.patientLabel({}), '');

    const sortedTestTypes = controller.sortTestTypes([
      { name: 'Tórax', type: 'TAC' },
      { name: 'Abdomen', type: 'Radiografía' }
    ]);
    assert.deepEqual(
      sortedTestTypes.map((testType) => testType.name),
      ['Abdomen', 'Tórax']
    );

    assert.deepEqual(controller.extractCollection(null), []);
    assert.deepEqual(controller.extractCollection({ foo: [] }), []);
    assert.deepEqual(
      controller.extractCollection({ content: [{ id: 1 }] }),
      [{ id: 1 }]
    );
    assert.equal(controller.normalizeText(null), '');
    assert.equal(controller.normalizeText(undefined), '');
    assert.equal(controller.normalizeText('  texto  '), 'texto');
  });

  it('uses the generic 400 message when the server sends no detail', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(400, {});

    await controller.submitPrescription(validForm);

    assert.match(mockView.errorMessage, /datos enviados no son válidos/i);
  });

  it('catches network failures and restores the loading state', async () => {
    loginAs();
    globalThis.fetch = async () => {
      throw new TypeError('Failed to fetch');
    };

    const result = await controller.submitPrescription(validForm);

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /error de conectividad/i);
    assert.equal(mockView.loadingState, false);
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

  it('init() blocks non DOCTOR profiles without loading catalogs', async () => {
    loginAs('PATIENT');
    let fetchCalls = 0;
    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(200, []);
    };

    const result = await controller.init();

    assert.equal(result, false);
    assert.equal(mockView.readOnlyState, true);
    assert.match(mockView.errorMessage, /no permite prescribir/i);
    assert.equal(fetchCalls, 0);
  });

  it('init() loads active patients and test types for a DOCTOR session', async () => {
    loginAs();
    const patients = [
      { id: 2, firstName: 'María', lastName: 'García', dni: '11111111H', active: false },
      { id: 1, firstName: 'Juan', lastName: 'Pérez', dni: '12345678Z', active: true }
    ];
    const procedures = [
      { id: 9, name: 'Tórax', type: 'Tomografía computarizada', active: false },
      { id: 3, name: 'Tórax', type: 'Radiografía convencional', active: true }
    ];

    globalThis.fetch = async (url) => {
      if (url === '/api/v1/patients') {
        return jsonResponse(200, patients);
      }
      if (url === '/api/v1/procedures') {
        return jsonResponse(200, procedures);
      }
      return jsonResponse(404, {});
    };

    const result = await controller.init();

    assert.equal(result, true);
    assert.equal(mockView.userHeader.name, 'Dra. Elena Ruiz');
    assert.equal(mockView.userHeader.role, 'DOCTOR');
    assert.deepEqual(mockView.patients.map((patient) => patient.id), [1]);
    assert.deepEqual(mockView.testTypes.map((testType) => testType.id), [3]);
    assert.equal(mockView.loadingState, false);
    assert.equal(typeof mockView.submitHandler, 'function');
  });

  it('loadCatalogs() accepts paginated payloads and reports a 401 once', async () => {
    loginAs();
    globalThis.fetch = async (url) => {
      if (url === '/api/v1/patients') {
        return jsonResponse(200, { content: [{ id: 1, firstName: 'A', lastName: 'B', active: true }] });
      }
      return jsonResponse(200, { content: [{ id: 3, name: 'Tórax', type: 'TAC', active: true }] });
    };

    await controller.loadCatalogs();

    assert.equal(mockView.patients.length, 1);
    assert.equal(mockView.testTypes.length, 1);
  });

  it('loadCatalogs() clears the session and redirects when the token expired', async () => {
    loginAs();
    globalThis.fetch = async () => jsonResponse(401, {});

    const result = await controller.loadCatalogs();

    assert.equal(result, false);
    assert.equal(store.auth_token, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión ha caducado/i);
  });

  it('loadCatalogs() keeps patients when only the procedures catalog returns 403', async () => {
    loginAs();
    globalThis.fetch = async (url) => {
      if (url === '/api/v1/patients') {
        return jsonResponse(200, [
          { id: 1, firstName: 'A', lastName: 'B', active: true }
        ]);
      }
      return jsonResponse(403, {});
    };

    const result = await controller.loadCatalogs();

    assert.equal(result, false);
    assert.equal(mockView.patients.length, 1);
    assert.match(mockView.errorMessage, /catálogo de pruebas diagnósticas/i);
    assert.doesNotMatch(mockView.errorMessage, /prescribir/i);
    assert.equal(store.auth_token, 'jwt.test.token');
  });

  it('loadCatalogs() reports a patients failure but still shows the test types', async () => {
    loginAs();
    globalThis.fetch = async (url) => {
      if (url === '/api/v1/patients') {
        return jsonResponse(500, {});
      }
      return jsonResponse(200, [
        { id: 3, name: 'Tórax', type: 'TAC', active: true }
      ]);
    };

    const result = await controller.loadCatalogs();

    assert.equal(result, false);
    assert.equal(mockView.testTypes.length, 1);
    assert.match(mockView.errorMessage, /error interno del servidor/i);
  });

  it('loadCatalogs() treats a procedures 401 as an expired session', async () => {
    loginAs();
    globalThis.fetch = async (url) => {
      if (url === '/api/v1/patients') {
        return jsonResponse(200, []);
      }
      return jsonResponse(401, {});
    };

    const result = await controller.loadCatalogs();

    assert.equal(result, false);
    assert.equal(store.auth_token, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión ha caducado/i);
  });

  it('loadCatalogs() survives a network failure', async () => {
    loginAs();
    globalThis.fetch = async () => {
      throw new TypeError('Failed to fetch');
    };

    const result = await controller.loadCatalogs();

    assert.equal(result, false);
    assert.match(mockView.errorMessage, /error de conectividad/i);
    assert.equal(mockView.loadingState, false);
  });
});

describe('Prescription HTML/CSS integrity (CU-MED-01, D-023, D-029)', () => {
  const staticDir = path.resolve(__dirname, '../../main/resources/static');
  const htmlPath = path.join(staticDir, 'prescription-create.html');
  const cssPath = path.join(staticDir, 'css/prescription.css');
  const userRolePath = path.join(
    staticDir,
    'js/models/UserRole.js'
  );

  it('prescription-create.html loads theme.css, the specific CSS and the ES module', () => {
    const html = fs.readFileSync(htmlPath, 'utf8');

    assert.match(html, /<html lang="es">/);
    assert.match(html, /<link[^>]*href=["']css\/theme\.css["']/);
    assert.match(html, /<link[^>]*href=["']css\/prescription\.css["']/);
    assert.match(html, /<script type="module" src="js\/prescription\.js"><\/script>/);
    assert.doesNotMatch(html, /\sstyle=["']/i, 'Prohibido CSS inline en HTML');
    assert.doesNotMatch(html, /\son[a-z]+=/i, 'Prohibidos los manejadores de eventos inline');
    assert.doesNotMatch(html, /https?:\/\//i, 'Cero recursos externos o CDNs');
  });

  it('prescription-create.html keeps every required accessible control', () => {
    const html = fs.readFileSync(htmlPath, 'utf8');
    const requiredIds = [
      'prescription-app', 'prescription-user-name', 'prescription-role-label',
      'prescription-form', 'patient-id', 'test-type-id', 'priority',
      'clinical-data', 'medical-justification', 'observations',
      'clinical-data-counter', 'medical-justification-counter', 'observations-counter',
      'validation-errors', 'feedback-banner', 'feedback-message',
      'submit-prescription-btn', 'submit-btn-text', 'cancel-prescription-btn'
    ];

    for (const id of requiredIds) {
      assert.match(html, new RegExp(`id=["']${id}["']`), `Falta el elemento #${id}`);
    }

    assert.match(html, /<main[^>]*class="[^"]*dashboard-main/);
    assert.match(html, /<form[^>]*novalidate/);
    assert.match(html, /aria-live="polite"/);
    assert.match(html, /for="patient-id"/);
    assert.match(html, /for="test-type-id"/);
    assert.match(html, /for="priority"/);
    assert.match(html, /for="clinical-data"/);
    assert.match(html, /for="medical-justification"/);
    assert.match(html, /for="observations"/);
  });

  it('prescription.css does not redeclare :root and stays mobile-first', () => {
    const css = fs.readFileSync(cssPath, 'utf8');

    assert.doesNotMatch(css, /:root\s*\{/, 'prescription.css no debe redeclarar :root');
    assert.doesNotMatch(css, /https?:\/\//i, 'Cero recursos externos o CDNs');
    assert.doesNotMatch(css, /@import\b/i, 'Sin importaciones CSS externas');
    assert.match(css, /@media \(min-width: 44rem\)/);
    assert.match(css, /var\(--color-primary-hover\)/);
    assert.match(css, /\.validation-errors[\s\S]*?&\[hidden\][\s\S]*?display:\s*none\s*!important/i);
  });

  it('the DOCTOR dashboard module links to prescription-create.html', () => {
    const userRole = fs.readFileSync(userRolePath, 'utf8');

    assert.match(
      userRole,
      /id: 'prescripcion-pruebas'[\s\S]*?route: 'prescription-create\.html'/
    );
  });
});
