/**
 * AppointmentAssignController
 * Coordinates the diagnostic appointment assignment flow (CU-ADM-04): JWT
 * session verification, preventive client-side validation and the consumption
 * of POST /api/v1/appointments.
 *
 * The server contract accepts numeric prescriptionId and roomId because the
 * support queries for pending prescriptions and active rooms do not exist yet
 * (CU-ADM-04 §8.1). The client therefore never invents catalogue data: it asks
 * for the identifiers and lets the server validate them.
 */
const VALID_ROLES = new Set([
  'ADMISSION',
  'ADMISION',
  'ADMIN',
  'ADMINISTRATOR',
  'ADMINISTRADOR'
]);
const MAX_NOTES_LENGTH = 500;
const OPERATING_START_MINUTES = 8 * 60;
const OPERATING_END_MINUTES = 20 * 60;
const SCHEDULED_START_PATTERN =
  /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?$/;

export class AppointmentAssignController {
  /**
   * @param {import('../views/AppointmentAssignView.js').AppointmentAssignView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/appointments';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.dashboardRoute = options.dashboardRoute || 'dashboard.html';
    this.nowProvider = options.nowProvider || (() => new Date());
    this.isLoading = false;
  }

  /**
   * Initializes the view, checks the JWT session and wires the submit handler.
   * @returns {Promise<boolean>} True when the page was initialized
   */
  async init() {
    this.view.render();

    if (!this.ensureSession()) {
      return false;
    }

    const name = this.sessionStore.getItem('user_name') || 'Usuario';
    const role = this.sessionStore.getItem('user_role') || '';

    if (!this.isAdmissionRole(role)) {
      this.view.setUserHeader(name, role);
      this.view.showError(
        'Su perfil no permite asignar citas. Se requiere el rol ADMISSION o ADMIN.'
      );
      if (typeof this.view.setReadOnly === 'function') {
        this.view.setReadOnly(true);
      }
      return false;
    }

    this.view.setUserHeader(name, role);
    this.view.onSubmit((formData) => this.submitAssignment(formData));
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
   * Checks whether the raw role code may assign appointments.
   * @param {string|null|undefined} role - Raw role stored in the session
   * @returns {boolean} True when the role is ADMISSION or ADMIN
   */
  isAdmissionRole(role) {
    const normalized = String(role ?? '')
      .trim()
      .toUpperCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/^ROLE_/, '');
    return VALID_ROLES.has(normalized);
  }

  /**
   * Validates the appointment payload before contacting the server.
   * @param {Object} formData - Values collected from the form
   * @returns {{ valid: boolean, errors: string[] }} Validation outcome
   */
  validateAssignment(formData = {}) {
    const errors = [];

    if (this.toPositiveInteger(formData.prescriptionId) === null) {
      errors.push('Indique un identificador de prescripción válido.');
    }

    if (this.toPositiveInteger(formData.roomId) === null) {
      errors.push('Indique un identificador de sala válido.');
    }

    const start = this.parseScheduledStart(formData.scheduledStart);
    if (start === null) {
      errors.push(
        'Indique una fecha y hora de inicio válidas (formato AAAA-MM-DDTHH:mm).'
      );
    } else if (start.getTime() <= this.currentTime()) {
      errors.push('La fecha y hora de inicio deben ser futuras.');
    } else {
      const day = start.getDay();
      if (day === 0 || day === 6) {
        errors.push('La franja operativa de admisión es de lunes a viernes.');
      }

      const minutes = start.getHours() * 60 + start.getMinutes();
      if (minutes < OPERATING_START_MINUTES || minutes >= OPERATING_END_MINUTES) {
        errors.push(
          'La hora de inicio debe estar dentro de la franja operativa de 08:00 a 20:00.'
        );
      }
    }

    const notes = this.normalizeText(formData.notes);
    if (notes.length > MAX_NOTES_LENGTH) {
      errors.push('Las notas no pueden superar los 500 caracteres.');
    }

    return { valid: errors.length === 0, errors };
  }

  /**
   * Validates and sends the appointment through POST /api/v1/appointments.
   * @param {Object} formData - Values collected from the form
   * @returns {Promise<Object|boolean|null>} Created appointment, false when
   * locally rejected, or null when the server/network fails
   */
  async submitAssignment(formData) {
    const token = this.sessionStore.getItem('auth_token');
    if (!token) {
      this.view.showError(
        'La sesión no está iniciada. Vuelva a acceder al sistema.'
      );
      this.view.navigateTo(this.loginRoute);
      return false;
    }

    const validation = this.validateAssignment(formData);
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
        const room = created && created.roomId !== undefined && created.roomId !== null
          ? ` Sala: ${created.roomId}.`
          : '';
        const expectedEnd = created && created.scheduledEnd
          ? ` Fin previsto: ${created.scheduledEnd}.`
          : '';
        this.view.showSuccess(
          `Cita ${createdId} asignada correctamente.${room}${expectedEnd}`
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
   * @returns {Object} Request body accepted by POST /api/v1/appointments
   */
  buildRequestPayload(formData = {}) {
    const start = this.parseScheduledStart(formData.scheduledStart);

    return {
      prescriptionId: this.toPositiveInteger(formData.prescriptionId),
      roomId: this.toPositiveInteger(formData.roomId),
      scheduledStart: start ? this.formatLocalDateTime(start) : null,
      notes: this.normalizeText(formData.notes)
    };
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
      this.view.showError(
        serverMessage || 'Su sesión ha caducado. Vuelva a iniciar sesión.'
      );
      this.view.navigateTo(this.loginRoute);
      return;
    }

    if (response.status === 403) {
      this.view.showError(
        serverMessage ||
        'No tiene permisos para asignar citas. Se requiere el rol ADMISSION o ADMIN.'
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
        return 'Los datos de la cita no son válidos o la franja horaria está fuera del horario operativo.';
      case 404:
        return 'La prescripción o la sala indicada no existe o no está operativa.';
      case 409:
        return 'No se ha podido asignar la cita: la prescripción ya está citada, la sala no es compatible o el horario se solapa con otra cita.';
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
   * Parses a local ISO date-time keeping the browser local timezone.
   * @param {*} value - Raw value from the datetime-local control
   * @returns {Date|null} Parsed date or null when the value is not valid
   */
  parseScheduledStart(value) {
    if (value instanceof Date) {
      return Number.isNaN(value.getTime()) ? null : new Date(value.getTime());
    }
    if (value === null || value === undefined) {
      return null;
    }

    const text = String(value).trim();
    const match = SCHEDULED_START_PATTERN.exec(text);
    if (!match) {
      return null;
    }

    const [, year, month, day, hour, minute, second] = match.map(Number);
    const seconds = second || 0;
    const date = new Date(year, month - 1, day, hour, minute, seconds, 0);

    const roundTrips =
      date.getFullYear() === year &&
      date.getMonth() === month - 1 &&
      date.getDate() === day &&
      date.getHours() === hour &&
      date.getMinutes() === minute &&
      date.getSeconds() === seconds;

    return roundTrips ? date : null;
  }

  /**
   * Formats a Date as a local ISO date-time without timezone suffix.
   * @param {Date} date - Date to format
   * @returns {string} Date-time in AAAA-MM-DDTHH:mm:ss form
   */
  formatLocalDateTime(date) {
    const pad = (value) => String(value).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
      `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
  }

  /**
   * Returns the current instant in milliseconds.
   * @returns {number} Epoch milliseconds
   */
  currentTime() {
    const now = this.nowProvider();
    const date = now instanceof Date ? now : new Date(now);
    return date.getTime();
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
