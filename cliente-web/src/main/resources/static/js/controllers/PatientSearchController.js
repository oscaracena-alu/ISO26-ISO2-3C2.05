/**
 * PatientSearchController
 * Coordinates authorization, multicriteria search, debounce and detail modal (CU-ADM-10).
 */
const ALLOWED_ROLES = new Set(['ADMISSION', 'DOCTOR', 'ADMIN', 'ROLE_ADMISSION', 'ROLE_DOCTOR', 'ROLE_ADMIN']);
const DNI_REGEX = /^\d{8}[A-Za-z]$/;

export class PatientSearchController {
  /**
   * @param {import('../views/PatientSearchView.js').PatientSearchView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.fetchFn = options.fetchFn || globalThis.fetch.bind(globalThis);
    this.apiBaseUrl = options.apiBaseUrl || '/api/v1/patients';
    this.loginRoute = options.loginRoute || 'index.html';
    this.dashboardRoute = options.dashboardRoute || 'dashboard.html';
    this.isLoading = false;
  }

  /**
   * Initializes view, checks RBAC session and binds DOM events.
   */
  async init() {
    this.view.render();
    if (!this.checkAuthorization()) {
      return false;
    }

    const name = this.sessionStore.getItem('user_name') || '';
    const role = this.sessionStore.getItem('user_role') || '';
    this.view.setUserHeader(name, role);

    this._bindEvents();
    return true;
  }

  /**
   * Validates active JWT and allowed role in sessionStorage (D-020).
   * @returns {boolean}
   */
  checkAuthorization() {
    const token = this.sessionStore.getItem('auth_token');
    if (!token) {
      this.view.navigateTo(this.loginRoute);
      return false;
    }

    const rawRole = (this.sessionStore.getItem('user_role') || '').trim().toUpperCase();
    if (!ALLOWED_ROLES.has(rawRole)) {
      this.view.showErrorMessage('Acceso restringido: su rol no tiene permisos para consultar pacientes.');
      this.view.navigateTo(this.dashboardRoute);
      return false;
    }

    return true;
  }

  /**
   * Validates search filters and executes GET /api/v1/patients.
   * @param {Object} filters
   */
  async handleSearch(filters = {}) {
    if (this.isLoading) return;

    this.view.clearFieldErrors();
    this.view.hideErrorMessage();

    const validationError = this._validateFilters(filters);
    if (validationError) {
      this.view.showFieldError(validationError.message, validationError.field);
      return;
    }

    const query = this._buildQueryString(filters);
    const url = query ? `${this.apiBaseUrl}?${query}` : this.apiBaseUrl;
    const token = this.sessionStore.getItem('auth_token');

    this.isLoading = true;
    this.view.setLoading(true);

    try {
      const response = await this.fetchFn(url, {
        method: 'GET',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        }
      });

      if (this._handleAuthHttpErrors(response.status)) {
        return;
      }

      if (response.status === 400) {
        const errData = await this._safeJson(response);
        this.view.showErrorMessage(
          (errData && errData.message) || 'Criterios de búsqueda inválidos.'
        );
        return;
      }

      if (!response.ok) {
        this.view.showErrorMessage('Error en el servidor al consultar pacientes.');
        return;
      }

      const patients = await response.json();
      if (!Array.isArray(patients) || patients.length === 0) {
        this.view.renderEmptyState('No se encontraron pacientes coincidentes.');
      } else {
        this.view.renderPatientList(patients, (patientId) =>
          this.handleViewPatientDetail(patientId)
        );
      }
    } catch (_error) {
      this.view.showErrorMessage('Sin conexión con el servidor hospitalario.');
    } finally {
      this.isLoading = false;
      this.view.setLoading(false);
    }
  }

  /**
   * Fetches full patient details by ID and opens the modal.
   * @param {number|string} patientId
   */
  async handleViewPatientDetail(patientId) {
    if (this.isLoading || !patientId) return;

    this.view.hideErrorMessage();
    const token = this.sessionStore.getItem('auth_token');

    this.isLoading = true;
    this.view.setLoading(true);

    try {
      const response = await this.fetchFn(`${this.apiBaseUrl}/${patientId}`, {
        method: 'GET',
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        }
      });

      if (this._handleAuthHttpErrors(response.status)) {
        return;
      }

      if (response.status === 404) {
        this.view.showErrorMessage('Paciente no encontrado.');
        return;
      }

      if (!response.ok) {
        this.view.showErrorMessage(
          'Error al obtener los detalles del paciente. Inténtelo más tarde.'
        );
        return;
      }

      const detail = await response.json();
      this.view.renderPatientDetailModal(detail);
    } catch (_error) {
      this.view.showErrorMessage('Sin conexión con el servidor hospitalario.');
    } finally {
      this.isLoading = false;
      this.view.setLoading(false);
    }
  }

  /**
   * Clears search filters and table results.
   */
  handleClearFilters() {
    this.view.clearFilters();
  }

  /**
   * Logs out and returns to login page.
   */
  handleLogout() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
    this.view.navigateTo(this.loginRoute);
  }

  _bindEvents() {
    if (this.view.form) {
      this.view.form.addEventListener('submit', (event) => {
        event.preventDefault();
        this.handleSearch(this.view.getFilterValues());
      });
    }

    if (this.view.clearBtn) {
      this.view.clearBtn.addEventListener('click', () => this.handleClearFilters());
    }

    if (this.view.logoutBtn) {
      this.view.logoutBtn.addEventListener('click', () => this.handleLogout());
    }

    if (this.view.closeModalBtn) {
      this.view.closeModalBtn.addEventListener('click', () => this.view.closeDetailModal());
    }

    if (this.view.closeModalFooterBtn) {
      this.view.closeModalFooterBtn.addEventListener('click', () =>
        this.view.closeDetailModal()
      );
    }

    if (this.view.modal) {
      this.view.modal.addEventListener('click', (event) => {
        if (event.target === this.view.modal) {
          this.view.closeDetailModal();
        }
      });
    }

    if (typeof document !== 'undefined') {
      document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && this.view.modal && !this.view.modal.hidden) {
          this.view.closeDetailModal();
        }
      });
    }
  }

  _validateFilters(filters) {
    const dni = (filters.dni || '').trim();
    if (dni) {
      if (!DNI_REGEX.test(dni)) {
        return {
          field: 'dni',
          message: 'El DNI debe contener 8 dígitos seguidos de una letra.'
        };
      }
      const expected = 'TRWAGMYFPDXBNJZSQVHLCKE'.charAt(parseInt(dni.slice(0, 8), 10) % 23);
      if (dni.charAt(8).toUpperCase() !== expected) {
        return {
          field: 'dni',
          message: 'La letra de control del DNI no es válida.'
        };
      }
    }

    const birthDate = (filters.birthDate || '').trim();
    if (birthDate) {
      if (!/^\d{4}-\d{2}-\d{2}$/.test(birthDate)) {
        return {
          field: 'birthDate',
          message: 'La fecha de nacimiento debe tener formato AAAA-MM-DD.'
        };
      }
      const parsed = new Date(`${birthDate}T00:00:00Z`);
      if (Number.isNaN(parsed.getTime()) || parsed.toISOString().slice(0, 10) !== birthDate) {
        return {
          field: 'birthDate',
          message: 'La fecha de nacimiento introducida no es válida.'
        };
      }
      const today = new Date().toISOString().slice(0, 10);
      if (birthDate > today) {
        return {
          field: 'birthDate',
          message: 'La fecha de nacimiento no puede ser posterior a hoy.'
        };
      }
    }

    return null;
  }

  _buildQueryString(filters) {
    const params = new URLSearchParams();
    if (filters.dni && filters.dni.trim()) {
      params.set('dni', filters.dni.trim().toUpperCase());
    }
    if (filters.sip && filters.sip.trim()) {
      params.set('sip', filters.sip.trim());
    }
    if (filters.name && filters.name.trim()) {
      params.set('name', filters.name.trim());
    }
    if (filters.birthDate && filters.birthDate.trim()) {
      params.set('birthDate', filters.birthDate.trim());
    }
    if (filters.active === 'true' || filters.active === 'false') {
      params.set('active', filters.active);
    }
    return params.toString();
  }

  _handleAuthHttpErrors(status) {
    if (status === 401) {
      this.sessionStore.removeItem('auth_token');
      this.sessionStore.removeItem('user_role');
      this.sessionStore.removeItem('user_name');
      this.view.navigateTo(`${this.loginRoute}?expired=1`);
      return true;
    }
    if (status === 403) {
      this.view.showErrorMessage('Acceso denegado: no tiene permisos para esta operación.');
      return true;
    }
    return false;
  }

  async _safeJson(response) {
    try {
      return await response.json();
    } catch (_e) {
      return null;
    }
  }
}
