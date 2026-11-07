/**
 * Unit Tests for LoginController
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Zero external dependencies.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { LoginController } from '../../main/resources/static/js/controllers/LoginController.js';

describe('LoginController Unit Tests', () => {
  let mockView;
  let sessionStorageStore;
  let controller;

  beforeEach(() => {
    // In-memory mock for sessionStorage
    sessionStorageStore = {};
    globalThis.sessionStorage = {
      getItem: (key) => sessionStorageStore[key] || null,
      setItem: (key, value) => { sessionStorageStore[key] = String(value); },
      removeItem: (key) => { delete sessionStorageStore[key]; },
      clear: () => { sessionStorageStore = {}; }
    };

    // Mock for LoginView
    mockView = {
      errorMessage: null,
      blockedMessage: null,
      navigatedRoute: null,
      loadingState: false,
      passwordCleared: false,

      showErrorMessage(msg) {
        this.errorMessage = msg;
      },
      showBlockedMessage(msg) {
        this.blockedMessage = msg;
      },
      navigateTo(route) {
        this.navigatedRoute = route;
      },
      setLoading(isLoading) {
        this.loadingState = isLoading;
      },
      clearPassword() {
        this.passwordCleared = true;
      }
    };

    controller = new LoginController(mockView, {
      apiEndpoint: '/api/v1/auth/login',
      roleRoutes: {
        DOCTOR: '#/doctor/dashboard',
        PATIENT: '#/patient/dashboard',
        ADMISSION: '#/admission/dashboard',
        ADMIN: '#/admin/dashboard'
      }
    });
  });

  it('Flow 3a: should show error and not call fetch if username or password is empty', async () => {
    let fetchCalled = false;
    globalThis.fetch = async () => {
      fetchCalled = true;
      return { ok: true };
    };

    await controller.handleLogin('', 'secret123');
    assert.equal(fetchCalled, false);
    assert.match(mockView.errorMessage, /introduzca su usuario y su contraseña/i);

    await controller.handleLogin('doctor.garcia', '');
    assert.equal(fetchCalled, false);
    assert.match(mockView.errorMessage, /introduzca su usuario y su contraseña/i);
  });

  it('Main Flow: should authenticate successfully, store session and navigate to role route', async () => {
    const mockResponsePayload = {
      token: 'jwt.sample.token.123',
      role: 'DOCTOR',
      name: 'Dr. Carlos García'
    };

    let requestedUrl = null;
    let requestedOptions = null;

    globalThis.fetch = async (url, options) => {
      requestedUrl = url;
      requestedOptions = options;
      return {
        ok: true,
        status: 200,
        json: async () => mockResponsePayload
      };
    };

    await controller.handleLogin('doctor.garcia', 'secret123');

    assert.equal(requestedUrl, '/api/v1/auth/login');
    assert.equal(requestedOptions.method, 'POST');
    assert.deepEqual(JSON.parse(requestedOptions.body), {
      username: 'doctor.garcia',
      password: 'secret123'
    });

    assert.equal(sessionStorage.getItem('auth_token'), 'jwt.sample.token.123');
    assert.equal(sessionStorage.getItem('user_role'), 'DOCTOR');
    assert.equal(sessionStorage.getItem('user_name'), 'Dr. Carlos García');

    assert.equal(mockView.navigatedRoute, '#/doctor/dashboard');
    assert.equal(mockView.errorMessage, null);
  });

  it('Flow 4a: should handle 401 Unauthorized, display error and clear password', async () => {
    globalThis.fetch = async () => ({
      ok: false,
      status: 401,
      json: async () => ({ message: 'Credenciales no válidas' })
    });

    await controller.handleLogin('doctor.garcia', 'bad_pass');

    assert.match(mockView.errorMessage, /credenciales no válidas/i);
    assert.equal(mockView.passwordCleared, true);
    assert.equal(mockView.navigatedRoute, null);
    assert.equal(sessionStorage.getItem('auth_token'), null);
  });

  it('Flow 5a: should handle 403 Forbidden and show blocked message', async () => {
    globalThis.fetch = async () => ({
      ok: false,
      status: 403,
      json: async () => ({ message: 'Cuenta inactiva o bloqueada' })
    });

    await controller.handleLogin('usuario.bloqueado', 'pass');

    assert.match(mockView.blockedMessage, /inactiva o bloqueada/i);
    assert.equal(mockView.navigatedRoute, null);
  });

  it('Connectivity error: should catch network failure and display connectivity error', async () => {
    globalThis.fetch = async () => {
      throw new TypeError('Failed to fetch');
    };

    await controller.handleLogin('doctor.garcia', 'secret123');

    assert.match(mockView.errorMessage, /error de conectividad/i);
    assert.equal(mockView.loadingState, false);
  });
});
