/**
 * ImagingViewerController
 * Coordinates the DICOM reports and images consultation flow (CU-MED-07):
 * JWT session verification, parameter validation and consumption of
 * GET /api/v1/patients/{patientId}/imaging-studies and
 * GET /api/v1/imaging-studies/{studyUid}/dicom.
 */
const MAX_STUDY_UID_LENGTH = 128;
const DOCTOR_ROLES = new Set(['DOCTOR', 'MEDICO']);

export class ImagingViewerController {
  /**
   * @param {import('../views/ImagingViewerView.js').ImagingViewerView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiBaseUrl = options.apiBaseUrl || '/api/v1';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.fetchFn = options.fetchFn || ((...args) => globalThis.fetch(...args));
    this.loginRoute = options.loginRoute || 'index.html';
    this.studies = [];
    this.currentStudy = null;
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
      this.view.showError('Su perfil no tiene permisos para consultar informes e imágenes DICOM.');
      if (typeof this.view.setReadOnly === 'function') {
        this.view.setReadOnly(true);
      }
      return false;
    }

    this.view.setUserHeader(name, role);
    if (typeof this.view.onSearch === 'function') {
      this.view.onSearch((patientId) => this.loadPatientStudies(patientId));
    }
    if (typeof this.view.onSelectStudy === 'function') {
      this.view.onSelectStudy((studyUid) => this.loadDicomStudy(studyUid));
    }
    if (typeof this.view.onCloseDetail === 'function') {
      this.view.onCloseDetail(() => this.hideDetail());
    }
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
   * Parses the patient identifier entered by the user.
   * Accepts integer numbers or numeric strings greater than zero.
   * @param {number|string|null|undefined} value
   * @returns {{ valid: boolean, value: number|null, error: string|null }}
   */
  parsePatientId(value) {
    const invalid = {
      valid: false,
      value: null,
      error: 'El identificador de paciente debe ser un número entero positivo.'
    };

    if (value === null || value === undefined || String(value).trim() === '') {
      return { ...invalid, error: 'El identificador de paciente es obligatorio.' };
    }

    const raw = String(value).trim();
    if (!/^\d+$/.test(raw)) {
      return invalid;
    }

    const parsed = Number(raw);
    if (!Number.isSafeInteger(parsed) || parsed <= 0) {
      return invalid;
    }

    return { valid: true, value: parsed, error: null };
  }

  /**
   * Validates the DICOM study identifier.
   * @param {string|null|undefined} studyUid
   * @returns {string|null} Error message or null when the value is valid.
   */
  validateStudyUid(studyUid) {
    const uid = typeof studyUid === 'string' ? studyUid.trim() : '';
    if (!uid) {
      return 'El identificador del estudio es obligatorio.';
    }
    if (uid.length > MAX_STUDY_UID_LENGTH) {
      return `El identificador del estudio no puede superar los ${MAX_STUDY_UID_LENGTH} caracteres.`;
    }
    return null;
  }

  /**
   * Loads the imaging studies and report summaries of a patient.
   * @param {number|string} patientId
   * @returns {Promise<Array<Object>|null>}
   */
  async loadPatientStudies(patientId) {
    if (!this.ensureSession()) {
      return null;
    }

    const parsed = this.parsePatientId(patientId);
    if (!parsed.valid) {
      this.view.showValidationError(parsed.error);
      return null;
    }

    if (typeof this.view.clearValidationError === 'function') {
      this.view.clearValidationError();
    }

    this._setLoading(true);
    try {
      const response = await this.fetchFn(
        `${this.apiBaseUrl}/patients/${parsed.value}/imaging-studies`,
        {
          method: 'GET',
          headers: {
            Accept: 'application/json',
            Authorization: `Bearer ${this._getToken()}`
          }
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

      const payload = await this._safeReadJson(response);
      const studies = Array.isArray(payload) ? payload : [];
      this.studies = studies;
      this.view.renderStudies(studies);
      return studies;
    } catch {
      this.view.showError(
        'Error de conexión con el servidor al consultar los informes e imágenes DICOM.'
      );
      return null;
    } finally {
      this._setLoading(false);
    }
  }

  /**
   * Loads the DICOM metadata, WADO references and report of a study.
   * @param {string} studyUid
   * @returns {Promise<Object|null>}
   */
  async loadDicomStudy(studyUid) {
    if (!this.ensureSession()) {
      return null;
    }

    const validationError = this.validateStudyUid(studyUid);
    if (validationError) {
      this.view.showValidationError(validationError);
      return null;
    }

    if (typeof this.view.clearValidationError === 'function') {
      this.view.clearValidationError();
    }

    const uid = studyUid.trim();
    this._setLoading(true);
    try {
      const response = await this.fetchFn(
        `${this.apiBaseUrl}/imaging-studies/${encodeURIComponent(uid)}/dicom`,
        {
          method: 'GET',
          headers: {
            Accept: 'application/json',
            Authorization: `Bearer ${this._getToken()}`
          }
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

      const detail = await this._safeReadJson(response);
      this.currentStudy = detail;
      this.view.renderDicomViewer(detail);
      return detail;
    } catch {
      this.view.showError(
        'Error de conexión con el servidor al recuperar el estudio DICOM.'
      );
      return null;
    } finally {
      this._setLoading(false);
    }
  }

  hideDetail() {
    this.currentStudy = null;
    if (typeof this.view.hideDetail === 'function') {
      this.view.hideDetail();
    }
  }

  handleLogout() {
    this._clearSession();
    this.view.navigateTo(this.loginRoute);
  }

  _setLoading(loading) {
    this.isLoading = Boolean(loading);
    if (typeof this.view.setLoading === 'function') {
      this.view.setLoading(this.isLoading);
    }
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
    if (status === 400) {
      return 'Los datos de la consulta no son válidos.';
    }
    if (status === 403) {
      return 'No tiene permisos suficientes para consultar informes e imágenes DICOM.';
    }
    if (status === 404) {
      return 'No se ha encontrado el paciente o el estudio solicitado.';
    }
    if (status === 502) {
      return 'El sistema PACS no está disponible en este momento. Inténtelo de nuevo más tarde.';
    }
    return 'No se ha podido completar la consulta de informes e imágenes.';
  }
}
