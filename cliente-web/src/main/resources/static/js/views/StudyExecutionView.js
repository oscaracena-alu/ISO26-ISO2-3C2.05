/**
 * StudyExecutionView
 * Presentation layer for recording diagnostic study execution and incidents (CU-MED-05).
 */
export class StudyExecutionView {
  constructor() {
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.form = null;
    this.appointmentIdInput = null;
    this.executedAtInput = null;
    this.dicomStudyUidInput = null;
    this.hasIncidentsCheckbox = null;
    this.incidentDescriptionGroup = null;
    this.incidentDescriptionInput = null;
    this.technicalNotesInput = null;
    this.dicomUidCounter = null;
    this.incidentDescriptionCounter = null;
    this.technicalNotesCounter = null;
    this.validationErrors = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.bannerIcon = null;
    this.submitBtn = null;
    this.submitText = null;
    this.logoutBtn = null;
    this.submitCallback = null;
    this.logoutCallback = null;
  }

  render() {
    this.userNameElem = document.getElementById('execution-user-name');
    this.roleLabelElem = document.getElementById('execution-role-label');
    this.form = document.getElementById('study-execution-form');
    this.appointmentIdInput = document.getElementById('appointment-id');
    this.executedAtInput = document.getElementById('executed-at');
    this.dicomStudyUidInput = document.getElementById('dicom-study-uid');
    this.hasIncidentsCheckbox = document.getElementById('has-incidents');
    this.incidentDescriptionGroup = document.getElementById('incident-description-group');
    this.incidentDescriptionInput = document.getElementById('incident-description');
    this.technicalNotesInput = document.getElementById('technical-notes');
    this.dicomUidCounter = document.getElementById('dicom-uid-counter');
    this.incidentDescriptionCounter = document.getElementById('incident-description-counter');
    this.technicalNotesCounter = document.getElementById('technical-notes-counter');
    this.validationErrors = document.getElementById('validation-errors');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.submitBtn = document.getElementById('submit-execution-btn');
    this.submitText = document.getElementById('submit-btn-text');
    this.logoutBtn = document.getElementById('execution-logout-btn');

    this._bindEvents();
    this.toggleIncidentField(Boolean(this.hasIncidentsCheckbox?.checked));
  }

  onSubmit(callback) {
    this.submitCallback = callback;
  }

  onLogout(callback) {
    this.logoutCallback = callback;
  }

  setUserHeader(name, role) {
    if (this.userNameElem) {
      this.userNameElem.textContent = name || 'Usuario';
    }
    if (this.roleLabelElem) {
      this.roleLabelElem.textContent = role || '';
    }
  }

  toggleIncidentField(enabled) {
    if (this.incidentDescriptionGroup) {
      this.incidentDescriptionGroup.hidden = !enabled;
    }
    if (this.incidentDescriptionInput) {
      this.incidentDescriptionInput.required = Boolean(enabled);
      this.incidentDescriptionInput.setAttribute('aria-required', enabled ? 'true' : 'false');
    }
  }

  setLoading(loading) {
    if (this.submitBtn) {
      this.submitBtn.disabled = Boolean(loading);
    }
    if (this.submitText) {
      this.submitText.textContent = loading ? 'Registrando...' : 'Registrar ejecución';
    }
  }

  setReadOnly(readOnly) {
    const disabled = Boolean(readOnly);
    if (!this.form) {
      return;
    }
    const elements = this.form.querySelectorAll('input, textarea, button[type="submit"]');
    elements.forEach((el) => {
      el.disabled = disabled;
    });
  }

  showValidationErrors(errors) {
    if (!this.validationErrors) {
      return;
    }
    this.validationErrors.textContent = '';
    if (!Array.isArray(errors) || errors.length === 0) {
      this.validationErrors.hidden = true;
      return;
    }
    errors.forEach((err) => {
      const li = document.createElement('li');
      li.textContent = err;
      this.validationErrors.appendChild(li);
    });
    this.validationErrors.hidden = false;
  }

  clearValidationErrors() {
    if (this.validationErrors) {
      this.validationErrors.textContent = '';
      this.validationErrors.hidden = true;
    }
  }

  showSuccess(execution) {
    this.clearValidationErrors();
    if (!this.feedbackBanner || !this.feedbackMessage) {
      return;
    }
    this.feedbackBanner.className = 'feedback-banner success visible';
    if (this.bannerIcon) {
      this.bannerIcon.textContent = 'check_circle';
    }
    const idLabel = execution?.id != null ? ` #${execution.id}` : '';
    const statusLabel = execution?.status || 'COMPLETED';
    this.feedbackMessage.textContent =
      `Realización${idLabel} registrada correctamente (estado: ${statusLabel}).`;
  }

  showError(message) {
    if (!this.feedbackBanner || !this.feedbackMessage) {
      return;
    }
    this.feedbackBanner.className = 'feedback-banner error visible';
    if (this.bannerIcon) {
      this.bannerIcon.textContent = 'error';
    }
    this.feedbackMessage.textContent = message || 'No se pudo registrar la realización de la prueba.';
  }

  resetForm() {
    if (this.form) {
      this.form.reset();
    }
    this.toggleIncidentField(false);
    this._updateCounter(this.dicomStudyUidInput, this.dicomUidCounter, 128);
    this._updateCounter(this.incidentDescriptionInput, this.incidentDescriptionCounter, 2000);
    this._updateCounter(this.technicalNotesInput, this.technicalNotesCounter, 2000);
  }

  navigateTo(route) {
    if (globalThis.location) {
      globalThis.location.href = route;
    }
  }

  _bindEvents() {
    if (this.logoutBtn) {
      this.logoutBtn.addEventListener('click', () => {
        if (typeof this.logoutCallback === 'function') {
          this.logoutCallback();
        }
      });
    }

    if (this.hasIncidentsCheckbox) {
      this.hasIncidentsCheckbox.addEventListener('change', () => {
        this.toggleIncidentField(this.hasIncidentsCheckbox.checked);
      });
    }

    this.dicomStudyUidInput?.addEventListener('input', () => {
      this._updateCounter(this.dicomStudyUidInput, this.dicomUidCounter, 128);
    });
    this.incidentDescriptionInput?.addEventListener('input', () => {
      this._updateCounter(this.incidentDescriptionInput, this.incidentDescriptionCounter, 2000);
    });
    this.technicalNotesInput?.addEventListener('input', () => {
      this._updateCounter(this.technicalNotesInput, this.technicalNotesCounter, 2000);
    });

    if (this.form) {
      this.form.addEventListener('reset', () => {
        setTimeout(() => {
          this.toggleIncidentField(false);
          this.clearValidationErrors();
          this._updateCounter(this.dicomStudyUidInput, this.dicomUidCounter, 128);
          this._updateCounter(this.incidentDescriptionInput, this.incidentDescriptionCounter, 2000);
          this._updateCounter(this.technicalNotesInput, this.technicalNotesCounter, 2000);
        }, 0);
      });

      this.form.addEventListener('submit', (event) => {
        event.preventDefault();
        if (typeof this.submitCallback === 'function') {
          this.submitCallback({
            appointmentId: this.appointmentIdInput?.value ?? '',
            executedAt: this.executedAtInput?.value ?? '',
            dicomStudyUid: this.dicomStudyUidInput?.value ?? '',
            hasIncidents: Boolean(this.hasIncidentsCheckbox?.checked),
            incidentDescription: this.incidentDescriptionInput?.value ?? '',
            technicalNotes: this.technicalNotesInput?.value ?? ''
          });
        }
      });
    }
  }

  _updateCounter(input, counterElem, max) {
    if (!input || !counterElem) {
      return;
    }
    const len = (input.value || '').length;
    counterElem.textContent = `${len} / ${max}`;
  }
}
