/**
 * Unit Tests for DashboardController
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Zero external dependencies.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { DashboardController } from '../../main/resources/static/js/controllers/DashboardController.js';
import { UserRole, formatExpiration } from '../../main/resources/static/js/models/UserRole.js';

describe('DashboardController Unit Tests', () => {
  let mockView;
  let sessionStorageStore;
  let controller;
  let onLogoutCalled;

  // Helper to create synthetic JWT token with specific expiration
  function createJwt(issuedAt, expiresAt) {
    const header = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64url');
    const payload = Buffer.from(
      JSON.stringify({
        sub: 'doctor.garcia',
        role: 'DOCTOR',
        name: 'Dr. Carlos García',
        iat: issuedAt,
        exp: expiresAt
      })
    ).toString('base64url');
    return `${header}.${payload}.mockSignature`;
  }

  beforeEach(() => {
    sessionStorageStore = {};
    globalThis.sessionStorage = {
      getItem: (key) => sessionStorageStore[key] || null,
      setItem: (key, value) => { sessionStorageStore[key] = String(value); },
      removeItem: (key) => { delete sessionStorageStore[key]; },
      clear: () => { sessionStorageStore = {}; }
    };

    onLogoutCalled = false;
    mockView = {
      rendered: false,
      visibleState: false,
      navigatedRoute: null,
      updatedData: null,
      logoutConfirmResult: true,
      logoutHandler: null,

      render() {
        this.rendered = true;
      },
      onLogoutClick(handler) {
        this.logoutHandler = handler;
      },
      update(data) {
        this.updatedData = data;
      },
      confirmLogout() {
        return this.logoutConfirmResult;
      },
      navigateTo(route) {
        this.navigatedRoute = route;
      },
      setVisible(visible) {
        this.visibleState = visible;
      }
    };

    controller = new DashboardController(mockView, {
      sessionStore: globalThis.sessionStorage,
      loginRoute: 'index.html',
      onLogout: () => {
        onLogoutCalled = true;
      }
    });
  });

  it('init() should render view, attach logout listener and load session', () => {
    const token = createJwt(1700000000, 1700003600);
    sessionStorage.setItem('auth_token', token);
    sessionStorage.setItem('user_role', 'DOCTOR');
    sessionStorage.setItem('user_name', 'Dr. Carlos García');

    const loaded = controller.init();

    assert.equal(mockView.rendered, true);
    assert.notEqual(mockView.logoutHandler, null);
    assert.equal(loaded, true);
    assert.equal(mockView.visibleState, true);
  });

  it('should redirect and hide view if no auth token is stored in session', () => {
    const loaded = controller.loadDashboard();

    assert.equal(loaded, false);
    assert.equal(mockView.visibleState, false);
    assert.equal(onLogoutCalled, true);
    assert.equal(mockView.updatedData, null);
  });

  it('should correctly load and format dashboard data for DOCTOR', () => {
    // 2026-11-14 12:30:00 UTC -> epoch seconds: 1794659400
    const fixedExpSeconds = 1794659400;
    const token = createJwt(fixedExpSeconds - 3600, fixedExpSeconds);
    sessionStorage.setItem('auth_token', token);
    sessionStorage.setItem('user_role', 'DOCTOR');
    sessionStorage.setItem('user_name', 'Dr. Carlos García');

    const loaded = controller.loadDashboard();

    assert.equal(loaded, true);
    assert.equal(mockView.visibleState, true);
    assert.notEqual(mockView.updatedData, null);

    const data = mockView.updatedData;
    assert.equal(data.name, 'Dr. Carlos García');
    assert.equal(data.rawRole, 'DOCTOR');
    assert.equal(data.role.key, 'DOCTOR');
    assert.equal(data.role.displayName, 'Médico');
    assert.equal(data.role.modules.length, 5);

    const moduleTitles = data.role.modules.map((m) => m.title);
    assert.deepEqual(moduleTitles, [
      'Prescripción de pruebas',
      'Realización de pruebas',
      'Seguimiento periódico',
      'Informes clínicos',
      'Estadísticas'
    ]);
    const dicomModule = data.role.modules.find((m) => m.id === 'informes-clinicos');
    assert.equal(dicomModule.route, 'imaging-viewer.html');
    assert.match(data.formattedExpiration, /\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}/);
  });

  it('should load correct modules for PATIENT, ADMISSION and ADMIN roles', () => {
    const token = createJwt(1700000000, 1700003600);
    sessionStorage.setItem('auth_token', token);

    // PATIENT
    sessionStorage.setItem('user_role', 'PATIENT');
    controller.loadDashboard();
    assert.equal(mockView.updatedData.role.displayName, 'Paciente');
    assert.equal(mockView.updatedData.role.modules[0].title, 'Mis citas');

    // ADMISSION
    sessionStorage.setItem('user_role', 'ADMISSION');
    controller.loadDashboard();
    assert.equal(mockView.updatedData.role.displayName, 'Admisión');
    assert.equal(mockView.updatedData.role.modules[0].title, 'Maestro de pacientes');

    // ADMIN
    sessionStorage.setItem('user_role', 'ADMIN');
    controller.loadDashboard();
    assert.equal(mockView.updatedData.role.displayName, 'Administrador');
    assert.equal(mockView.updatedData.role.modules[0].title, 'Configuración');
  });

  it('should handle UNKNOWN role gracefully with fallback modules', () => {
    const token = createJwt(1700000000, 1700003600);
    sessionStorage.setItem('auth_token', token);
    sessionStorage.setItem('user_role', 'UNRECOGNIZED_ROLE');

    controller.loadDashboard();

    assert.equal(mockView.updatedData.role.key, 'UNKNOWN');
    assert.equal(mockView.updatedData.role.displayName, 'Rol desconocido');
    assert.equal(mockView.updatedData.role.modules.length, 1);
    assert.equal(mockView.updatedData.role.modules[0].title, 'Módulos no disponibles');
  });

  it('should clear session and trigger logout when user confirms logout', () => {
    sessionStorage.setItem('auth_token', 'valid.token');
    sessionStorage.setItem('user_role', 'DOCTOR');
    sessionStorage.setItem('user_name', 'Dr. Carlos');

    mockView.logoutConfirmResult = true;
    controller.handleLogout();

    assert.equal(sessionStorage.getItem('auth_token'), null);
    assert.equal(sessionStorage.getItem('user_role'), null);
    assert.equal(sessionStorage.getItem('user_name'), null);
    assert.equal(mockView.visibleState, false);
    assert.equal(onLogoutCalled, true);
  });

  it('should NOT clear session if user cancels logout confirmation', () => {
    sessionStorage.setItem('auth_token', 'valid.token');
    sessionStorage.setItem('user_role', 'DOCTOR');

    mockView.logoutConfirmResult = false;
    controller.handleLogout();

    assert.equal(sessionStorage.getItem('auth_token'), 'valid.token');
    assert.equal(sessionStorage.getItem('user_role'), 'DOCTOR');
    assert.equal(onLogoutCalled, false);
  });

  it('should navigate to index.html on logout when onLogout callback is not provided', () => {
    const standaloneController = new DashboardController(mockView, {
      sessionStore: globalThis.sessionStorage
    });
    sessionStorage.setItem('auth_token', 'valid.token');
    mockView.logoutConfirmResult = true;

    standaloneController.handleLogout();

    assert.equal(sessionStorage.getItem('auth_token'), null);
    assert.equal(mockView.navigatedRoute, 'index.html');
  });

  it('formatExpiration should handle invalid tokens and missing expiration gracefully', () => {
    assert.equal(formatExpiration(''), 'No especificada');
    assert.equal(formatExpiration(null), 'No especificada');
    assert.equal(formatExpiration('invalid.token'), 'No especificada');

    const tokenWithoutExp = Buffer.from('{}').toString('base64url') + '.' +
      Buffer.from(JSON.stringify({ sub: 'user' })).toString('base64url') + '.sig';
    assert.equal(formatExpiration(tokenWithoutExp), 'No especificada');
  });
});
