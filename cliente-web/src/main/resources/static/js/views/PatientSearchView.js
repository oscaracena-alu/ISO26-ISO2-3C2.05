/**
 * PatientSearchView
 * Presentation layer for patient search and detail consultation (CU-ADM-10).
 * Uses textContent strictly for XSS prevention.
 */
export class PatientSearchView {
  constructor() {
    this.form = null;
    this.dniInput = null;
    this.sipInput = null;
    this.nameInput = null;
    this.birthDateInput = null;
    this.activeSelect = null;
    this.searchBtn = null;
    this.clearBtn = null;
    this.logoutBtn = null;
    this.userNameElem = null;
    this.userRoleElem = null;
    this.validationErrorElem = null;
    this.statusBanner = null;
    this.loadingIndicator = null;
    this.emptyState = null;
    this.emptyStateMessage = null;
    this.tableWrapper = null;
    this.tableBody = null;
    this.resultsCountElem = null;
    this.modal = null;
    this.closeModalBtn = null;
    this.closeModalFooterBtn = null;
    this.lastFocusedTrigger = null;
  }

  /**
   * Initializes DOM references.
   */
  render() {
    this.form = document.getElementById('patient-search-form');
    this.dniInput = document.getElementById('filter-dni');
    this.sipInput = document.getElementById('filter-sip');
    this.nameInput = document.getElementById('filter-name');
    this.birthDateInput = document.getElementById('filter-birthdate');
    this.birthDatePickerBtn = document.getElementById('btn-birthdate-picker');
    this.birthDatePicker = document.getElementById('filter-birthdate-picker');
    this.activeSelect = document.getElementById('filter-active');
    this.searchBtn = document.getElementById('btn-search-patients');
    this.clearBtn = document.getElementById('btn-clear-filters');
    this.logoutBtn = document.getElementById('btn-logout');
    this.userNameElem = document.getElementById('user-display-name');
    this.userRoleElem = document.getElementById('user-role-badge');
    this.validationErrorElem = document.getElementById('form-validation-error');
    this.statusBanner = document.getElementById('status-banner');
    this.loadingIndicator = document.getElementById('loading-indicator');
    this.emptyState = document.getElementById('empty-state');
    this.emptyStateMessage = document.getElementById('empty-state-message');
    this.tableWrapper = document.getElementById('results-table-wrapper');
    this.tableBody = document.getElementById('patients-table-body');
    this.resultsCountElem = document.getElementById('results-count');
    this.modal = document.getElementById('patient-detail-modal');
    this.closeModalBtn = document.getElementById('btn-close-modal');
    this.closeModalFooterBtn = document.getElementById('btn-modal-close-footer');
    this.toastContainer = document.getElementById('toast-container');

    this._bindDatePicker();
  }

  _bindDatePicker() {
    if (this.birthDatePickerBtn && this.birthDatePicker) {
      this.birthDatePickerBtn.addEventListener('click', () => {
        const current = this.birthDateInput ? this.birthDateInput.value.trim() : '';
        if (/^\d{4}-\d{2}-\d{2}$/.test(current)) {
          this.birthDatePicker.value = current;
        }
        if (typeof this.birthDatePicker.showPicker === 'function') {
          this.birthDatePicker.showPicker();
        } else {
          this.birthDatePicker.click();
        }
      });
    }
    if (this.birthDatePicker && this.birthDateInput) {
      this.birthDatePicker.addEventListener('change', () => {
        if (this.birthDatePicker.value) {
          this.birthDateInput.value = this.birthDatePicker.value;
        }
      });
    }
  }

  /**
   * Sets header user info.
   * @param {string} name
   * @param {string} role
   */
  setUserHeader(name, role) {
    if (this.userNameElem) {
      this.userNameElem.textContent = name || 'Usuario';
    }
    if (this.userRoleElem) {
      this.userRoleElem.textContent = role || '';
    }
  }

  /**
   * Returns current filter values from the form.
   * @returns {{dni: string, sip: string, name: string, birthDate: string, active: string}}
   */
  getFilterValues() {
    return {
      dni: this.dniInput ? this.dniInput.value.trim() : '',
      sip: this.sipInput ? this.sipInput.value.trim() : '',
      name: this.nameInput ? this.nameInput.value.trim() : '',
      birthDate: this.birthDateInput ? this.birthDateInput.value.trim() : '',
      active: this.activeSelect ? this.activeSelect.value : ''
    };
  }

  /**
   * Resets filter inputs and clears results table.
   */
  clearFilters() {
    if (this.dniInput) this.dniInput.value = '';
    if (this.sipInput) this.sipInput.value = '';
    if (this.nameInput) this.nameInput.value = '';
    if (this.birthDateInput) this.birthDateInput.value = '';
    if (this.activeSelect) this.activeSelect.value = '';
    this.clearFieldErrors();
    this.hideErrorMessage();
    if (this.tableBody) this.tableBody.replaceChildren();
    if (this.tableWrapper) this.tableWrapper.hidden = true;
    if (this.emptyState) this.emptyState.hidden = true;
    if (this.resultsCountElem) this.resultsCountElem.textContent = '0 pacientes';
  }

  /**
   * Renders patient summary rows safely using textContent.
   * @param {Array<Object>} patients
   * @param {Function} onSelectPatient
   */
  renderPatientList(patients, onSelectPatient) {
    if (!this.tableBody) return;
    this.tableBody.replaceChildren();
    if (this.emptyState) this.emptyState.hidden = true;

    const list = Array.isArray(patients) ? patients : [];
    if (this.resultsCountElem) {
      const label = list.length === 1 ? '1 paciente' : `${list.length} pacientes`;
      this.resultsCountElem.textContent = label;
    }

    if (list.length === 0) {
      this.renderEmptyState('No se encontraron pacientes coincidentes.');
      return;
    }

    list.forEach((patient) => {
      const tr = document.createElement('tr');
      this._appendTextCell(tr, patient.dni || '—');
      this._appendTextCell(tr, patient.sip || '—');
      this._appendTextCell(
        tr,
        `${patient.firstName || ''} ${patient.lastName || ''}`.trim() || '—'
      );
      this._appendTextCell(tr, patient.birthDate || '—');
      this._appendTextCell(tr, patient.gender || '—');
      this._appendTextCell(tr, patient.phone || '—');

      const statusTd = document.createElement('td');
      const statusBadge = document.createElement('span');
      statusBadge.className = patient.active
        ? 'badge-status active'
        : 'badge-status inactive';
      statusBadge.textContent = patient.active ? 'Activo' : 'Inactivo';
      statusTd.appendChild(statusBadge);
      tr.appendChild(statusTd);

      const actionTd = document.createElement('td');
      const detailBtn = document.createElement('button');
      detailBtn.type = 'button';
      detailBtn.className = 'btn-view-detail';
      detailBtn.textContent = 'Ver Ficha';
      detailBtn.addEventListener('click', () => {
        this.lastFocusedTrigger = detailBtn;
        if (onSelectPatient) onSelectPatient(patient.id);
      });
      actionTd.appendChild(detailBtn);
      tr.appendChild(actionTd);

      this.tableBody.appendChild(tr);
    });

    if (this.tableWrapper) this.tableWrapper.hidden = false;
  }

  /**
   * Displays empty state message.
   * @param {string} message
   */
  renderEmptyState(message) {
    if (this.tableWrapper) this.tableWrapper.hidden = true;
    if (this.tableBody) this.tableBody.replaceChildren();
    if (this.resultsCountElem) this.resultsCountElem.textContent = '0 pacientes';
    if (this.emptyStateMessage) {
      this.emptyStateMessage.textContent =
        message || 'No se encontraron pacientes coincidentes.';
    }
    if (this.emptyState) this.emptyState.hidden = false;
  }

  /**
   * Populates and opens the patient detail modal.
   * @param {Object} patient
   */
  renderPatientDetailModal(patient) {
    if (!patient || !this.modal) return;

    this._setText('detail-id', patient.id != null ? String(patient.id) : '—');
    this._setText('detail-dni', patient.dni || '—');
    this._setText('detail-sip', patient.sip || '—');
    this._setText(
      'detail-fullname',
      `${patient.firstName || ''} ${patient.lastName || ''}`.trim() || '—'
    );
    this._setText('detail-birthdate', patient.birthDate || '—');
    this._setText('detail-gender', patient.gender || '—');
    this._setText('detail-phone', patient.phone || 'No disponible');
    this._setText('detail-email', patient.email || 'No disponible');
    this._setText('detail-address', patient.address || 'No disponible');
    this._setText('detail-active', patient.active ? 'Activo' : 'Inactivo');
    this._setText('detail-created-at', patient.createdAt || '—');
    this._setText('detail-updated-at', patient.updatedAt || 'Sin modificaciones');

    this.modal.hidden = false;
    if (this.closeModalBtn) this.closeModalBtn.focus();
  }

  /**
   * Closes the patient detail modal and restores focus.
   */
  closeDetailModal() {
    if (this.modal) this.modal.hidden = true;
    if (this.lastFocusedTrigger && typeof this.lastFocusedTrigger.focus === 'function') {
      this.lastFocusedTrigger.focus();
    }
  }

  /**
   * Toggles loading spinner and disables action buttons.
   * @param {boolean} isLoading
   */
  setLoading(isLoading) {
    if (this.loadingIndicator) this.loadingIndicator.hidden = !isLoading;
    if (this.searchBtn) this.searchBtn.disabled = Boolean(isLoading);
    if (this.clearBtn) this.clearBtn.disabled = Boolean(isLoading);
  }

  /**
   * Shows an inline validation error and marks invalid fields.
   * @param {string} message
   * @param {string} [field]
   */
  showFieldError(message, field) {
    this.clearFieldErrors();
    if (field === 'dni' && this.dniInput) this.dniInput.classList.add('is-invalid');
    if (field === 'sip' && this.sipInput) this.sipInput.classList.add('is-invalid');
    if (field === 'birthDate' && this.birthDateInput) {
      this.birthDateInput.classList.add('is-invalid');
    }
    if (this.validationErrorElem) {
      this.validationErrorElem.textContent = message;
      this.validationErrorElem.hidden = false;
    }
  }

  clearFieldErrors() {
    if (this.dniInput) this.dniInput.classList.remove('is-invalid');
    if (this.sipInput) this.sipInput.classList.remove('is-invalid');
    if (this.birthDateInput) this.birthDateInput.classList.remove('is-invalid');
    if (this.validationErrorElem) {
      this.validationErrorElem.textContent = '';
      this.validationErrorElem.hidden = true;
    }
  }

  /**
   * Displays an error or warning banner.
   * @param {string} message
   */
  showErrorMessage(message) {
    if (!this.statusBanner) return;
    this.statusBanner.classList.remove('success');
    this.statusBanner.textContent = message;
    this.statusBanner.hidden = false;
  }

  /**
   * Displays a discreet auto-dismiss toast notification (or banner fallback).
   * @param {string} message
   */
  showSuccessMessage(message) {
    if (this.toastContainer) {
      const toast = document.createElement('div');
      toast.className = 'toast toast-success';
      toast.setAttribute('role', 'status');

      const icon = document.createElement('span');
      icon.className = 'material-symbols-outlined';
      icon.setAttribute('aria-hidden', 'true');
      icon.textContent = 'check_circle';

      const text = document.createElement('span');
      text.textContent = message;

      const closeBtn = document.createElement('button');
      closeBtn.type = 'button';
      closeBtn.className = 'toast-close';
      closeBtn.setAttribute('aria-label', 'Cerrar aviso');
      const closeIcon = document.createElement('span');
      closeIcon.className = 'material-symbols-outlined';
      closeIcon.setAttribute('aria-hidden', 'true');
      closeIcon.textContent = 'close';
      closeBtn.appendChild(closeIcon);
      closeBtn.addEventListener('click', () => toast.remove());

      toast.appendChild(icon);
      toast.appendChild(text);
      toast.appendChild(closeBtn);
      this.toastContainer.appendChild(toast);

      setTimeout(() => {
        if (toast.isConnected) toast.remove();
      }, 4000);
      return;
    }

    if (!this.statusBanner) return;
    this.statusBanner.classList.add('success');
    this.statusBanner.textContent = message;
    this.statusBanner.hidden = false;
  }

  hideErrorMessage() {
    if (!this.statusBanner) return;
    this.statusBanner.classList.remove('success');
    this.statusBanner.textContent = '';
    this.statusBanner.hidden = true;
  }

  /**
   * Sets the DNI filter input value.
   * @param {string} dni
   */
  setDniFilter(dni) {
    if (this.dniInput) {
      this.dniInput.value = dni || '';
    }
  }

  /**
   * Navigates to another MPA page.
   * @param {string} route
   */
  navigateTo(route) {
    if (globalThis.location) {
      globalThis.location.assign(route);
    }
  }

  _appendTextCell(tr, text) {
    const td = document.createElement('td');
    td.textContent = text;
    tr.appendChild(td);
  }

  _setText(id, text) {
    const elem = document.getElementById(id);
    if (elem) elem.textContent = text;
  }
}
