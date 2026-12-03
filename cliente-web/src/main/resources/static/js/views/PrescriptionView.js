/**
 * PrescriptionView
 * Presentation layer for the diagnostic test prescription form (CU-MED-01).
 * Renders patient and test type options using textContent to prevent XSS and
 * exposes explicit success, error, validation and loading states.
 */
export class PrescriptionView {
  constructor() {
    this.app = null;
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.form = null;
    this.patientSelect = null;
    this.testTypeSelect = null;
    this.prioritySelect = null;
    this.clinicalDataInput = null;
    this.medicalJustificationInput = null;
    this.observationsInput = null;
    this.clinicalDataCounter = null;
    this.medicalJustificationCounter = null;
    this.observationsCounter = null;
    this.validationErrors = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.bannerIcon = null;
    this.submitBtn = null;
    this.submitText = null;
    this.patients = [];
    this.testTypes = [];
    this.isLoading = false;
    this.isReadOnly = false;
    this.submitCallback = null;
  }

  /**
   * Initializes DOM references and binds the form events.
   */
  render() {
    this.app = document.getElementById('prescription-app');
    this.userNameElem = document.getElementById('prescription-user-name');
    this.roleLabelElem = document.getElementById('prescription-role-label');
    this.form = document.getElementById('prescription-form');
    this.patientSelect = document.getElementById('patient-id');
    this.testTypeSelect = document.getElementById('test-type-id');
    this.prioritySelect = document.getElementById('priority');
    this.clinicalDataInput = document.getElementById('clinical-data');
    this.medicalJustificationInput = document.getElementById('medical-justification');
    this.observationsInput = document.getElementById('observations');
    this.clinicalDataCounter = document.getElementById('clinical-data-counter');
    this.medicalJustificationCounter =
      document.getElementById('medical-justification-counter');
    this.observationsCounter = document.getElementById('observations-counter');
    this.validationErrors = document.getElementById('validation-errors');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.submitBtn = document.getElementById('submit-prescription-btn');
    this.submitText = document.getElementById('submit-btn-text');

    this._bindEvents();
  }

  /**
   * Registers the callback invoked when the prescription form is submitted.
   * @param {Function} callback - Receives the collected form data
   */
  onSubmit(callback) {
    this.submitCallback = callback;
  }

  /**
   * Updates the header with the authenticated user details.
   * @param {string} name - Display name of the user
   * @param {string} role - Raw role code
   */
  setUserHeader(name, role) {
    if (this.userNameElem) {
      this.userNameElem.textContent = name || 'Usuario';
    }
    if (this.roleLabelElem) {
      this.roleLabelElem.textContent = role || '';
    }
  }

  /**
   * Populates the patient selector preserving the current selection.
   * @param {Array<Object>} patients - Active patients returned by the server
   */
  showPatients(patients) {
    this.patients = Array.isArray(patients) ? patients : [];
    if (!this.patientSelect) return;

    const previousValue = this.patientSelect.value;
    this.patientSelect.innerHTML = '';

    const placeholder = document.createElement('option');
    placeholder.value = '';
    placeholder.textContent = 'Seleccione un paciente';
    this.patientSelect.appendChild(placeholder);

    this.patients.forEach((patient) => {
      const option = document.createElement('option');
      option.value = String(patient.id ?? '');
      option.textContent = this._formatPatient(patient);
      this.patientSelect.appendChild(option);
    });

    this.patientSelect.value = previousValue;
    if (this.patientSelect.value !== previousValue) {
      this.patientSelect.value = '';
    }
  }

  /**
   * Populates the diagnostic test selector preserving the current selection.
   * @param {Array<Object>} testTypes - Active procedures returned by the server
   */
  showTestTypes(testTypes) {
    this.testTypes = Array.isArray(testTypes) ? testTypes : [];
    if (!this.testTypeSelect) return;

    const previousValue = this.testTypeSelect.value;
    this.testTypeSelect.innerHTML = '';

    const placeholder = document.createElement('option');
    placeholder.value = '';
    placeholder.textContent = 'Seleccione una prueba';
    this.testTypeSelect.appendChild(placeholder);

    this.testTypes.forEach((testType) => {
      const option = document.createElement('option');
      option.value = String(testType.id ?? '');
      option.textContent = this._formatTestType(testType);
      this.testTypeSelect.appendChild(option);
    });

    this.testTypeSelect.value = previousValue;
    if (this.testTypeSelect.value !== previousValue) {
      this.testTypeSelect.value = '';
    }
  }

  /**
   * Collects the current values of the prescription form.
   * @returns {Object} Raw form data as entered by the user
   */
  getFormData() {
    return {
      patientId: this.patientSelect ? this.patientSelect.value : '',
      testTypeId: this.testTypeSelect ? this.testTypeSelect.value : '',
      priority: this.prioritySelect ? this.prioritySelect.value : '',
      clinicalData: this.clinicalDataInput ? this.clinicalDataInput.value : '',
      medicalJustification: this.medicalJustificationInput
        ? this.medicalJustificationInput.value
        : '',
      observations: this.observationsInput ? this.observationsInput.value : ''
    };
  }

  /**
   * Displays a success banner with the provided message.
   * @param {string} message - Confirmation description, including the created id
   */
  showSuccess(message) {
    this._displayBanner(message, 'success');
  }

  /**
   * Displays an error banner with the provided message.
   * @param {string} message - Error description
   */
  showError(message) {
    this._displayBanner(message, 'error');
  }

  /**
   * Alias kept for consistency with the other cliente-web views.
   * @param {string} message - Confirmation description
   */
  showSuccessMessage(message) {
    this.showSuccess(message);
  }

  /**
   * Alias kept for consistency with the other cliente-web views.
   * @param {string} message - Error description
   */
  showErrorMessage(message) {
    this.showError(message);
  }

  /**
   * Renders the list of client-side validation errors.
   * @param {Array<string>} errors - Validation messages
   */
  showValidationErrors(errors) {
    if (!this.validationErrors) return;

    const messages = Array.isArray(errors) ? errors : [];
    this.validationErrors.innerHTML = '';

    messages.forEach((message) => {
      const item = document.createElement('li');
      item.textContent = message;
      this.validationErrors.appendChild(item);
    });

    this.validationErrors.hidden = messages.length === 0;
  }

  /**
   * Hides the validation error list.
   */
  clearValidationErrors() {
    if (!this.validationErrors) return;
    this.validationErrors.innerHTML = '';
    this.validationErrors.hidden = true;
  }

  /**
   * Clears every visible validation and feedback message.
   */
  clearErrors() {
    this.clearValidationErrors();
    this.clearFeedback();
  }

  /**
   * Hides the active feedback banner.
   */
  clearFeedback() {
    if (this.feedbackBanner) {
      this.feedbackBanner.classList.remove('visible', 'success', 'error');
    }
    if (this.feedbackMessage) {
      this.feedbackMessage.textContent = '';
    }
  }

  /**
   * Controls the loading state of the interactive controls.
   * @param {boolean} isLoading - Whether a network request is in progress
   * @param {string} [loadingLabel] - Text shown on the submit button while loading
   */
  setLoading(isLoading, loadingLabel = 'Registrando...') {
    this.isLoading = isLoading;

    if (this.app) {
      this.app.classList.toggle('is-loading', isLoading);
    }
    if (this.submitBtn) {
      this.submitBtn.disabled = isLoading || this.isReadOnly;
      this.submitBtn.classList.toggle('loading', isLoading);
    }
    if (this.submitText) {
      this.submitText.textContent = isLoading
        ? loadingLabel
        : 'Registrar prescripción';
    }
  }

  /**
   * Disables the form for roles without prescription permissions.
   * @param {boolean} isReadOnly - Whether the current role may not prescribe
   */
  setReadOnly(isReadOnly) {
    this.isReadOnly = isReadOnly;

    [
      this.patientSelect,
      this.testTypeSelect,
      this.prioritySelect,
      this.clinicalDataInput,
      this.medicalJustificationInput,
      this.observationsInput,
      this.submitBtn
    ].forEach((control) => {
      if (control) {
        control.disabled = isReadOnly;
      }
    });

    if (this.submitBtn && !isReadOnly) {
      this.submitBtn.disabled = this.isLoading;
    }
  }

  /**
   * Resets the form fields and their character counters after a success.
   */
  resetForm() {
    if (this.form) {
      this.form.reset();
    }
    if (this.prioritySelect) {
      this.prioritySelect.value = 'NORMAL';
    }
    this._refreshCounters();
    this.clearValidationErrors();
  }

  /**
   * Navigates the browser to the specified route.
   * @param {string} route - Target destination path
   */
  navigateTo(route) {
    window.location.assign(route);
  }

  /**
   * Builds a readable patient label for the selector.
   * @private
   */
  _formatPatient(patient) {
    const firstName = String(patient.firstName ?? '').trim();
    const lastName = String(patient.lastName ?? '').trim();
    const fullName = `${firstName} ${lastName}`.trim();
    const dni = String(patient.dni ?? '').trim();
    const base = fullName || `Paciente #${patient.id ?? ''}`;
    return dni ? `${base} — DNI ${dni}` : base;
  }

  /**
   * Builds a readable diagnostic test label for the selector.
   * @private
   */
  _formatTestType(testType) {
    const name = String(testType.name ?? '').trim();
    const type = String(testType.type ?? '').trim();

    if (name && type) {
      return `${name} — ${type}`;
    }
    return name || type || `Prueba #${testType.id ?? ''}`;
  }

  /**
   * Internal helper to attach UI events.
   * @private
   */
  _bindEvents() {
    if (this.form) {
      this.form.addEventListener('submit', (event) => {
        event.preventDefault();
        this.clearValidationErrors();
        this.clearFeedback();
        if (this.submitCallback) {
          this.submitCallback(this.getFormData());
        }
      });
    }

    if (this.clinicalDataInput) {
      this.clinicalDataInput.addEventListener('input', () => {
        this._updateCounter(this.clinicalDataInput, this.clinicalDataCounter, 2000);
      });
    }
    if (this.medicalJustificationInput) {
      this.medicalJustificationInput.addEventListener('input', () => {
        this._updateCounter(
          this.medicalJustificationInput,
          this.medicalJustificationCounter,
          2000
        );
      });
    }
    if (this.observationsInput) {
      this.observationsInput.addEventListener('input', () => {
        this._updateCounter(this.observationsInput, this.observationsCounter, 1000);
      });
    }

    this._refreshCounters();
  }

  /**
   * Updates every character counter from the current textarea values.
   * @private
   */
  _refreshCounters() {
    this._updateCounter(this.clinicalDataInput, this.clinicalDataCounter, 2000);
    this._updateCounter(
      this.medicalJustificationInput,
      this.medicalJustificationCounter,
      2000
    );
    this._updateCounter(this.observationsInput, this.observationsCounter, 1000);
  }

  /**
   * Updates one character counter and its near-limit warning state.
   * @private
   */
  _updateCounter(textarea, counter, maxLength) {
    if (!counter) return;

    const length = textarea && typeof textarea.value === 'string'
      ? textarea.value.length
      : 0;
    counter.textContent = `${length} / ${maxLength}`;
    counter.classList.toggle('near-limit', length >= maxLength * 0.9);
  }

  /**
   * Internal helper to render messages in the feedback banner.
   * @private
   */
  _displayBanner(message, type) {
    if (!this.feedbackBanner || !this.feedbackMessage) return;

    this.feedbackBanner.classList.remove('success', 'error');
    this.feedbackBanner.classList.add('visible', type);
    if (this.bannerIcon) {
      this.bannerIcon.textContent = type === 'success' ? 'check_circle' : 'error';
    }
    this.feedbackMessage.textContent = message;
  }
}
