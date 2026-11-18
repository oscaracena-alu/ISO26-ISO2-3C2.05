
/**
 * Unit Tests for TestTypeCatalogController (CU-SYS-02)
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Zero external dependencies.
 *
 * Test value design (MINIMAX):
 * - Equivalence classes: valid payload / invalid payload / duplicate denomination /
 *   missing resource / unauthorized / forbidden / server failure / network failure.
 * - Boundary values: active filter 'false' (falsy string that must still be sent),
 *   identifier 0 vs absent identifier (creation vs edition dispatch).
 * - Error guessing: corrupted JSON body, paginated payload, cancelled confirmation.
 * - Each choice: every HTTP status of the contract appears in at least one case.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import {
  TestTypeCatalogController
} from '../../main/resources/static/js/controllers/TestTypeCatalogController.js';

const requestPayload = {
  name: 'TAC de tórax',
  modalityId: 2,
  estimatedDuration: 15,
  preparationRequirements: 'Ayuno de 4 horas',
  requiresContrast: true,
  requiresInformedConsent: true
};

const modality = { id: 2, name: 'Tomografía computarizada', active: true };

const testType = {
  id: 10,
  ...requestPayload,
  modalityName: 'Tomografía computarizada',
  active: true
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

describe('TestTypeCatalogController Unit Tests', () => {
  let mockView;
  let sessionStorageStore;
  let controller;

  function loginAs(role = 'ADMIN') {
    sessionStorage.setItem('auth_token', 'jwt.test.token');
    sessionStorage.setItem('user_role', role);
    sessionStorage.setItem('user_name', 'Ana Sistemas');
  }

  beforeEach(() => {
    // In-memory mock for sessionStorage
    sessionStorageStore = {};
    globalThis.sessionStorage = {
      getItem: (key) => sessionStorageStore[key] || null,
      setItem: (key, value) => { sessionStorageStore[key] = String(value); },
      removeItem: (key) => { delete sessionStorageStore[key]; },
      clear: () => { sessionStorageStore = {}; }
    };

    // Mock for TestTypeCatalogView
    mockView = {
      rendered: false,
      readOnlyState: null,
      sessionData: null,
      list: null,
      modalities: null,
      successMessage: null,
      errorMessage: null,
      loadingState: null,
      navigatedRoute: null,
      formClosed: false,
      deactivateConfirmResult: true,
      searchHandler: null,
      formSubmitHandler: null,
      deactivateHandler: null,

      render() { this.rendered = true; },
      setReadOnly(value) { this.readOnlyState = value; },
      updateSession(data) { this.sessionData = data; },
      onSearch(handler) { this.searchHandler = handler; },
      onFormSubmit(handler) { this.formSubmitHandler = handler; },
      onDeactivate(handler) { this.deactivateHandler = handler; },
      showTestTypeList(items) { this.list = items; },
      showModalities(items) { this.modalities = items; },
      showSuccessMessage(message) { this.successMessage = message; },
      showErrorMessage(message) { this.errorMessage = message; },
      setLoading(value) { this.loadingState = value; },
      closeTestTypeForm() { this.formClosed = true; },
      confirmDeactivate() { return this.deactivateConfirmResult; },
      navigateTo(route) { this.navigatedRoute = route; }
    };

    controller = new TestTypeCatalogController(mockView, {
      sessionStore: globalThis.sessionStorage,
      loginRoute: 'index.html'
    });
  });

  it('Flow 1a: init() should redirect to login when the session token is missing', async () => {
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

  it('Main flow: init() should load modalities and catalog for an ADMIN session', async () => {
    loginAs('ADMIN');
    const requests = [];

    globalThis.fetch = async (url, options = {}) => {
      requests.push(`${options.method} ${url}`);
      if (url === '/api/v1/test-modalities') {
        return jsonResponse(200, [modality]);
      }
      return jsonResponse(200, [testType]);
    };

    const loaded = await controller.init();

    assert.deepEqual(requests, [
      'GET /api/v1/test-modalities',
      'GET /api/v1/test-types'
    ]);
    assert.equal(loaded.length, 1);
    assert.equal(mockView.readOnlyState, false);
    assert.equal(mockView.sessionData.name, 'Ana Sistemas');
    assert.equal(mockView.sessionData.roleLabel, 'Administrador · ADMIN');
    assert.equal(mockView.modalities.length, 1);
    assert.deepEqual(mockView.list, [testType]);
  });

  it('Flow 2a: init() should enable read-only mode for a non ADMIN role (D-020)', async () => {
    loginAs('DOCTOR');

    globalThis.fetch = async (url) => {
      if (url === '/api/v1/test-modalities') {
        return jsonResponse(200, [modality]);
      }
      return jsonResponse(200, [testType]);
    };

    await controller.init();

    assert.equal(mockView.readOnlyState, true);
    assert.equal(controller.isReadOnly, true);
    assert.equal(mockView.sessionData.roleLabel, 'Médico · DOCTOR');
    assert.equal(mockView.list.length, 1);
  });

  it('should send bearer token and JSON headers when loading the catalog', async () => {
    loginAs('ADMIN');
    let captured = null;

    globalThis.fetch = async (url, options) => {
      captured = { url, options };
      return jsonResponse(200, []);
    };

    await controller.loadTestTypes();

    assert.equal(captured.options.method, 'GET');
    assert.equal(captured.options.headers.Authorization, 'Bearer jwt.test.token');
    assert.equal(captured.options.headers.Accept, 'application/json');
  });

  it('should delegate filtering to the server through the query string (D-031)', async () => {
    loginAs('ADMIN');
    let requestedUrl = null;

    globalThis.fetch = async (url) => {
      requestedUrl = url;
      return jsonResponse(200, []);
    };

    // Boundary: the string 'false' is falsy-like but must still be sent
    await controller.loadTestTypes({ q: 'tac', modalityId: '2', active: 'false' });

    assert.equal(
      requestedUrl,
      '/api/v1/test-types?q=tac&modalityId=2&active=false'
    );
  });

  it('should omit the query string when no filter is active', async () => {
    loginAs('ADMIN');
    let requestedUrl = null;

    globalThis.fetch = async (url) => {
      requestedUrl = url;
      return jsonResponse(200, []);
    };

    await controller.loadTestTypes();

    assert.equal(requestedUrl, '/api/v1/test-types');
  });

  it('should accept a paginated payload as an equivalence class of 200 OK', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(200, { content: [testType], total: 1 });

    const loaded = await controller.loadTestTypes();

    assert.equal(loaded.length, 1);
    assert.equal(mockView.list[0].id, 10);
  });

  it('should ignore an unexpected payload shape without breaking the list', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(200, { unexpected: 'value' });

    const loaded = await controller.loadTestTypes();

    assert.deepEqual(loaded, []);
    assert.deepEqual(mockView.list, []);
  });

  it('Flow 3a: should display the server validation detail on 400', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(400, {
      message: 'estimatedDuration debe ser mayor que 0'
    });

    await controller.submitTestType(requestPayload);

    assert.equal(mockView.errorMessage, 'estimatedDuration debe ser mayor que 0');
    assert.equal(mockView.successMessage, null);
  });

  it('Flow 4a: should clear the session and redirect to login on 401', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(401, {});

    await controller.loadTestTypes();

    assert.equal(sessionStorage.getItem('auth_token'), null);
    assert.equal(sessionStorage.getItem('user_role'), null);
    assert.equal(mockView.navigatedRoute, 'index.html');
    assert.match(mockView.errorMessage, /sesión ha caducado/i);
  });

  it('Flow 5a: should switch to read-only mode and report the missing permissions on 403', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(403, {});

    const result = await controller.submitTestType(requestPayload);

    assert.equal(result, null);
    assert.equal(controller.isReadOnly, true);
    assert.equal(mockView.readOnlyState, true);
    assert.match(mockView.errorMessage, /no tiene permisos/i);
  });

  it('should report a missing resource on 404', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(404, {});

    await controller.updateTestType(99, requestPayload);

    assert.match(mockView.errorMessage, /ya no existe/i);
  });

  it('Flow 3b: should report the duplicate denomination on 409', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(409, {});

    await controller.submitTestType(requestPayload);

    assert.match(mockView.errorMessage, /ya existe un tipo de prueba/i);
  });

  it('should report an internal server failure on 500', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => jsonResponse(500, {});

    await controller.loadTestTypes();

    assert.match(mockView.errorMessage, /error interno del servidor/i);
  });

  it('should catch network failures and always restore the loading state', async () => {
    loginAs('ADMIN');

    globalThis.fetch = async () => {
      throw new TypeError('Failed to fetch');
    };

    const result = await controller.loadTestTypes();

    assert.equal(result, null);
    assert.match(mockView.errorMessage, /error de conectividad/i);
    assert.equal(mockView.loadingState, false);
  });

  it('Main flow: should create the test type, close the form and reload the catalog', async () => {
    loginAs('ADMIN');
    const requests = [];

    globalThis.fetch = async (url, options = {}) => {
      requests.push({ url, options });
      if (options.method === 'POST') {
        return jsonResponse(201, { id: 11, ...requestPayload });
      }
      return jsonResponse(200, []);
    };

    const created = await controller.submitTestType(requestPayload);

    const post = requests[0];
    assert.equal(post.url, '/api/v1/test-types');
    assert.equal(post.options.method, 'POST');
    assert.equal(post.options.headers['Content-Type'], 'application/json');
    assert.equal(post.options.headers.Authorization, 'Bearer jwt.test.token');
    assert.deepEqual(JSON.parse(post.options.body), requestPayload);
    assert.equal(created.id, 11);
    assert.match(mockView.successMessage, /creado correctamente/i);
    assert.equal(mockView.formClosed, true);
    assert.equal(requests.length, 2);
  });

  it('Main flow: should update the test type through PUT on the resource endpoint', async () => {
    loginAs('ADMIN');
    let captured = null;

    globalThis.fetch = async (url, options = {}) => {
      if (options.method === 'PUT') {
        captured = { url, options };
        return jsonResponse(200, { id: 10, ...requestPayload });
      }
      return jsonResponse(200, []);
    };

    await controller.updateTestType(10, requestPayload);

    assert.equal(captured.url, '/api/v1/test-types/10');
    assert.equal(captured.options.method, 'PUT');
    assert.deepEqual(JSON.parse(captured.options.body), requestPayload);
    assert.match(mockView.successMessage, /actualizado correctamente/i);
    assert.equal(mockView.formClosed, true);
  });

  it('Main flow: should deactivate the test type and keep the row visible as inactive (D-029)', async () => {
    loginAs('ADMIN');
    controller.testTypes = [testType];
    let captured = null;

    globalThis.fetch = async (url, options = {}) => {
      captured = { url, options };
      return {
        ok: true,
        status: 204,
        json: async () => { throw new Error('No content'); }
      };
    };

    const result = await controller.deactivateTestType(10);

    assert.equal(captured.url, '/api/v1/test-types/10');
    assert.equal(captured.options.method, 'DELETE');
    assert.equal(result, true);
    assert.equal(mockView.list.length, 1);
    assert.equal(mockView.list[0].active, false);
    assert.match(mockView.successMessage, /desactivado correctamente/i);
  });

  it('should ask the view for confirmation before deactivating a row', async () => {
    loginAs('ADMIN');
    controller.testTypes = [testType];
    let usedMethod = null;

    globalThis.fetch = async (url, options = {}) => {
      usedMethod = options.method;
      return jsonResponse(204, null);
    };

    await controller.requestDeactivation(testType);

    assert.equal(usedMethod, 'DELETE');
  });

  it('should not call the server when the user cancels the deactivation', () => {
    loginAs('ADMIN');
    let fetchCalls = 0;

    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(204, null);
    };
    mockView.deactivateConfirmResult = false;

    const result = controller.requestDeactivation(testType);

    assert.equal(result, undefined);
    assert.equal(fetchCalls, 0);
  });

  it('should dispatch the submission to creation when there is no identifier', async () => {
    loginAs('ADMIN');
    let usedMethod = null;

    globalThis.fetch = async (url, options = {}) => {
      usedMethod = usedMethod || options.method;
      return options.method === 'POST'
        ? jsonResponse(201, { id: 11, ...requestPayload })
        : jsonResponse(200, []);
    };

    await controller.handleFormSubmit({ ...requestPayload, id: '' });

    assert.equal(usedMethod, 'POST');
  });

  it('should dispatch the submission to update when the identifier is present', async () => {
    loginAs('ADMIN');
    let requestedUrl = null;

    globalThis.fetch = async (url, options = {}) => {
      if (options.method === 'PUT') {
        requestedUrl = url;
        return jsonResponse(200, { id: 10, ...requestPayload });
      }
      return jsonResponse(200, []);
    };

    await controller.handleFormSubmit({ ...requestPayload, id: '10' });

    assert.equal(requestedUrl, '/api/v1/test-types/10');
  });

  it('Flow 2b: should reject a submission from a read-only session without calling the server', () => {
    loginAs('DOCTOR');
    controller.isReadOnly = true;
    let fetchCalls = 0;

    globalThis.fetch = async () => {
      fetchCalls += 1;
      return jsonResponse(201, {});
    };

    const result = controller.handleFormSubmit(requestPayload);

    assert.equal(result, null);
    assert.equal(fetchCalls, 0);
    assert.match(mockView.errorMessage, /no permite modificar/i);
  });
});
