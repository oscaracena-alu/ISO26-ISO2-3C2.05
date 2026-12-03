
/**
 * PatientView
 * Presentation layer component representing the patient registration interface.
 */
export class PatientView {
  constructor() {
    this.dialog = null;
    this.openDialogBtn = null;
    this.closeDialogBtn = null;

    this.form = null;

    // Form inputs
    this.dniInput = null;
    this.sipInput = null;
    this.firstNameInput = null;
    this.lastNameInput = null;
    this.birthDateInput = null;
    this.genderInput = null;
    this.phoneInput = null;
    this.emailInput = null;
    this.addressInput = null;

    // Buttons
    this.submitBtn = null;
    this.submitBtnText = null;
    this.clearBtn = null;

    // Feedback
    this.feedbackBanner = null;
    this.feedbackMessage = null;

    // Field errors
    this.fieldErrors = {};

    // Callback
    this.registerCallback = null;

    // Values accepted by the Gender enum in the desktop client
    this.validGenders = ['FEMALE', 'MALE', 'OTHER'];
  }

  /**
   * Initializes DOM references and attaches UI event handlers.
   */
  render() {
    this.dialog = document.getElementById('patient-dialog');
    this.openDialogBtn = document.getElementById('new-patient-btn');
    this.closeDialogBtn = document.getElementById('close-patient-dialog-btn');

    this.form = document.getElementById('patient-form');

    this.dniInput = document.getElementById('dni');
    this.sipInput = document.getElementById('sip');
    this.firstNameInput = document.getElementById('first-name');
    this.lastNameInput = document.getElementById('last-name');
    this.birthDateInput = document.getElementById('birth-date');
    this.genderInput = document.getElementById('gender');
    this.phoneInput = document.getElementById('phone');
    this.emailInput = document.getElementById('email');
    this.addressInput = document.getElementById('address');

    this.submitBtn = document.getElementById('register-patient-btn');
    this.submitBtnText = document.getElementById('submit-btn-text');
    this.clearBtn = document.getElementById('clear-form-btn');

    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');

    this.fieldErrors = {
      dni: document.getElementById('dni-error'),
      sip: document.getElementById('sip-error'),
      firstName: document.getElementById('first-name-error'),
      lastName: document.getElementById('last-name-error'),
      birthDate: document.getElementById('birth-date-error'),
      gender: document.getElementById('gender-error'),
      email: document.getElementById('email-error')
    };

    this._bindEvents();
  }

  /**
   * Opens the patient registration modal.
   */
  openDialog() {
    if (this.dialog && !this.dialog.open) {
      this.dialog.showModal();
    }
  }

  /**
   * Closes the patient registration modal.
   */
  closeDialog() {
    if (this.dialog && this.dialog.open) {
      this.dialog.close();
    }
  }

  /**
   * Navigates to the specified page.
   * @param {string} route
   */
  navigateTo(route) {
    window.location.href = route;
  }

  /**
   * Registers a callback for patient registration.
   * @param {Function} callback
   */
  onRegisterSubmit(callback) {
    this.registerCallback = callback;
  }

  /**
   * Displays a general error message.
   * @param {string} message
   */
  showErrorMessage(message) {
    this._displayFeedback(message, 'error');
  }

  /**
   * Displays a success message.
   * @param {string} message
   */
  showSuccessMessage(message) {
    this._displayFeedback(message, 'success');
  }

  /**
   * Hides the feedback banner.
   */
  clearFeedback() {
    if (this.feedbackBanner) {
      this.feedbackBanner.classList.remove('visible', 'error', 'success');
    }

    if (this.feedbackMessage) {
      this.feedbackMessage.textContent = '';
    }
  }

  /**
   * Displays an error associated with a specific form field.
   * @param {string} field
   * @param {string} message
   */
  showFieldError(field, message) {
    const errorElement = this.fieldErrors[field];
    const input = this._getInput(field);

    if (errorElement) {
      errorElement.textContent = message;
      errorElement.hidden = false;
    }

    if (input) {
      input.classList.add('input-error');
      input.setAttribute('aria-invalid', 'true');
    }
  }

  /**
   * Clears all field validation errors.
   */
  clearFieldErrors() {
    Object.entries(this.fieldErrors).forEach(([field, errorElement]) => {
      if (errorElement) {
        errorElement.textContent = '';
        errorElement.hidden = true;
      }

      const input = this._getInput(field);

      if (input) {
        input.classList.remove('input-error');
        input.removeAttribute('aria-invalid');
      }
    });
  }

  /**
   * Controls the loading state of the submit button.
   * @param {boolean} isLoading
   */
  setLoading(isLoading) {
    if (this.submitBtn) {
      this.submitBtn.disabled = isLoading;
      this.submitBtn.classList.toggle('loading', isLoading);
    }

    if (this.submitBtnText) {
      this.submitBtnText.textContent = isLoading
        ? 'Registrando...'
        : 'Registrar paciente';
    }

    if (this.clearBtn) {
      this.clearBtn.disabled = isLoading;
    }
  }

  /**
   * Clears the form and its feedback messages.
   */
  clearForm() {
    if (this.form) {
      this.form.reset();
    }

    this.clearFieldErrors();
    this.clearFeedback();
  }

  /**
   * Collects the current form values.
   * @returns {Object} Patient registration data
   */
  _collectFormData() {
    return {
      dni: this.dniInput ? this.dniInput.value.trim().toUpperCase() : '',
      sip: this.sipInput ? this.sipInput.value.trim() : '',
      firstName: this.firstNameInput
        ? this.firstNameInput.value.trim()
        : '',
      lastName: this.lastNameInput
        ? this.lastNameInput.value.trim()
        : '',
      birthDate: this.birthDateInput ? this.birthDateInput.value : '',
      gender: this.genderInput ? this.genderInput.value : '',
      phone: this.phoneInput ? this.phoneInput.value.trim() : '',
      email: this.emailInput ? this.emailInput.value.trim() : '',
      address: this.addressInput ? this.addressInput.value.trim() : ''
    };
  }

  /**
   * Validates the registration data before submitting it.
   * @param {Object} data
   * @returns {boolean}
   */
  _validateForm(data) {
    let isValid = true;

    this.clearFieldErrors();

    if (!data.dni) {
      this.showFieldError('dni', 'El DNI es obligatorio.');
      isValid = false;
    } else if (!/^[0-9]{8}[A-Za-z]$/.test(data.dni)) {
      this.showFieldError('dni', 'El formato del DNI no es válido.');
      isValid = false;
    } else if ('TRWAGMYFPDXBNJZSQVHLCKE'.charAt(parseInt(data.dni.slice(0, 8), 10) % 23) !== data.dni.charAt(8).toUpperCase()) {
      this.showFieldError('dni', 'La letra de control del DNI no es válida.');
      isValid = false;
    }

    if (!data.sip) {
      this.showFieldError('sip', 'El SIP es obligatorio.');
      isValid = false;
    }

    if (!data.firstName) {
      this.showFieldError('firstName', 'El nombre es obligatorio.');
      isValid = false;
    }

    if (!data.lastName) {
      this.showFieldError('lastName', 'Los apellidos son obligatorios.');
      isValid = false;
    }

    if (!data.birthDate) {
      this.showFieldError(
        'birthDate',
        'La fecha de nacimiento es obligatoria.'
      );
      isValid = false;
    } else if (data.birthDate >= this._getTodayDate()) {
      this.showFieldError(
        'birthDate',
        'La fecha de nacimiento debe estar en el pasado.'
      );
      isValid = false;
    }

    if (!data.gender) {
      this.showFieldError('gender', 'El género es obligatorio.');
      isValid = false;
    } else if (!this.validGenders.includes(data.gender)) {
      this.showFieldError('gender', 'Seleccione una opción válida.');
      isValid = false;
    }

    if (data.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(data.email)) {
      this.showFieldError('email', 'El email no tiene un formato válido.');
      isValid = false;
    }

    return isValid;
  }

  /**
   * Returns today's date in YYYY-MM-DD format.
   * @private
   */
  _getTodayDate() {
    const today = new Date();
    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, '0');
    const day = String(today.getDate()).padStart(2, '0');

    return `${year}-${month}-${day}`;
  }

  /**
   * Returns the input element associated with a field.
   * @private
   */
  _getInput(field) {
    const inputs = {
      dni: this.dniInput,
      sip: this.sipInput,
      firstName: this.firstNameInput,
      lastName: this.lastNameInput,
      birthDate: this.birthDateInput,
      gender: this.genderInput,
      email: this.emailInput
    };

    return inputs[field] || null;
  }

  /**
   * Handles the form submission.
   * @private
   */
  _submitForm() {
    const data = this._collectFormData();

    if (!this._validateForm(data)) {
      return;
    }

    this.clearFeedback();

    if (this.registerCallback) {
      this.registerCallback(data);
    }
  }

  /**
   * Attaches the form event listeners.
   * @private
   */
  _bindEvents() {
    if (this.openDialogBtn) {
      this.openDialogBtn.addEventListener('click', () => {
        this.openDialog();
      });
    }

    if (this.closeDialogBtn) {
      this.closeDialogBtn.addEventListener('click', () => {
        this.closeDialog();
      });
    }

    if (this.form) {
      this.form.addEventListener('submit', (event) => {
        event.preventDefault();
        this._submitForm();
      });
    }

    if (this.clearBtn) {
      this.clearBtn.addEventListener('click', () => {
        this.clearForm();
      });
    }
  }

  /**
   * Displays feedback messages.
   * @private
   */
  _displayFeedback(message, type) {
    if (!this.feedbackBanner || !this.feedbackMessage) return;

    this.feedbackBanner.classList.remove('error', 'success');
    this.feedbackBanner.classList.add('visible', type);
    this.feedbackMessage.textContent = message;
  }
}
