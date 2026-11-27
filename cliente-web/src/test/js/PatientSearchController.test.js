/**
 * Unit Tests for PatientSearchController (CU-ADM-10)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Implements MINIMAX criteria: Equivalence classes, Boundary values, Error-Guessing.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { PatientSearchController } from '../../main/resources/static/js/controllers/PatientSearchController.js';

describe('PatientSearchController Unit Tests (MINIMAX Criteria)', () => {
  let sessionStorageStore;
  let mockSessionStore;
  let mockView;
  let fetchCalls;
  let controller;

  const samplePatients = [
    {
      id: 1,
      dni: '12345678Z',
      sip: '12345678',
      firstName: 'Juan',
      lastName: 'Pérez García',
      birthDate: '1985-05-15',
      gender: 'MALE',
      phone: '+34600112233',
      active: true
    }
  ];

  const sampleDetail = {
    ...samplePatients[0],
    email: 'juan.perez@example.com',
    address: 'Calle Mayor 12',
    createdAt: '2026-11-07T12:00:00Z',
    updatedAt: '2026-11-10T09:30:00Z'
  };

  beforeEach(() => {
    sessionStorageStore = {
      auth_token: 'mock.jwt.token',
      user_role: 'ADMISSION',
      user_name: 'Ana Admisión'
    };

    mockSessionStore = {
      getItem: (key) => sessionStorageStore[key] || null,
      setItem: (key, val) => { sessionStorageStore[key] = String(val); },
      removeItem: (key) => { delete sessionStorageStore[key]; }
    };

    fetchCalls = [];

    mockView = {
      navigatedRoute: null,
      renderedList: null,
      emptyStateMsg: null,
      detailModalData: null,
      errorMessages: [],
      fieldError: null,
      loadingStates: [],
      headerInfo: null,
      cleared: false,
      render: () => {},
      setUserHeader: (name, role) => { mockView.headerInfo = { name, role }; },
      navigateTo: (route) => { mockView.navigatedRoute = route; },
      renderPatientList: (list) => { mockView.renderedList = list; },
      renderEmptyState: (msg) => { mockView.emptyStateMsg = msg; },
      renderPatientDetailModal: (data) => { mockView.detailModalData = data; },
      showErrorMessage: (msg) => { mockView.errorMessages.push(msg); },
      hideErrorMessage: () => {},
      showFieldError: (msg, field) => { mockView.fieldError = { msg, field }; },
      clearFieldErrors: () => { mockView.fieldError = null; },
      setLoading: (state) => { mockView.loadingStates.push(state); },
      clearFilters: () => { mockView.cleared = true; },
      getFilterValues: () => ({ dni: '', sip: '', name: '', birthDate: '', active: '' })
    };
  });

  it('TC-WEB-01: checkAuthorization permite acceso con rol ADMISSION, DOCTOR o ADMIN', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: true, status: 200, json: async () => [] })
    });

    const allowed = await controller.init();
    assert.equal(allowed, true);
    assert.equal(mockView.navigatedRoute, null);
    assert.deepEqual(mockView.headerInfo, { name: 'Ana Admisión', role: 'ADMISSION' });
  });

  it('TC-WEB-02: checkAuthorization redirige a index.html si no hay token en sessionStorage', () => {
    delete sessionStorageStore.auth_token;
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({})
    });

    const allowed = controller.checkAuthorization();
    assert.equal(allowed, false);
    assert.equal(mockView.navigatedRoute, 'index.html');
  });

  it('TC-WEB-03: checkAuthorization redirige a dashboard.html si el rol es PATIENT', () => {
    sessionStorageStore.user_role = 'PATIENT';
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({})
    });

    const allowed = controller.checkAuthorization();
    assert.equal(allowed, false);
    assert.equal(mockView.navigatedRoute, 'dashboard.html');
    assert.ok(mockView.errorMessages[0].includes('Acceso restringido'));
  });

  it('TC-WEB-04: handleSearch envía query params con Bearer JWT y renderiza filas', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async (url, options) => {
        fetchCalls.push({ url, options });
        return { ok: true, status: 200, json: async () => samplePatients };
      }
    });

    await controller.handleSearch({ name: 'Pérez', active: 'true' });

    assert.equal(fetchCalls.length, 1);
    assert.ok(fetchCalls[0].url.includes('name=P%C3%A9rez'));
    assert.ok(fetchCalls[0].url.includes('active=true'));
    assert.equal(fetchCalls[0].options.headers.Authorization, 'Bearer mock.jwt.token');
    assert.deepEqual(mockView.renderedList, samplePatients);
    assert.deepEqual(mockView.loadingStates, [true, false]);
  });

  it('TC-WEB-05: handleSearch sin coincidencias activa renderEmptyState', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: true, status: 200, json: async () => [] })
    });

    await controller.handleSearch({});
    assert.equal(mockView.emptyStateMsg, 'No se encontraron pacientes coincidentes.');
  });

  it('TC-WEB-06: handleSearch bloquea fecha de nacimiento futura y DNI inválido sin llamar a fetch', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async (url) => {
        fetchCalls.push({ url });
        return { ok: true, status: 200, json: async () => [] };
      }
    });

    const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
    await controller.handleSearch({ birthDate: tomorrow });
    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.fieldError.field, 'birthDate');

    await controller.handleSearch({ birthDate: '15/05/1985' });
    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.fieldError.field, 'birthDate');

    await controller.handleSearch({ birthDate: '2026-02-30' });
    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.fieldError.field, 'birthDate');

    await controller.handleSearch({ dni: '1234Z' });
    assert.equal(fetchCalls.length, 0);
    assert.equal(mockView.fieldError.field, 'dni');
  });

  it('TC-WEB-07: handleSearch intercepta error de red y restaura estado de carga', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => {
        throw new TypeError('Failed to fetch');
      }
    });

    await controller.handleSearch({ name: 'Juan' });
    assert.ok(mockView.errorMessages[0].includes('Sin conexión'));
    assert.deepEqual(mockView.loadingStates, [true, false]);
  });

  it('TC-WEB-08: handleViewPatientDetail invoca GET /api/v1/patients/1 y abre el modal', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async (url, options) => {
        fetchCalls.push({ url, options });
        return { ok: true, status: 200, json: async () => sampleDetail };
      }
    });

    await controller.handleViewPatientDetail(1);
    assert.equal(fetchCalls[0].url, '/api/v1/patients/1');
    assert.deepEqual(mockView.detailModalData, sampleDetail);
  });

  it('TC-WEB-09: handleViewPatientDetail maneja 404 Not Found y 500 Internal Error', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: false, status: 404, json: async () => ({}) })
    });

    await controller.handleViewPatientDetail(9999);
    assert.equal(mockView.errorMessages[0], 'Paciente no encontrado.');

    controller.fetchFn = async () => ({ ok: false, status: 500, json: async () => ({}) });
    await controller.handleViewPatientDetail(1);
    assert.ok(mockView.errorMessages[1].includes('Error al obtener los detalles'));
  });

  it('TC-WEB-10: handleClearFilters y manejo de 401/403', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: false, status: 401, json: async () => ({}) })
    });

    controller.handleClearFilters();
    assert.equal(mockView.cleared, true);

    await controller.handleSearch({});
    assert.equal(sessionStorageStore.auth_token, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html?expired=1');

    sessionStorageStore.auth_token = 'mock.jwt.token';
    controller.fetchFn = async () => ({ ok: false, status: 403, json: async () => ({}) });
    await controller.handleSearch({});
    assert.ok(mockView.errorMessages[0].includes('Acceso denegado'));
  });

  it('handleSearch cubre 400 Bad Request, 500, todos los filtros y bloqueo por isLoading', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async (url) => {
        fetchCalls.push({ url });
        return { ok: false, status: 400, json: async () => ({ message: 'DNI inválido' }) };
      }
    });

    await controller.handleSearch({
      dni: '12345678z',
      sip: '12345678',
      name: 'Juan',
      birthDate: '1985-05-15',
      active: 'false'
    });
    assert.ok(fetchCalls[0].url.includes('dni=12345678Z'));
    assert.ok(fetchCalls[0].url.includes('sip=12345678'));
    assert.ok(fetchCalls[0].url.includes('birthDate=1985-05-15'));
    assert.ok(fetchCalls[0].url.includes('active=false'));
    assert.equal(mockView.errorMessages[0], 'DNI inválido');

    controller.fetchFn = async () => ({ ok: false, status: 500, json: async () => ({}) });
    await controller.handleSearch({});
    assert.ok(mockView.errorMessages[1].includes('Error en el servidor'));

    controller.isLoading = true;
    await controller.handleSearch({});
    assert.equal(fetchCalls.length, 1);
  });

  it('handleViewPatientDetail cubre 401, 403, error de red y callback desde renderPatientList', async () => {
    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: true, status: 200, json: async () => samplePatients })
    });

    let capturedCallback = null;
    mockView.renderPatientList = (_list, cb) => { capturedCallback = cb; };
    await controller.handleSearch({});

    controller.fetchFn = async () => ({ ok: false, status: 403, json: async () => ({}) });
    await capturedCallback(1);
    assert.ok(mockView.errorMessages[0].includes('Acceso denegado'));

    controller.fetchFn = async () => { throw new TypeError('Network fail'); };
    await controller.handleViewPatientDetail(1);
    assert.ok(mockView.errorMessages[1].includes('Sin conexión'));

    controller.fetchFn = async () => ({ ok: false, status: 401, json: async () => ({}) });
    await controller.handleViewPatientDetail(1);
    assert.equal(mockView.navigatedRoute, 'index.html?expired=1');
  });

  it('Eventos DOM (_bindEvents) y handleLogout funcionan correctamente', async () => {
    const listeners = {};
    const makeEmitter = () => ({
      addEventListener: (ev, fn) => { listeners[ev] = listeners[ev] || []; listeners[ev].push(fn); }
    });
    const docListeners = {};
    globalThis.document = {
      addEventListener: (ev, fn) => { docListeners[ev] = fn; }
    };

    const formListeners = {};
    mockView.form = { addEventListener: (ev, fn) => { formListeners[ev] = fn; } };
    mockView.nameInput = makeEmitter();
    mockView.clearBtn = { addEventListener: (_ev, fn) => { mockView._onClear = fn; } };
    mockView.logoutBtn = { addEventListener: (_ev, fn) => { mockView._onLogout = fn; } };
    mockView.closeModalBtn = { addEventListener: (_ev, fn) => { mockView._onClose1 = fn; } };
    mockView.closeModalFooterBtn = { addEventListener: (_ev, fn) => { mockView._onClose2 = fn; } };
    mockView.modal = { hidden: false, addEventListener: (_ev, fn) => { mockView._onBackdrop = fn; } };
    let closedCount = 0;
    mockView.closeDetailModal = () => { closedCount++; };

    controller = new PatientSearchController(mockView, {
      sessionStore: mockSessionStore,
      fetchFn: async () => ({ ok: true, status: 200, json: async () => [] })
    });

    await controller.init();
    await formListeners.submit({ preventDefault: () => {} });
    mockView._onClear();
    mockView._onClose1();
    mockView._onClose2();
    mockView._onBackdrop({ target: mockView.modal });
    docListeners.keydown({ key: 'Escape' });
    assert.equal(closedCount, 4);

    mockView._onLogout();
    assert.equal(sessionStorageStore.auth_token, undefined);
    assert.equal(mockView.navigatedRoute, 'index.html');
  });
});
