/**
 * StudyExecutionController
 * Coordinates the study execution & incident recording flow (CU-MED-05):
 * JWT session verification, client-side validation and POST /api/v1/appointments/{appointmentId}/execution.
 */
const MAX_DICOM_UID_LENGTH = 128;
const MAX_TEXT_LENGTH = 2000;
const DOCTOR_ROLES = new Set(['DOCTOR', 'MEDICO']);

export class StudyExecutionController {
  /**
   * @param {import('../views/StudyExecutionView.js').StudyExecutionView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiBaseUrl = options.apiBaseUrl || '/api/v1/appointments';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.fetchFn = options.fetchFn || ((...args) => globalThis.fetch(...args));
    this.loginRoute = options.loginRoute || 'index.html';
    this.isLoading = false;
  }

  async init() {
    this.view.render();

    if (!this.ensureSession()) {
      return false;
    }

    const name = this.sessionStore.getItem('user_name') || 'Usuario';
    const role = this.sessionStore.getItem('user_role') || '';

    if (typeof this.view.onLogout === 'function') {
      this.view.onLogout(() => this.handleLogout());
    }

    if (!this.isDoctorRole(role)) {
      this.view.setUserHeader(name, role);
      this.view.showError('Su perfil no tiene permisos para registrar la realización de pruebas.');
      if (typeof this.view.setReadOnly === 'function') {
        this.view.setReadOnly(true);
      }
      return false;
    }

    this.view.setUserHeader(name, role);
    this.view.onSubmit((formData) => this.submitExecution(formData.appointmentId, formData));
    return true;
  }

  ensureSession() {
    const token = this._getToken();
    if (!token) {
      this.view.navigateTo(this.loginRoute);
      return false;
    }
    return true;
  }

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
   * Validates the study execution form data before sending to the server.
   * @param {Object} formData
   * @returns {{ valid: boolean, errors: string[] }}
   */
  validateExecution(formData) {
    const errors = [];
    const data = formData || {};

    const appointmentIdNum = Number(data.appointmentId);
    if (
      data.appointmentId === null ||
      data.appointmentId === undefined ||
      String(data.appointmentId).trim() === '' ||
      !Number.isInteger(appointmentIdNum) ||
      appointmentIdNum <= 0
    ) {
      errors.push('El identificador de la cita debe ser un entero positivo.');
    }

    const executedAtStr = typeof data.executedAt === 'string' ? data.executedAt.trim() : '';
    if (!executedAtStr || Number.isNaN(Date.parse(executedAtStr))) {
      errors.push('La fecha y hora de ejecución es obligatoria y debe tener un formato válido.');
    }

    const dicomUid = typeof data.dicomStudyUid === 'string' ? data.dicomStudyUid.trim() : '';
    if (!dicomUid) {
      errors.push('El UID de estudio DICOM es obligatorio.');
    } else if (dicomUid.length > MAX_DICOM_UID_LENGTH) {
      errors.push(`El UID de estudio DICOM no puede superar los ${MAX_DICOM_UID_LENGTH} caracteres.`);
    }

    const hasIncidents = Boolean(data.hasIncidents);
    const incidentDesc = typeof data.incidentDescription === 'string' ? data.incidentDescription : '';
    if (hasIncidents) {
      if (!incidentDesc.trim()) {
        errors.push('La descripción de la incidencia es obligatoria cuando se indican incidencias.');
      } else if (incidentDesc.length > MAX_TEXT_LENGTH) {
        errors.push(`La descripción de la incidencia no puede superar los ${MAX_TEXT_LENGTH} caracteres.`);
      }
    } else if (incidentDesc.length > MAX_TEXT_LENGTH) {
      errors.push(`La descripción de la incidencia no puede superar los ${MAX_TEXT_LENGTH} caracteres.`);
    }

    const technicalNotes = typeof data.technicalNotes === 'string' ? data.technicalNotes : '';
    if (technicalNotes.length > MAX_TEXT_LENGTH) {
      errors.push(`Las notas técnicas no pueden superar los ${MAX_TEXT_LENGTH} caracteres.`);
    }

    return {
      valid: errors.length === 0,
      errors
    };
  }

  /**
   * Submits the study execution payload to the backend REST API.
   * @param {number|string} appointmentId
   * @param {Object} formData
   * @returns {Promise<Object|null>}
   */
  async submitExecution(appointmentId, formData) {
    if (!this.ensureSession()) {
      return null;
    }

    const mergedData = { ...(formData || {}), appointmentId: appointmentId ?? formData?.appointmentId };
    const validation = this.validateExecution(mergedData);
    if (!validation.valid) {
      if (typeof this.view.showValidationErrors === 'function') {
        this.view.showValidationErrors(validation.errors);
      }
      this.view.showError(validation.errors[0]);
      return null;
    }

    const token = this._getToken();
    const cleanAppointmentId = Number(mergedData.appointmentId);
    const payload = {
      executedAt: mergedData.executedAt.trim(),
      hasIncidents: Boolean(mergedData.hasIncidents),
      incidentDescription: mergedData.incidentDescription?.trim() || null,
      technicalNotes: mergedData.technicalNotes?.trim() || null,
      dicomStudyUid: mergedData.dicomStudyUid.trim()
    };

    this.isLoading = true;
    if (typeof this.view.setLoading === 'function') {
      this.view.setLoading(true);
    }

    try {
      const response = await this.fetchFn(
        `${this.apiBaseUrl}/${cleanAppointmentId}/execution`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`
          },
          body: JSON.stringify(payload)
        }
      );

      if (response.status === 401) {
        this._clearSession();
        this.view.navigateTo(this.loginRoute);
        return null;
      }

      if (!response.ok) {
        const errorBody = await this._safeReadJson(response);
        const errorMessage = errorBody?.message || this._defaultErrorForStatus(response.status);
        this.view.showError(errorMessage);
        return null;
      }

      const execution = await this._safeReadJson(response);
      this.view.showSuccess(execution);
      if (typeof this.view.resetForm === 'function') {
        this.view.resetForm();
      }
      return execution;
    } catch {
      this.view.showError('Error de conexión con el servidor al registrar la realización de la prueba.');
      return null;
    } finally {
      this.isLoading = false;
      if (typeof this.view.setLoading === 'function') {
        this.view.setLoading(false);
      }
    }
  }

  handleLogout() {
    this._clearSession();
    this.view.navigateTo(this.loginRoute);
  }

  _getToken() {
    return this.sessionStore?.getItem('auth_token') || this.sessionStore?.getItem('token') || null;
  }

  _clearSession() {
    if (typeof this.sessionStore?.removeItem === 'function') {
      this.sessionStore.removeItem('auth_token');
      this.sessionStore.removeItem('token');
      this.sessionStore.removeItem('user_role');
      this.sessionStore.removeItem('user_name');
    }
  }

  async _safeReadJson(response) {
    try {
      return await response.json();
    } catch {
      return null;
    }
  }

  _defaultErrorForStatus(status) {
    if (status === 403) {
      return 'No tiene permisos suficientes para registrar la realización de esta prueba.';
    }
    if (status === 404) {
      return 'La cita indicada no existe.';
    }
    if (status === 409) {
      return 'La cita ya fue completada, no está en estado SCHEDULED o el UID DICOM está duplicado.';
    }
    if (status === 400) {
      return 'Los datos introducidos no son válidos.';
    }
    return 'Error interno del servidor al registrar la realización.';
  }
}
