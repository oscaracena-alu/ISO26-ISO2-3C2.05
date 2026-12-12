/**
 * Unit Tests for ImagingViewerController (CU-MED-07 cliente-web)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 *
 * Test value design (MINIMAX):
 * - Equivalence classes: valid / invalid identifiers, missing token, unauthorized role,
 *   200 with studies / empty list, 200 detail, 401, 403, 404, 502, network failure.
 * - Boundary values: patientId (0, 1), studyUid (0, 1, 128, 129 chars).
 * - Error guessing: whitespace-only studyUid, "abc" patientId, non-array payload.
 * - Each choice: TC-WEB-01 to TC-WEB-06 from CU-MED-07 cliente-web issue (#69).
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import {
  ImagingViewerController
} from '../../main/resources/static/js/controllers/ImagingViewerController.js';

function jsonResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body
  };
}

const VALID_UID = '1.2.840.113619.2.55.3.604688119.868.1700000001.1';

const STUDIES = [
  {
    studyUid: VALID_UID,
    appointmentId: 5001,
    prescriptionId: 1001,
    testTypeName: 'Angio-TAC Torácico',
    studyDate: '2026-12-01T10:50:00',
    reportId: 8001,
    reportStatus: 'SIGNED',
    reportSummary: 'Sin signos de tromboembolismo pulmonar agudo.',
    dicomImageCount: 124
  },
  {
    studyUid: '1.2.840.113619.2.55.3.604688119.868.1700000002.1',
    appointmentId: 5002,
    prescriptionId: 1002,
    testTypeName: 'Radiografía de tórax',
    studyDate: '2026-11-15T09:30:00',
    reportId: 8002,
    reportStatus: 'PENDING',
    reportSummary: 'Pendiente de validación.',
    dicomImageCount: 1
  }
];

const DICOM_DETAIL = {
  studyUid: VALID_UID,
  patientId: 101,
  modality: 'CT',
  seriesCount: 3,
  instanceUrls: [
    `/api/v1/pacs/wado?studyUid=${VALID_UID}&instance=1`
  ],
  reportText: 'Estudio angio-TAC torácico sin defectos de repleción...',
  signedBy: 'dr.martinez',
  signedAt: '2026-12-01T14:20:00Z'
};

describe('ImagingViewerController Unit Tests (CU-MED-07)', () => {
  let store;
  let mockView;
  let fetchCalls;
  let mockFetch;
  let controller;

  beforeEach(() => {
    store = {};
    fetchCalls = [];

    mockView = {
      rendered: false,
      userHeader: null,
      readOnly: false,
      loadingHistory: [],
      validationErrors: [],
      clearedValidation: 0,
      renderedStudies: null,
      renderedDetail: null,
      detailHidden: 0,
      errorMessage: null,
      navigatedTo: null,
      searchHandler: null,
      selectHandler: null,
      closeHandler: null,
      logoutHandler: null,
      render() { this.rendered = true; },
      onSearch(cb) { this.searchHandler = cb; },
      onSelectStudy(cb) { this.selectHandler = cb; },
      onCloseDetail(cb) { this.closeHandler = cb; },
      onLogout(cb) { this.logoutHandler = cb; },
      setUserHeader(name, role) { this.userHeader = { name, role }; },
      setReadOnly(ro) { this.readOnly = ro; },
      setLoading(loading) { this.loadingHistory.push(loading); },
      showValidationError(msg) { this.validationErrors.push(msg); },
      clearValidationError() { this.clearedValidation += 1; },
      showError(msg) { this.errorMessage = msg; },
      renderStudies(studies) { this.renderedStudies = studies; },
      renderDicomViewer(detail) { this.renderedDetail = detail; },
      hideDetail() { this.detailHidden += 1; },
      navigateTo(route) { this.navigatedTo = route; }
    };

    mockFetch = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(200, STUDIES);
    };

    const sessionStore = {
      getItem: (k) => (k in store ? store[k] : null),
      setItem: (k, v) => { store[k] = String(v); },
      removeItem: (k) => { delete store[k]; }
    };

    controller = new ImagingViewerController(mockView, {
      sessionStore,
      fetchFn: mockFetch,
      loginRoute: 'index.html'
    });
  });

  function loginAs(role = 'DOCTOR') {
    store.auth_token = 'jwt.doctor.token';
    store.user_role = role;
    store.user_name = 'Dr. García';
  }

  it('TC-WEB-01: loadPatientStudies() sin token redirige a index.html sin petición HTTP', async () => {
    const result = await controller.loadPatientStudies(101);

    assert.equal(result, null);
    assert.equal(mockView.navigatedTo, 'index.html');
    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.renderedStudies, null);
  });

  it('TC-WEB-01b: token vacío se trata como sesión ausente y redirige sin fetch', async () => {
    store.auth_token = '';
    store.token = '';

    const result = await controller.loadPatientStudies(101);

    assert.equal(result, null);
    assert.equal(mockView.navigatedTo, 'index.html');
    assert.equal(fetchCalls.length, 0);
  });

  it('TC-WEB-02: loadPatientStudies() con patientId inválido (0, "", "abc") no hace fetch y valida', async () => {
    loginAs();

    for (const invalid of [0, '', 'abc', -5, null, undefined, '   ', NaN]) {
      const result = await controller.loadPatientStudies(invalid);
      assert.equal(result, null, `patientId=${String(invalid)} debe rechazarse`);
    }

    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.validationErrors.length, 8);
    assert.ok(mockView.validationErrors.every((msg) => /paciente/i.test(msg)));
  });

  it('TC-WEB-03: loadPatientStudies() 200 con 2 estudios y 200 con [] renderiza listado o estado vacío', async () => {
    loginAs();

    const withStudies = await controller.loadPatientStudies(101);
    assert.equal(fetchCalls.length, 1);
    assert.equal(fetchCalls[0].url, '/api/v1/patients/101/imaging-studies');
    assert.equal(fetchCalls[0].options.method, 'GET');
    assert.equal(fetchCalls[0].options.headers.Authorization, 'Bearer jwt.doctor.token');
    assert.deepEqual(withStudies, STUDIES);
    assert.deepEqual(mockView.renderedStudies, STUDIES);

    controller.fetchFn = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(200, []);
    };
    const empty = await controller.loadPatientStudies('102');
    assert.deepEqual(empty, []);
    assert.deepEqual(mockView.renderedStudies, []);
    assert.equal(fetchCalls[1].url, '/api/v1/patients/102/imaging-studies');

    // Non-array payload degrades to an empty list instead of throwing.
    controller.fetchFn = async () => jsonResponse(200, { unexpected: true });
    const degraded = await controller.loadPatientStudies(103);
    assert.deepEqual(degraded, []);
    assert.equal(mockView.clearedValidation, 3);
  });

  it('TC-WEB-04: loadDicomStudy() con studyUid inválido ("", "   ", 129 chars) no hace fetch y valida', async () => {
    loginAs();

    for (const invalid of ['', '   ', '1'.repeat(129)]) {
      const result = await controller.loadDicomStudy(invalid);
      assert.equal(result, null, `studyUid de longitud ${invalid.length} debe rechazarse`);
    }

    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.validationErrors.length, 3);
    assert.ok(mockView.validationErrors.every((msg) => /estudio/i.test(msg)));

    // Adjacent boundaries are accepted (1 and 128 characters).
    assert.equal(controller.validateStudyUid('1'), null);
    assert.equal(controller.validateStudyUid('1'.repeat(128)), null);
  });

  it('TC-WEB-05: loadDicomStudy() 200 OK envía Bearer y renderiza metadatos, informe y visor', async () => {
    loginAs();
    controller.fetchFn = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(200, DICOM_DETAIL);
    };

    const detail = await controller.loadDicomStudy(` ${VALID_UID} `);

    assert.equal(fetchCalls.length, 1);
    assert.equal(
      fetchCalls[0].url,
      `/api/v1/imaging-studies/${encodeURIComponent(VALID_UID)}/dicom`
    );
    assert.equal(fetchCalls[0].options.headers.Authorization, 'Bearer jwt.doctor.token');
    assert.deepEqual(detail, DICOM_DETAIL);
    assert.deepEqual(mockView.renderedDetail, DICOM_DETAIL);
    assert.equal(controller.currentStudy, DICOM_DETAIL);
    assert.deepEqual(mockView.loadingHistory, [true, false]);

    // Exact sample UID from the issue's test design.
    const shortDetail = await controller.loadDicomStudy('1.2.840.1');
    assert.equal(fetchCalls[1].url, '/api/v1/imaging-studies/1.2.840.1/dicom');
    assert.deepEqual(shortDetail, DICOM_DETAIL);
  });

  it('TC-WEB-06: loadDicomStudy() maneja 401 (redirige), 404 y 502 (mensajes descriptivos)', async () => {
    loginAs();

    controller.fetchFn = async () => jsonResponse(401, {});
    const unauthorized = await controller.loadDicomStudy(VALID_UID);
    assert.equal(unauthorized, null);
    assert.equal(store.auth_token, undefined);
    assert.equal(store.user_role, undefined);
    assert.equal(mockView.navigatedTo, 'index.html');

    loginAs();
    mockView.navigatedTo = null;

    controller.fetchFn = async () => jsonResponse(404, { message: 'Estudio no encontrado' });
    const notFound = await controller.loadDicomStudy(VALID_UID);
    assert.equal(notFound, null);
    assert.equal(mockView.errorMessage, 'Estudio no encontrado');

    controller.fetchFn = async () => jsonResponse(502, {});
    const pacsDown = await controller.loadDicomStudy(VALID_UID);
    assert.equal(pacsDown, null);
    assert.match(mockView.errorMessage, /PACS/i);
  });

  it('loadPatientStudies()/loadDicomStudy() manejan 403, error de red y cuerpos no JSON', async () => {
    loginAs();

    controller.fetchFn = async () => jsonResponse(403, {});
    await controller.loadPatientStudies(101);
    assert.match(mockView.errorMessage, /permisos/i);

    controller.fetchFn = async () => {
      throw new Error('Network down');
    };
    await controller.loadPatientStudies(101);
    assert.match(mockView.errorMessage, /conexión/i);

    controller.fetchFn = async () => jsonResponse(502, null);
    await controller.loadDicomStudy(VALID_UID);
    assert.match(mockView.errorMessage, /PACS/i);

    // json() throws: the controller must not propagate the failure.
    controller.fetchFn = async () => ({
      ok: false,
      status: 400,
      json: async () => { throw new Error('Malformed JSON'); }
    });
    await controller.loadDicomStudy(VALID_UID);
    assert.match(mockView.errorMessage, /no son válidos/i);

    controller.fetchFn = async () => {
      throw new Error('Network down');
    };
    await controller.loadDicomStudy(VALID_UID);
    assert.match(mockView.errorMessage, /estudio DICOM/i);
  });

  it('loadPatientStudies() cubre 401 y mensajes por defecto 404/500; loadDicomStudy() sin sesión', async () => {
    loginAs();

    controller.fetchFn = async () => jsonResponse(401, {});
    const unauthorized = await controller.loadPatientStudies(101);
    assert.equal(unauthorized, null);
    assert.equal(store.auth_token, undefined);
    assert.equal(mockView.navigatedTo, 'index.html');

    loginAs();
    mockView.navigatedTo = null;

    controller.fetchFn = async () => jsonResponse(404, null);
    await controller.loadPatientStudies(101);
    assert.match(mockView.errorMessage, /no se ha encontrado/i);

    controller.fetchFn = async () => jsonResponse(500, null);
    await controller.loadPatientStudies(101);
    assert.match(mockView.errorMessage, /no se ha podido completar/i);

    store = {};
    mockView.navigatedTo = null;
    const noSession = await controller.loadDicomStudy(VALID_UID);
    assert.equal(noSession, null);
    assert.equal(mockView.navigatedTo, 'index.html');
  });

  it('parsePatientId() y isDoctorRole() cubren límites y normalización de rol', () => {
    assert.deepEqual(controller.parsePatientId(1), { valid: true, value: 1, error: null });
    assert.equal(controller.parsePatientId('0007').value, 7);
    assert.equal(controller.parsePatientId(0).valid, false);
    assert.equal(controller.parsePatientId('1.5').valid, false);
    assert.equal(controller.parsePatientId('1e3').valid, false);
    assert.equal(controller.parsePatientId(Number.MAX_SAFE_INTEGER + 1).valid, false);

    assert.equal(controller.isDoctorRole('DOCTOR'), true);
    assert.equal(controller.isDoctorRole(' role_doctor '), true);
    assert.equal(controller.isDoctorRole('Médico'), true);
    assert.equal(controller.isDoctorRole('ADMISSION'), false);
    assert.equal(controller.isDoctorRole(null), false);
    assert.equal(controller.isDoctorRole(undefined), false);
  });

  it('init() verifica sesión, rol DOCTOR, enlaza callbacks y gestiona logout/cierre', async () => {
    const noSession = await controller.init();
    assert.equal(noSession, false);
    assert.equal(mockView.rendered, true);
    assert.equal(mockView.navigatedTo, 'index.html');

    mockView.navigatedTo = null;
    loginAs('ADMISSION');
    const wrongRole = await controller.init();
    assert.equal(wrongRole, false);
    assert.equal(mockView.readOnly, true);
    assert.match(mockView.errorMessage, /permisos/i);
    assert.deepEqual(mockView.userHeader, { name: 'Dr. García', role: 'ADMISSION' });

    loginAs('DOCTOR');
    mockView.readOnly = false;
    const ok = await controller.init();
    assert.equal(ok, true);
    assert.deepEqual(mockView.userHeader, { name: 'Dr. García', role: 'DOCTOR' });
    assert.equal(typeof mockView.searchHandler, 'function');
    assert.equal(typeof mockView.selectHandler, 'function');
    assert.equal(typeof mockView.closeHandler, 'function');
    assert.equal(typeof mockView.logoutHandler, 'function');

    // Wired callbacks delegate to the controller operations.
    controller.fetchFn = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(200, STUDIES);
    };
    await mockView.searchHandler(101);
    assert.equal(fetchCalls[0].url, '/api/v1/patients/101/imaging-studies');

    controller.fetchFn = async (url, options) => {
      fetchCalls.push({ url, options });
      return jsonResponse(200, DICOM_DETAIL);
    };
    await mockView.selectHandler(VALID_UID);
    assert.equal(mockView.renderedDetail, DICOM_DETAIL);

    mockView.closeHandler();
    assert.equal(controller.currentStudy, null);
    assert.equal(mockView.detailHidden, 1);

    mockView.logoutHandler();
    assert.equal(store.auth_token, undefined);
    assert.equal(mockView.navigatedTo, 'index.html');
  });
});
