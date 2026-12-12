/**
 * AppointmentAssignView
 * Presentation layer for the diagnostic appointment assignment form (CU-ADM-04).
 * Renders status messages with textContent to prevent XSS and exposes explicit
 * success, error, validation and loading states.
 */
export class AppointmentAssignView {
  constructor() {
    this.app = null;
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.form = null;
    this.prescriptionInput = null;
    this.roomInput = null;
    this.scheduledStartInput = null;
    this.notesInput = null;
    this.notesCounter = null;
    this.validationErrors = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.bannerIcon = null;
    this.submitBtn = null;
    this.submitText = null;
    this.isLoading = false;
    this.isReadOnly = false;
    this.submitCallback = null;
  }

  /**
   * Initializes DOM references and binds the form events.
   */
  render() {
    this.app = document.getElementById('appointment-app');
    this.userNameElem = document.getElementById('appointment-user-name');
    this.roleLabelElem = document.getElementById('appointment-role-label');
    this.form = document.getElementById('appointment-form');
    this.prescriptionInput = document.getElementById('prescription-id');
    this.roomInput = document.getElementById('room-id');
    this.scheduledStartInput = document.getElementById('scheduled-start');
    this.notesInput = document.getElementById('notes');
    this.notesCounter = document.getElementById('notes-counter');
    this.validationErrors = document.getElementById('validation-errors');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.submitBtn = document.getElementById('submit-appointment-btn');
    this.submitText = document.getElementById('submit-btn-text');

    this._bindEvents();
  }

  /**
   * Registers the callback invoked when the appointment form is submitted.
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
   * Collects the current values of the appointment form.
   * @returns {Object} Raw form data as entered by the user
   */
  getFormData() {
    return {
      prescriptionId: this.prescriptionInput ? this.prescriptionInput.value : '',
      roomId: this.roomInput ? this.roomInput.value : '',
      scheduledStart: this.scheduledStartInput
        ? this.scheduledStartInput.value
        : '',
      notes: this.notesInput ? this.notesInput.value : ''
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
  setLoading(isLoading, loadingLabel = 'Asignando...') {
    this.isLoading = isLoading;

    if (this.app) {
      this.app.classList.toggle('is-loading', isLoading);
    }
    if (this.submitBtn) {
      this.submitBtn.disabled = isLoading || this.isReadOnly;
      this.submitBtn.classList.toggle('loading', isLoading);
    }
    if (this.submitText) {
      this.submitText.textContent = isLoading ? loadingLabel : 'Asignar cita';
    }
  }

  /**
   * Disables the form for roles without appointment permissions.
   * @param {boolean} isReadOnly - Whether the current role may not assign
   */
  setReadOnly(isReadOnly) {
    this.isReadOnly = isReadOnly;

    [
      this.prescriptionInput,
      this.roomInput,
      this.scheduledStartInput,
      this.notesInput,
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
   * Resets the form fields and the character counter after a success.
   */
  resetForm() {
    if (this.form) {
      this.form.reset();
    }
    this._refreshCounter();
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

    if (this.notesInput) {
      this.notesInput.addEventListener('input', () => this._refreshCounter());
    }

    this._refreshCounter();
  }

  /**
   * Updates the notes character counter from the current value.
   * @private
   */
  _refreshCounter() {
    if (!this.notesCounter) return;

    const length = this.notesInput && typeof this.notesInput.value === 'string'
      ? this.notesInput.value.length
      : 0;
    this.notesCounter.textContent = `${length} / 500`;
    this.notesCounter.classList.toggle('near-limit', length >= 450);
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
