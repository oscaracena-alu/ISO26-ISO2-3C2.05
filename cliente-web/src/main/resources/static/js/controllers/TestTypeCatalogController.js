/**
 * TestTypeCatalogController
 * Presentation controller for the test type catalog (CU-SYS-02).
 * Implements the methods defined in cu-sys-02-classes.puml.
 */
import { UserRole } from '../models/UserRole.js';

export class TestTypeCatalogController {
  /**
   * @param {import('../views/TestTypeCatalogView.js').TestTypeCatalogView} view
   * @param {Object} [options] - Optional configurations
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/test-types';
    this.modalitiesEndpoint = options.modalitiesEndpoint || '/api/v1/test-modalities';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.testTypes = [];
    this.modalities = [];
    this.filters = { q: '', modalityId: '', active: '' };
    this.isReadOnly = false;
  }

  /**
   * Initializes controller hooks, validates the session and loads the catalog.
   * @returns {Promise<Array<Object>|boolean>} Loaded test types, or false if unauthenticated
   */
  async init() {
    this.view.render();

    if (!this.ensureSession()) {
      return false;
    }

    const rawRole = this.sessionStore.getItem('user_role') || 'UNKNOWN';
    this.isReadOnly = rawRole !== 'ADMIN';
    this.view.setReadOnly(this.isReadOnly);
    this.view.updateSession({
      name: this.sessionStore.getItem('user_name') || 'Usuario',
      roleLabel: `${UserRole.from(rawRole).displayName} · ${rawRole}`
    });

    this.view.onSearch((filters) => this.loadTestTypes(filters));
    this.view.onFormSubmit((data) => this.handleFormSubmit(data));
    this.view.onDeactivate((testType) => this.requestDeactivation(testType));

    await this.loadModalities();
    return this.loadTestTypes();
  }

  /**
   * Verifies that a JWT access token exists in sessionStorage (D-020).
   * @returns {boolean} True when the session is available
   */
  ensureSession() {
    const token = this.sessionStore.getItem('auth_token');
    if (!token) {
      this.view.navigateTo(this.loginRoute);
      return false;
    }
    return true;
  }

  /**
   * Retrieves the catalog from the server applying the active filters (D-032).
   * @param {Object|null} [filters] - Search criteria used to refine the request
   * @returns {Promise<Array<Object>|null>} Retrieved test types or null on failure
   */
  async loadTestTypes(filters = null) {
    if (filters) {
      this.filters = { ...this.filters, ...filters };
    }

    this.view.setLoading(true);

    try {
      const response = await fetch(this.buildListUrl(), {
        method: 'GET',
        headers: this.buildHeaders()
      });

      if (response.status === 200) {
        const payload = await response.json();
        this.testTypes = this.extractCollection(payload);
        this.view.showTestTypeList(this.testTypes);
        return this.testTypes;
      }

      await this.handleErrorResponse(response);
      return null;

    } catch (networkError) {
      this.showConnectivityError();
      return null;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Retrieves the read-only catalog of modalities (D-033).
   * @returns {Promise<Array<Object>|null>} Retrieved modalities or null on failure
   */
  async loadModalities() {
    try {
      const response = await fetch(this.modalitiesEndpoint, {
        method: 'GET',
        headers: this.buildHeaders()
      });

      if (response.status === 200) {
        const payload = await response.json();
        this.modalities = this.extractCollection(payload);
        this.view.showModalities(this.modalities);
        return this.modalities;
      }

      await this.handleErrorResponse(response);
      return null;

    } catch (networkError) {
      this.showConnectivityError();
      return null;
    }
  }

  /**
   * Dispatches a catalog form submission to the creation or update operation.
   * @param {Object} data - Form payload, including an optional identifier
   * @returns {Promise<Object|boolean|null>} Persisted resource or null on failure
   */
  handleFormSubmit(data) {
    if (this.isReadOnly) {
      this.view.showErrorMessage(
        'Su rol no permite modificar el catálogo de tipos de prueba.'
      );
      return null;
    }

    const payload = {
      name: data.name,
      modalityId: data.modalityId,
      estimatedDuration: data.estimatedDuration,
      preparationRequirements: data.preparationRequirements,
      requiresContrast: data.requiresContrast,
      requiresInformedConsent: data.requiresInformedConsent
    };

    if (data.id) {
      return this.updateTestType(data.id, payload);
    }
    return this.submitTestType(payload);
  }

  /**
   * Creates a new test type through POST /api/v1/test-types.
   * @param {Object} data - Validated request payload
   * @returns {Promise<Object|null>} Created test type or null on failure
   */
  async submitTestType(data) {
    this.view.setLoading(true);

    try {
      const response = await fetch(this.apiEndpoint, {
        method: 'POST',
        headers: this.buildHeaders(true),
        body: JSON.stringify(data)
      });

      if (response.status === 201) {
        const created = await response.json().catch(() => null);
        this.view.showSuccessMessage(
          `Tipo de prueba "${data.name}" creado correctamente.`
        );
        this.view.closeTestTypeForm();
        await this.loadTestTypes();
        return created;
      }

      await this.handleErrorResponse(response);
      return null;

    } catch (networkError) {
      this.showConnectivityError();
      return null;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Updates an existing test type through PUT /api/v1/test-types/{id}.
   * @param {string|number} id - Identifier of the test type
   * @param {Object} data - Validated request payload
   * @returns {Promise<Object|null>} Updated test type or null on failure
   */
  async updateTestType(id, data) {
    this.view.setLoading(true);

    try {
      const response = await fetch(this.buildResourceUrl(id), {
        method: 'PUT',
        headers: this.buildHeaders(true),
        body: JSON.stringify(data)
      });

      if (response.status === 200) {
        const updated = await response.json().catch(() => null);
        this.view.showSuccessMessage(
          `Tipo de prueba "${data.name}" actualizado correctamente.`
        );
        this.view.closeTestTypeForm();
        await this.loadTestTypes();
        return updated;
      }

      await this.handleErrorResponse(response);
      return null;

    } catch (networkError) {
      this.showConnectivityError();
      return null;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Confirms and applies the logical deactivation of a test type (D-030).
   * @param {Object} testType - Row selected by the user
   * @returns {Promise<boolean>|undefined} True when deactivated, undefined if cancelled
   */
  requestDeactivation(testType) {
    if (!testType || testType.id === undefined || testType.id === null) {
      this.view.showErrorMessage('No se ha podido identificar el tipo de prueba.');
      return undefined;
    }

    if (!this.view.confirmDeactivate(testType)) {
      return undefined;
    }

    return this.deactivateTestType(testType.id);
  }

  /**
   * Deactivates a test type through DELETE /api/v1/test-types/{id}.
   * The row is kept in the list flagged as inactive so it stays visible.
   * @param {string|number} id - Identifier of the test type
   * @returns {Promise<boolean>} True when the server confirmed the deactivation
   */
  async deactivateTestType(id) {
    this.view.setLoading(true);

    try {
      const response = await fetch(this.buildResourceUrl(id), {
        method: 'DELETE',
        headers: this.buildHeaders()
      });

      if (response.status === 204) {
        this.testTypes = this.testTypes.map((testType) =>
          String(testType.id) === String(id) ? { ...testType, active: false } : testType
        );
        this.view.showTestTypeList(this.testTypes);
        this.view.showSuccessMessage('Tipo de prueba desactivado correctamente.');
        return true;
      }

      await this.handleErrorResponse(response);
      return false;

    } catch (networkError) {
      this.showConnectivityError();
      return false;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Builds the catalog URL including the active server-side filters.
   * @returns {string} Absolute endpoint path with its query string
   */
  buildListUrl() {
    const params = new URLSearchParams();

    if (this.filters.q) {
      params.set('q', this.filters.q);
    }
    if (this.filters.modalityId) {
      params.set('modalityId', this.filters.modalityId);
    }
    if (this.filters.active !== '' && this.filters.active !== null &&
        this.filters.active !== undefined) {
      params.set('active', this.filters.active);
    }

    const query = params.toString();
    return query ? `${this.apiEndpoint}?${query}` : this.apiEndpoint;
  }

  /**
   * Builds the endpoint path for a single test type resource.
   * @param {string|number} id - Identifier of the test type
   * @returns {string} Absolute resource path
   */
  buildResourceUrl(id) {
    return `${this.apiEndpoint}/${encodeURIComponent(id)}`;
  }

  /**
   * Builds the standard headers required by the REST contract.
   * @param {boolean} [withBody] - Whether the request sends a JSON body
   * @returns {Object} HTTP headers
   */
  buildHeaders(withBody = false) {
    const headers = { 'Accept': 'application/json' };

    if (withBody) {
      headers['Content-Type'] = 'application/json';
    }

    const token = this.sessionStore.getItem('auth_token');
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    return headers;
  }

  /**
   * Extracts the collection from either a plain array or a paginated payload.
   * @param {*} payload - Decoded JSON response body
   * @returns {Array<Object>} Normalized collection
   */
  extractCollection(payload) {
    if (Array.isArray(payload)) {
      return payload;
    }
    if (payload && Array.isArray(payload.content)) {
      return payload.content;
    }
    return [];
  }

  /**
   * Translates an unsuccessful HTTP response into a user-facing message.
   * @param {Response} response - Fetch response with a non-success status
   */
  async handleErrorResponse(response) {
    const payload = await response.json().catch(() => null);
    const serverMessage =
      payload && typeof payload.message === 'string' ? payload.message : null;

    if (response.status === 401) {
      this.clearSession();
      this.view.showErrorMessage(
        serverMessage || 'Su sesión ha caducado. Vuelva a iniciar sesión.'
      );
      this.view.navigateTo(this.loginRoute);
      return;
    }

    if (response.status === 403) {
      this.isReadOnly = true;
      this.view.setReadOnly(true);
      this.view.showErrorMessage(
        serverMessage || 'No tiene permisos para modificar el catálogo de tipos de prueba.'
      );
      return;
    }

    this.view.showErrorMessage(serverMessage || this.defaultErrorMessage(response.status));
  }

  /**
   * Resolves the default message associated with an HTTP status code.
   * @param {number} status - HTTP status code
   * @returns {string} User-facing description
   */
  defaultErrorMessage(status) {
    switch (status) {
      case 400:
        return 'Los datos enviados no son válidos. Revise el formulario.';
      case 404:
        return 'El tipo de prueba solicitado ya no existe.';
      case 409:
        return 'Ya existe un tipo de prueba con esa denominación.';
      case 500:
        return 'Error interno del servidor. Inténtelo de nuevo más tarde.';
      default:
        return `Error inesperado del servidor (${status}).`;
    }
  }

  /**
   * Displays the standard connectivity failure message.
   */
  showConnectivityError() {
    this.view.showErrorMessage(
      'Error de conectividad: no es posible conectar con el servidor hospitalario.'
    );
  }

  /**
   * Clears stored authentication keys from session storage.
   */
  clearSession() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
  }
}
