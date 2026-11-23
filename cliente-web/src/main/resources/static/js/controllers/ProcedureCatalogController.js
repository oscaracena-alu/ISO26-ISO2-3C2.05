/**
 * ProcedureCatalogController
 * Presentation controller for the procedure catalog (CU-SYS-02).
 * Implements the methods defined in cu-sys-02-classes.puml against the
 * REST contract exposed by the server: /api/v1/procedures.
 */
import { UserRole } from '../models/UserRole.js';

export class ProcedureCatalogController {
  /**
   * @param {import('../views/ProcedureCatalogView.js').ProcedureCatalogView} view
   * @param {Object} [options] - Optional configurations
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/procedures';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.procedures = [];
    this.modalities = [];
    this.filters = { q: '', modality: '', active: '' };
    this.isReadOnly = false;
  }

  /**
   * Initializes controller hooks, validates the session and loads the catalog.
   * @returns {Promise<Array<Object>|boolean>} Loaded procedures, or false if unauthenticated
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

    this.view.onSearch((filters) => this.loadProcedures(filters));
    this.view.onFormSubmit((data) => this.handleFormSubmit(data));
    this.view.onDeactivate((procedure) => this.requestDeactivation(procedure));

    return this.loadProcedures();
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
   * Retrieves the catalog from the server applying the active filters (D-036).
   * @param {Object|null} [filters] - Search criteria used to refine the request
   * @returns {Promise<Array<Object>|null>} Retrieved procedures or null on failure
   */
  async loadProcedures(filters = null) {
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
        const collection = this.extractCollection(payload);
        this.modalities = this.mergeModalities(this.collectModalities(collection));
        this.procedures = this.applyClientFilters(collection);
        this.view.showModalities(this.modalities);
        this.view.showProcedureList(this.procedures);
        return this.procedures;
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

    const payload = this.buildRequestPayload(data);
    const current = this.findById(data.id);

    if (data.id) {
      payload.active = current ? Boolean(current.active) : true;
      return this.updateProcedure(data.id, payload);
    }

    payload.active = true;
    return this.submitProcedure(payload);
  }

  /**
   * Creates a new procedure through POST /api/v1/procedures.
   * @param {Object} data - Validated request payload
   * @returns {Promise<Object|null>} Created procedure or null on failure
   */
  async submitProcedure(data) {
    this.view.setLoading(true);

    try {
      const response = await fetch(this.apiEndpoint, {
        method: 'POST',
        headers: this.buildHeaders(true),
        body: JSON.stringify(data)
      });

      if (response.status === 201 || response.status === 200) {
        const created = await response.json().catch(() => null);
        this.view.showSuccessMessage(
          `Tipo de prueba "${data.name}" creado correctamente.`
        );
        this.view.closeProcedureForm();
        await this.loadProcedures();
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
   * Updates an existing procedure through PUT /api/v1/procedures/{id}.
   * @param {string|number} id - Identifier of the procedure
   * @param {Object} data - Validated request payload
   * @returns {Promise<Object|null>} Updated procedure or null on failure
   */
  async updateProcedure(id, data) {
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
        this.view.closeProcedureForm();
        await this.loadProcedures();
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
   * Confirms and applies the deactivation of a procedure (D-034).
   * @param {Object} procedure - Row selected by the user
   * @returns {Promise<boolean>|undefined} True when deactivated, undefined if cancelled
   */
  requestDeactivation(procedure) {
    if (!procedure || procedure.id === undefined || procedure.id === null) {
      this.view.showErrorMessage('No se ha podido identificar el tipo de prueba.');
      return undefined;
    }

    if (!this.view.confirmDeactivate(procedure)) {
      return undefined;
    }

    return this.deactivateProcedure(procedure);
  }

  /**
   * Deactivates a procedure through PUT /api/v1/procedures/{id} with active=false.
   * The row is kept in the list flagged as inactive so it stays visible.
   * @param {Object} procedure - Procedure selected by the user
   * @returns {Promise<boolean>} True when the server confirmed the deactivation
   */
  async deactivateProcedure(procedure) {
    this.view.setLoading(true);

    try {
      const payload = {
        ...this.buildRequestPayload(procedure),
        active: false
      };

      const response = await fetch(this.buildResourceUrl(procedure.id), {
        method: 'PUT',
        headers: this.buildHeaders(true),
        body: JSON.stringify(payload)
      });

      if (response.status === 200) {
        this.procedures = this.procedures.map((item) =>
          String(item.id) === String(procedure.id) ? { ...item, active: false } : item
        );
        this.view.showProcedureList(this.procedures);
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
   * Translates the form data into the payload declared by the server DTO.
   * @param {Object} data - Form data or existing procedure
   * @returns {Object} Request body accepted by /api/v1/procedures
   */
  buildRequestPayload(data) {
    return {
      name: String(data.name ?? '').trim(),
      type: String(data.type ?? '').trim(),
      estimatedDuration: Number(data.estimatedDuration),
      priorPreparation: String(data.priorPreparation ?? '').trim(),
      requiresContrast: Boolean(data.requiresContrast),
      requiresConsent: Boolean(data.requiresConsent)
    };
  }

  /**
   * Finds a loaded procedure by identifier.
   * @param {string|number} id - Identifier of the procedure
   * @returns {Object|null} Matching procedure or null
   */
  findById(id) {
    if (id === undefined || id === null || id === '') {
      return null;
    }
    return this.procedures.find(
      (procedure) => String(procedure.id) === String(id)
    ) || null;
  }

  /**
   * Builds the catalog URL according to the endpoint that accepts each filter (D-036).
   * @returns {string} Absolute endpoint path
   */
  buildListUrl() {
    if (this.filters.q) {
      const params = new URLSearchParams({ name: this.filters.q });
      return `${this.apiEndpoint}/search?${params.toString()}`;
    }

    if (this.filters.active !== '' && this.filters.active !== null &&
        this.filters.active !== undefined) {
      return `${this.apiEndpoint}/status/${encodeURIComponent(this.filters.active)}`;
    }

    return this.apiEndpoint;
  }

  /**
   * Refines the server response with the criteria the server cannot combine (D-036).
   * @param {Array<Object>} collection - Collection returned by the server
   * @returns {Array<Object>} Refined collection
   */
  applyClientFilters(collection) {
    const query = this.filters.q.trim().toLowerCase();
    const modality = this.filters.modality.trim().toLowerCase();

    return collection.filter((procedure) => {
      if (query && !String(procedure.name || '').toLowerCase().includes(query)) {
        return false;
      }
      if (modality && String(procedure.type || '').toLowerCase() !== modality) {
        return false;
      }
      if (this.filters.active !== '' && this.filters.active !== null &&
          this.filters.active !== undefined) {
        return String(Boolean(procedure.active)) === String(this.filters.active);
      }
      return true;
    });
  }

  /**
   * Collects the distinct modality names present in the catalog (D-037).
   * @param {Array<Object>} collection - Collection of procedure responses
   * @returns {Array<string>} Sorted modality names
   */
  collectModalities(collection) {
    const names = new Set();
    collection.forEach((procedure) => {
      if (procedure && procedure.type) {
        names.add(String(procedure.type));
      }
    });
    return Array.from(names).sort((a, b) => a.localeCompare(b, 'es'));
  }

  /**
   * Merges the known modality names with the ones of the latest response (D-037).
   * Keeping the union prevents the filter from losing its selected option when
   * the server narrows the catalog.
   * @param {Array<string>} names - Modality names found in the last response
   * @returns {Array<string>} Sorted union of modality names
   */
  mergeModalities(names) {
    const merged = new Set([...this.modalities, ...names]);
    return Array.from(merged).sort((a, b) => a.localeCompare(b, 'es'));
  }

  /**
   * Builds the endpoint path for a single procedure resource.
   * @param {string|number} id - Identifier of the procedure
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
        return 'Ya existe un tipo de prueba con esa denominación y modalidad.';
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
