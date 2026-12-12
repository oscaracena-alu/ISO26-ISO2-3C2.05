/**
 * Unit Tests for StudyExecutionController (CU-MED-05)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 *
 * Test value design (MINIMAX):
 * - Equivalence classes: valid / invalid payload, missing token, unauthorized role,
 *   201 Created, 400, 401, 403, 404, 409, 500, network failure.
 * - Boundary values: appointmentId (0, 1), dicomStudyUid (1, 128, 129),
 *   incidentDescription (1, 2000, 2001), technicalNotes (0, 2000, 2001).
 * - Error guessing: whitespace-only incidentDescription/dicomStudyUid, "abc" appointmentId.
 * - Each choice: TC-WEB-01 to TC-WEB-06 from CU-MED-05 cliente-web issue (#65).
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import {
  StudyExecutionController
} from '../../main/resources/static/js/controllers/StudyExecutionController.js';

function jsonResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body
  };
}

describe('StudyExecutionController Unit Tests (CU-MED-05)', () => {
  let store;
  let mockView;
  let fetchCalls;
  let mockFetch;
  let controller;

  const validForm = {
    appointmentId: 5001,
    executedAt: '2026-12-01T10:50:00',
    hasIncidents: false,
    incidentDescription: '',
    technicalNotes: 'Protocolo estándar sin incidencias.',
    dicomStudyUid: '1.2.840.113619.2.55.3.604688119.868.1700000001.1'
  };

  beforeEach(() => {
    store = {};
    fetchCalls = [];

    mockView = {
      rendered: false,
      userHeader: null,
      readOnly: false,
      loadingHistory: [],
      validationErrors: null,
      successPayload: null,
      errorMessage: null,
      navigatedTo: null,
      resetCalled: false,
      submitHandler: null,
      logoutHandler: null,
      render() { this.rendered = true; },
      onSubmit(cb) { this.submitHandler = cb; },
      onLogout(cb) { this.logoutHandler = cb; },
      setUserHeader(name, role) { this.userHeader = { name, role }; },
      setReadOnly(ro) { this.readOnly = ro; },
      setLoading(loading) { this.loadingHistory.push(loading); },
      showValidationErrors(errs) { this.validationErrors = errs; },
      showSuccess(payload) { this.successPayload = payload; },
      showError(msg) { this.errorMessage = msg; },
      resetForm() { this.resetCalled = true; },
      navigateTo(route) { this.navigatedTo = route; }
    };

    mockFetch = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(201, {
        id: 7001,
        appointmentId: 5001,
        status: 'COMPLETED'
      });
    };

    const sessionStore = {
      getItem: (k) => (k in store ? store[k] : null),
      setItem: (k, v) => { store[k] = String(v); },
      removeItem: (k) => { delete store[k]; }
    };

    controller = new StudyExecutionController(mockView, {
      sessionStore,
      fetchFn: mockFetch,
      loginRoute: 'index.html'
    });
  });

  function loginAs(role = 'DOCTOR') {
    store.auth_token = 'jwt.doctor.token';
    store.user_role = role;
    store.user_name = 'Dr. López';
  }

  it('TC-WEB-01: submitExecution() sin token redirige a index.html sin petición HTTP', async () => {
    const result = await controller.submitExecution(5001, validForm);

    assert.equal(result, null);
    assert.equal(mockView.navigatedTo, 'index.html');
    assert.equal(fetchCalls.length, 0);
  });

  it('TC-WEB-02: validateExecution() válido con incidencia en límites devuelve valid=true', () => {
    const result = controller.validateExecution({
      appointmentId: 1,
      executedAt: '2026-12-01T10:50:00',
      hasIncidents: true,
      incidentDescription: 'A'.repeat(2000),
      technicalNotes: 'B'.repeat(2000),
      dicomStudyUid: '1'.repeat(128)
    });

    assert.equal(result.valid, true);
    assert.equal(result.errors.length, 0);
  });

  it('TC-WEB-03: validateExecution() con hasIncidents=true sin descripción devuelve valid=false', () => {
    const result = controller.validateExecution({
      ...validForm,
      hasIncidents: true,
      incidentDescription: '   '
    });

    assert.equal(result.valid, false);
    assert.ok(result.errors.some((e) => e.toLowerCase().includes('incidencia')));
  });

  it('TC-WEB-04: validateExecution() rechaza longitudes excedidas e identificadores/fechas inválidos', () => {
    const result = controller.validateExecution({
      appointmentId: 'abc',
      executedAt: undefined,
      hasIncidents: true,
      incidentDescription: 'I'.repeat(2001),
      technicalNotes: 'N'.repeat(2001),
      dicomStudyUid: '1'.repeat(129)
    });

    assert.equal(result.valid, false);
    assert.equal(result.errors.length, 5);

    const zeroId = controller.validateExecution({ ...validForm, appointmentId: 0, dicomStudyUid: '   ' });
    assert.equal(zeroId.valid, false);
    assert.equal(zeroId.errors.length, 2);
  });

  it('TC-WEB-05: submitExecution() exitoso 201 Created envía Bearer token y llama showSuccess', async () => {
    loginAs('DOCTOR');
    const formWithIncident = {
      ...validForm,
      hasIncidents: true,
      incidentDescription: 'Artefacto por movimiento.'
    };
    mockFetch = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(201, {
        id: 7001,
        appointmentId: 5001,
        status: 'COMPLETED_WITH_INCIDENTS'
      });
    };
    controller.fetchFn = mockFetch;

    const result = await controller.submitExecution(5001, formWithIncident);

    assert.equal(fetchCalls.length, 1);
    assert.equal(fetchCalls[0].url, '/api/v1/appointments/5001/execution');
    assert.equal(fetchCalls[0].options.method, 'POST');
    assert.equal(fetchCalls[0].options.headers.Authorization, 'Bearer jwt.doctor.token');
    assert.equal(result.status, 'COMPLETED_WITH_INCIDENTS');
    assert.equal(mockView.successPayload.id, 7001);
    assert.equal(mockView.resetCalled, true);
    assert.deepEqual(mockView.loadingHistory, [true, false]);
  });

  it('TC-WEB-06: submitExecution() maneja 409 Conflict y 403 Forbidden mostrando error', async () => {
    loginAs('DOCTOR');

    controller.fetchFn = async () => jsonResponse(409, { message: 'La cita ya está completada' });
    const res409 = await controller.submitExecution(5001, validForm);
    assert.equal(res409, null);
    assert.equal(mockView.errorMessage, 'La cita ya está completada');

    controller.fetchFn = async () => jsonResponse(403, {});
    const res403 = await controller.submitExecution(5001, validForm);
    assert.equal(res403, null);
    assert.match(mockView.errorMessage, /permisos/i);
  });

  it('submitExecution() maneja 401 limpiando sesión, 404, fallo de red y validación local fallida', async () => {
    loginAs('DOCTOR');

    const invalidRes = await controller.submitExecution(0, { ...validForm, appointmentId: 0 });
    assert.equal(invalidRes, null);
    assert.ok(mockView.validationErrors.length > 0);
    assert.equal(fetchCalls.length, 0);

    controller.fetchFn = async () => jsonResponse(404, {});
    await controller.submitExecution(999, { ...validForm, appointmentId: 999 });
    assert.match(mockView.errorMessage, /no existe/i);

    controller.fetchFn = async () => { throw new Error('Network down'); };
    await controller.submitExecution(5001, validForm);
    assert.match(mockView.errorMessage, /conexión/i);

    controller.fetchFn = async () => jsonResponse(401, {});
    await controller.submitExecution(5001, validForm);
    assert.equal(store.auth_token, undefined);
    assert.equal(mockView.navigatedTo, 'index.html');
  });

  it('init() verifica sesión, rol DOCTOR y enlaza envío', async () => {
    const noSession = await controller.init();
    assert.equal(noSession, false);
    assert.equal(mockView.rendered, true);
    assert.equal(mockView.navigatedTo, 'index.html');

    mockView.navigatedTo = null;
    loginAs('ADMISSION');
    const wrongRole = await controller.init();
    assert.equal(wrongRole, false);
    assert.equal(mockView.readOnly, true);

    loginAs('DOCTOR');
    mockView.readOnly = false;
    const ok = await controller.init();
    assert.equal(ok, true);
    assert.equal(mockView.userHeader.role, 'DOCTOR');
    assert.equal(typeof mockView.submitHandler, 'function');
    assert.equal(typeof mockView.logoutHandler, 'function');

    mockView.navigatedTo = null;
    mockView.logoutHandler();
    assert.equal(store.auth_token, undefined);
    assert.equal(store.user_role, undefined);
    assert.equal(mockView.navigatedTo, 'index.html');
  });
});
