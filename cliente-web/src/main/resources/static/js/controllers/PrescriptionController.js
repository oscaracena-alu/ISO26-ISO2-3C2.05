/**
 * PrescriptionController
 * Coordinates the diagnostic test prescription flow (CU-MED-01): JWT session
 * verification, preventive client-side validation, catalog loading and the
 * consumption of POST /api/v1/prescriptions.
 */
const VALID_PRIORITIES = new Set(['URGENT', 'PREFERENT', 'NORMAL']);
const MIN_TEXT_LENGTH = 10;
const MAX_TEXT_LENGTH = 2000;
const MAX_OBSERVATIONS_LENGTH = 1000;
const DOCTOR_ROLES = new Set(['DOCTOR', 'MEDICO']);

export class PrescriptionController {
  /**
   * @param {import('../views/PrescriptionView.js').PrescriptionView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/prescriptions';
    this.patientsEndpoint = options.patientsEndpoint || '/api/v1/patients';
    this.proceduresEndpoint = options.proceduresEndpoint || '/api/v1/procedures';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.dashboardRoute = options.dashboardRoute || 'dashboard.html';
    this.isLoading = false;
  }

  /**
   * Initializes the view, checks the JWT session and loads the selectors.
   * @returns {Promise<boolean>} True when the page was initialized
   */
  async init() {
    this.view.render();

    if (!this.ensureSession()) {
      return false;
    }

    const name = this.sessionStore.getItem('user_name') || 'Usuario';
    const role = this.sessionStore.getItem('user_role') || '';

    if (!this.isDoctorRole(role)) {
      this.view.setUserHeader(name, role);
      this.view.showError(
        'Su perfil no permite prescribir pruebas diagnósticas.'
      );
      if (typeof this.view.setReadOnly === 'function') {
        this.view.setReadOnly(true);
      }
      return false;
    }

    this.view.setUserHeader(name, role);
    this.view.onSubmit((formData) => this.submitPrescription(formData));

    await this.loadCatalogs();
    return true;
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
   * Checks whether the raw role code corresponds to a physician.
   * @param {string|null|undefined} role - Raw role stored in the session
   * @returns {boolean} True when the role may prescribe diagnostic tests
   */
  isDoctorRole(role) {
    const normalized = String(role ?? '')
      .trim()
      .toUpperCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/^ROLE_/, '');
    return DOCTOR_ROLES.has(normalized);
  }

  /**
   * Loads the active patients and diagnostic tests that populate the selectors.
   * @returns {Promise<boolean>} True when both catalogs were retrieved
   */
  async loadCatalogs() {
    this.view.setLoading(true, 'Cargando datos...');

    try {
      const [patientsResponse, proceduresResponse] = await Promise.all([
        fetch(this.patientsEndpoint, {
          method: 'GET',
          headers: this.buildHeaders()
        }),
        fetch(this.proceduresEndpoint, {
          method: 'GET',
          headers: this.buildHeaders()
        })
      ]);

      if (patientsResponse.status === 401) {
        await this.handleErrorResponse(patientsResponse);
        return false;
      }
      if (proceduresResponse.status === 401) {
        await this.handleErrorResponse(proceduresResponse);
        return false;
      }

      let patientsLoaded = false;
      let proceduresLoaded = false;

      if (patientsResponse.status === 200) {
        const patients = this.extractCollection(
          await patientsResponse.json().catch(() => null)
        );
        this.view.showPatients(this.sortPatients(
          patients.filter((patient) => patient && patient.active !== false)
        ));
        patientsLoaded = true;
      } else {
        await this.handleErrorResponse(patientsResponse);
      }

      if (proceduresResponse.status === 200) {
        const procedures = this.extractCollection(
          await proceduresResponse.json().catch(() => null)
        );
        this.view.showTestTypes(this.sortTestTypes(
          procedures.filter((procedure) => procedure && procedure.active !== false)
        ));
        proceduresLoaded = true;
      } else {
        await this.handleErrorResponse(proceduresResponse, 'catalog');
      }

      return patientsLoaded && proceduresLoaded;
    } catch (networkError) {
      this.showConnectivityError();
      return false;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Validates the prescription payload before contacting the server.
   * @param {Object} formData - Values collected from the form
   * @returns {{ valid: boolean, errors: string[] }} Validation outcome
   */
  validatePrescription(formData = {}) {
    const errors = [];

    if (this.toPositiveInteger(formData.patientId) === null) {
      errors.push('Seleccione un paciente válido.');
    }

    if (this.toPositiveInteger(formData.testTypeId) === null) {
      errors.push('Seleccione una prueba diagnóstica válida.');
    }

    const priority = String(formData.priority ?? '').trim();
    if (!VALID_PRIORITIES.has(priority)) {
      errors.push('Seleccione una prioridad válida (URGENT, PREFERENT o NORMAL).');
    }

    const clinicalData = this.normalizeText(formData.clinicalData);
    if (clinicalData.length < MIN_TEXT_LENGTH ||
        clinicalData.length > MAX_TEXT_LENGTH) {
      errors.push('Los datos clínicos deben tener entre 10 y 2000 caracteres.');
    }

    const medicalJustification = this.normalizeText(formData.medicalJustification);
    if (medicalJustification.length < MIN_TEXT_LENGTH ||
        medicalJustification.length > MAX_TEXT_LENGTH) {
      errors.push('La justificación médica debe tener entre 10 y 2000 caracteres.');
    }

    const observations = this.normalizeText(formData.observations);
    if (observations.length > MAX_OBSERVATIONS_LENGTH) {
      errors.push('Las observaciones no pueden superar los 1000 caracteres.');
    }

    return { valid: errors.length === 0, errors };
  }

  /**
   * Validates and sends the prescription through POST /api/v1/prescriptions.
   * @param {Object} formData - Values collected from the form
   * @returns {Promise<Object|boolean|null>} Created prescription, false when
   * locally rejected, or null when the server/network fails
   */
  async submitPrescription(formData) {
    const token = this.sessionStore.getItem('auth_token');
    if (!token) {
      this.view.showError('La sesión no está iniciada. Vuelva a acceder al sistema.');
      this.view.navigateTo(this.loginRoute);
      return false;
    }

    const validation = this.validatePrescription(formData);
    if (!validation.valid) {
      if (typeof this.view.showValidationErrors === 'function') {
        this.view.showValidationErrors(validation.errors);
      }
      return false;
    }

    if (typeof this.view.clearErrors === 'function') {
      this.view.clearErrors();
    }

    const payload = this.buildRequestPayload(formData);
    this.isLoading = true;
    this.view.setLoading(true);

    try {
      const response = await fetch(this.apiEndpoint, {
        method: 'POST',
        headers: this.buildHeaders(true),
        body: JSON.stringify(payload)
      });

      if (response.status === 201 || response.status === 200) {
        const created = await response.json().catch(() => null);
        const createdId = created && created.id !== undefined && created.id !== null
          ? created.id
          : 'sin identificador';
        const status = created && created.status
          ? created.status
          : 'PENDING_APPOINTMENT';
        this.view.showSuccess(
          `Prescripción ${createdId} registrada correctamente. Estado: ${status}.`
        );
        if (typeof this.view.resetForm === 'function') {
          this.view.resetForm();
        }
        return created;
      }

      await this.handleErrorResponse(response);
      return null;
    } catch (networkError) {
      this.showConnectivityError();
      return null;
    } finally {
      this.isLoading = false;
      this.view.setLoading(false);
    }
  }

  /**
   * Translates the form data into the payload declared by the server DTO.
   * @param {Object} formData - Values collected from the form
   * @returns {Object} Request body accepted by POST /api/v1/prescriptions
   */
  buildRequestPayload(formData = {}) {
    return {
      patientId: this.toPositiveInteger(formData.patientId),
      testTypeId: this.toPositiveInteger(formData.testTypeId),
      priority: String(formData.priority ?? '').trim(),
      clinicalData: this.normalizeText(formData.clinicalData),
      medicalJustification: this.normalizeText(formData.medicalJustification),
      observations: this.normalizeText(formData.observations)
    };
  }

  /**
   * Translates an unsuccessful HTTP response into a user-facing message.
   * @param {Response} response - Fetch response with a non-success status
   * @param {'prescription'|'catalog'} [context] - Flow that triggered the error
   */
  async handleErrorResponse(response, context = 'prescription') {
    const payload = await response.json().catch(() => null);
    const serverMessage =
      payload && typeof payload.message === 'string' ? payload.message : null;

    if (response.status === 401) {
      this.clearSession();
      this.view.showError(
        serverMessage || 'Su sesión ha caducado. Vuelva a iniciar sesión.'
      );
      this.view.navigateTo(this.loginRoute);
      return;
    }

    if (response.status === 403) {
      if (context === 'catalog') {
        this.view.showError(
          serverMessage ||
          'No tiene permisos para consultar el catálogo de pruebas diagnósticas. Contacte con administración.'
        );
        return;
      }
      this.view.showError(
        serverMessage ||
        'No tiene permisos para prescribir pruebas diagnósticas. Se requiere el rol DOCTOR.'
      );
      return;
    }

    this.view.showError(serverMessage || this.defaultErrorMessage(response.status));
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
        return 'El paciente o la prueba diagnóstica indicada no existe o no está activa.';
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
    this.view.showError(
      'Error de conectividad: no es posible conectar con el servidor hospitalario.'
    );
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
   * Extracts the collection from a plain array or a paginated payload.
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
   * Sorts patients by full name for a predictable selector order.
   * @param {Array<Object>} patients - Patient responses
   * @returns {Array<Object>} Sorted copy
   */
  sortPatients(patients) {
    return [...patients].sort((left, right) =>
      this.patientLabel(left).localeCompare(this.patientLabel(right), 'es')
    );
  }

  /**
   * Sorts diagnostic tests by modality and then by name.
   * @param {Array<Object>} testTypes - Procedure responses
   * @returns {Array<Object>} Sorted copy
   */
  sortTestTypes(testTypes) {
    return [...testTypes].sort((left, right) => {
      const leftKey = `${left.type ?? ''} ${left.name ?? ''}`;
      const rightKey = `${right.type ?? ''} ${right.name ?? ''}`;
      return leftKey.localeCompare(rightKey, 'es');
    });
  }

  /**
   * Builds the comparison label of a patient.
   * @param {Object} patient - Patient response
   * @returns {string} Normalized label
   */
  patientLabel(patient) {
    return `${patient.firstName ?? ''} ${patient.lastName ?? ''}`.trim();
  }

  /**
   * Converts a value into a positive integer or null when it is invalid.
   * @param {*} value - Raw identifier
   * @returns {number|null} Parsed identifier
   */
  toPositiveInteger(value) {
    if (value === null || value === undefined || value === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
  }

  /**
   * Converts a value into a trimmed string, treating null/undefined as empty.
   * @param {*} value - Raw text value
   * @returns {string} Normalized text
   */
  normalizeText(value) {
    if (value === null || value === undefined) {
      return '';
    }
    return String(value).trim();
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
