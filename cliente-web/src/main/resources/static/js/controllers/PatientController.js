
/**
 * PatientController
 * Presentation controller handling patient registration (CU-ADM-01).
 * Communicates with the REST API exposed by the server: /api/v1/patients.
 */
import { Patient } from '../models/Patient.js';

export class PatientController {
  /**
   * @param {import('../views/PatientView.js').PatientView} view
   * @param {Object} [options] - Optional configurations
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/patients';
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.onSuccess = typeof options.onSuccess === 'function' ? options.onSuccess : null;
  }

  /**
   * Initializes controller hooks and validates the current session.
   */
  init() {
    this.view.render();

    if (!this.ensureSession()) {
      return false;
    }

    this.view.onRegisterSubmit((data) => {
      this.handleRegistration(data);
    });

    return true;
  }

  /**
   * Verifies that an authentication token exists in sessionStorage.
   * @returns {boolean} True when an authenticated session is available
   */
  ensureSession() {
    if (!this.sessionStore.getItem('auth_token')) {
      this.view.navigateTo(this.loginRoute);
      return false;
    }

    return true;
  }

  /**
   * Registers a patient through POST /api/v1/patients.
   * @param {Object} data - Patient data collected by the view
   */
  async handleRegistration(data) {
    const patient = new Patient(data);

    this.view.setLoading(true);

    try {
      const response = await fetch(this.apiEndpoint, {
        method: 'POST',
        headers: this.buildHeaders(),
        body: JSON.stringify(patient)
      });

      if (response.status === 201) {
        this.view.clearForm();
        this.view.showSuccessMessage('Paciente registrado correctamente.');
        if (this.onSuccess) {
          this.onSuccess(patient);
        }
        return;
      }

      if (response.status === 400) {
        const errorPayload = await response.json().catch(() => null);
        this.view.showErrorMessage(
          errorPayload?.message || 'Los datos enviados no son válidos. Revise el formulario.'
        );
        return;
      }

      if (response.status === 401) {
        this.clearSession();
        this.view.showErrorMessage(
          'Su sesión ha caducado. Vuelva a iniciar sesión.'
        );
        this.view.navigateTo(this.loginRoute);
        return;
      }

      if (response.status === 403) {
        this.view.showErrorMessage(
          'No tiene permisos para registrar pacientes.'
        );
        return;
      }

      if (response.status === 409) {
        const errorPayload = await response.json().catch(() => null);
        this.view.showErrorMessage(
          errorPayload?.message || 'Ya existe un paciente con esos datos.'
        );
        return;
      }

      this.view.showErrorMessage(
        `Error inesperado del servidor (${response.status}).`
      );

    } catch (networkError) {
      this.view.showErrorMessage(
        'Error de conectividad: no es posible conectar con el servidor hospitalario.'
      );

    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Builds the standard headers required by the REST API.
   * @returns {Object} HTTP headers
   */
  buildHeaders() {
    return {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      'Authorization': `Bearer ${this.sessionStore.getItem('auth_token')}`
    };
  }

  /**
   * Clears stored authentication keys from sessionStorage.
   */
  clearSession() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
  }
}
