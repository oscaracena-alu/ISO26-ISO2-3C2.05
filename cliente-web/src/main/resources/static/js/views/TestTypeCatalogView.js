/**
 * TestTypeCatalogView
 * Presentation layer component representing the test type catalog screen.
 * Implements the methods defined in cu-sys-02-classes.puml.
 */
export class TestTypeCatalogView {
  constructor() {
    this.app = null;
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.backBtn = null;
    this.searchForm = null;
    this.searchInput = null;
    this.modalityFilter = null;
    this.stateFilter = null;
    this.searchBtn = null;
    this.createBtn = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.bannerIcon = null;
    this.table = null;
    this.tableBody = null;
    this.emptyState = null;
    this.resultsCount = null;
    this.dialog = null;
    this.form = null;
    this.formTitle = null;
    this.testTypeIdInput = null;
    this.nameInput = null;
    this.modalityInput = null;
    this.modalitySuggestions = null;
    this.durationInput = null;
    this.preparationInput = null;
    this.contrastInput = null;
    this.consentInput = null;
    this.formError = null;
    this.formSubmitBtn = null;
    this.formSubmitText = null;
    this.formCloseBtn = null;
    this.formCancelBtn = null;
    this.modalities = [];
    this.isReadOnly = false;
    this.isLoading = false;
    this.searchCallback = null;
    this.formSubmitCallback = null;
    this.deactivateCallback = null;
  }

  /**
   * Initializes DOM references and attaches UI event handlers.
   */
  render() {
    this.app = document.getElementById('test-types-app');
    this.userNameElem = document.getElementById('catalog-user-name');
    this.roleLabelElem = document.getElementById('catalog-role-label');
    this.backBtn = document.getElementById('catalog-back-btn');
    this.searchForm = document.getElementById('search-form');
    this.searchInput = document.getElementById('search-input');
    this.modalityFilter = document.getElementById('modality-filter');
    this.stateFilter = document.getElementById('state-filter');
    this.searchBtn = document.getElementById('search-btn');
    this.createBtn = document.getElementById('create-test-type-btn');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.table = document.getElementById('test-types-table');
    this.tableBody = document.getElementById('test-types-tbody');
    this.emptyState = document.getElementById('test-types-empty');
    this.resultsCount = document.getElementById('results-count');
    this.dialog = document.getElementById('test-type-dialog');
    this.form = document.getElementById('test-type-form');
    this.formTitle = document.getElementById('form-title');
    this.testTypeIdInput = document.getElementById('test-type-id');
    this.nameInput = document.getElementById('test-type-name');
    this.modalityInput = document.getElementById('test-type-modality');
    this.modalitySuggestions = document.getElementById('modality-suggestions');
    this.durationInput = document.getElementById('test-type-duration');
    this.preparationInput = document.getElementById('test-type-preparation');
    this.contrastInput = document.getElementById('test-type-contrast');
    this.consentInput = document.getElementById('test-type-consent');
    this.formError = document.getElementById('form-error');
    this.formSubmitBtn = document.getElementById('form-submit-btn');
    this.formSubmitText = document.getElementById('form-submit-text');
    this.formCloseBtn = document.getElementById('form-close-btn');
    this.formCancelBtn = document.getElementById('form-cancel-btn');

    this._bindEvents();
  }

  /**
   * Registers a listener callback for the catalog search request.
   * @param {Function} callback - Function receiving ({ q, modality, active })
   */
  onSearch(callback) {
    this.searchCallback = callback;
  }

  /**
   * Registers a listener callback for the creation/edition form submission.
   * @param {Function} callback - Function receiving the request payload
   */
  onFormSubmit(callback) {
    this.formSubmitCallback = callback;
  }

  /**
   * Registers a listener callback for the logical deactivation request.
   * @param {Function} callback - Function receiving the selected test type
   */
  onDeactivate(callback) {
    this.deactivateCallback = callback;
  }

  /**
   * Updates the header with the authenticated user details.
   * @param {Object} data
   * @param {string} data.name - Display name of the user
   * @param {string} data.roleLabel - Formatted role label
   */
  updateSession(data) {
    if (this.userNameElem) {
      this.userNameElem.textContent = data.name || 'Usuario';
    }
    if (this.roleLabelElem) {
      this.roleLabelElem.textContent = data.roleLabel || '';
    }
  }

  /**
   * Switches the screen between full edition and read-only mode (D-020).
   * @param {boolean} isReadOnly - Whether the current role may only read the catalog
   */
  setReadOnly(isReadOnly) {
    this.isReadOnly = isReadOnly;
    if (this.createBtn) {
      this.createBtn.hidden = isReadOnly;
    }
    if (this.table) {
      this.table.classList.toggle('read-only', isReadOnly);
    }
  }

  /**
   * Renders the catalog rows retrieved from the server.
   * @param {Array<Object>} testTypes - Collection of test type responses
   */
  showTestTypeList(testTypes) {
    if (!this.tableBody) return;

    const collection = Array.isArray(testTypes) ? testTypes : [];
    this.tableBody.innerHTML = '';

    collection.forEach((testType) => {
      this.tableBody.appendChild(this._buildRow(testType));
    });

    if (this.resultsCount) {
      this.resultsCount.textContent =
        collection.length === 1 ? '1 registro' : `${collection.length} registros`;
    }
    if (this.emptyState) {
      this.emptyState.hidden = collection.length > 0;
    }
  }

  /**
   * Populates and opens the creation/edition modal form.
   * @param {Object|null} [testType] - Test type to edit, or null to create a new one
   */
  showTestTypeForm(testType = null) {
    if (!this.dialog) return;

    this.clearFormError();

    if (testType) {
      this.formTitle.textContent = 'Editar tipo de prueba';
      this.testTypeIdInput.value = testType.id ?? '';
      this.nameInput.value = testType.name || '';
      this.modalityInput.value = testType.type || '';
      this.durationInput.value = testType.estimatedDuration ?? '';
      this.preparationInput.value = testType.priorPreparation || '';
      this.contrastInput.checked = Boolean(testType.requiresContrast);
      this.consentInput.checked = Boolean(testType.requiresConsent);
    } else {
      this.formTitle.textContent = 'Nuevo tipo de prueba';
      this.form.reset();
      this.testTypeIdInput.value = '';
    }

    if (this.formSubmitBtn) {
      this.formSubmitBtn.disabled = this.isLoading;
    }
    if (this.formSubmitText) {
      this.formSubmitText.textContent = this.isLoading ? 'Guardando...' : 'Guardar';
    }

    this.dialog.showModal();
    if (this.nameInput) {
      // A native <dialog> moves the focus to its own box; force it to the first field
      if (typeof requestAnimationFrame === 'function') {
        requestAnimationFrame(() => this.nameInput.focus());
      } else {
        this.nameInput.focus();
      }
    }
  }

  /**
   * Closes the creation/edition modal form.
   */
  closeTestTypeForm() {
    if (this.dialog && this.dialog.open) {
      this.dialog.close();
    }
  }

  /**
   * Fills the modality filter and the form suggestions with the distinct
   * modality names present in the catalog (D-037).
   * @param {Array<string>} modalities - Distinct modality names
   */
  showModalities(modalities) {
    this.modalities = Array.isArray(modalities) ? modalities : [];
    this._fillModalityFilter('Todas');
    this._fillModalitySuggestions();
  }

  /**
   * Displays a success banner with the provided message.
   * @param {string} message - Confirmation description
   */
  showSuccessMessage(message) {
    this._displayBanner(message, 'success');
  }

  /**
   * Displays an error banner with the provided message.
   * @param {string} message - Error description
   */
  showErrorMessage(message) {
    this._displayBanner(message, 'error');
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
   * Displays a validation error inside the modal form.
   * @param {string} message - Validation description
   */
  showFormError(message) {
    if (!this.formError) return;
    this.formError.textContent = message;
    this.formError.classList.add('visible');
  }

  /**
   * Hides the validation error displayed inside the modal form.
   */
  clearFormError() {
    if (!this.formError) return;
    this.formError.textContent = '';
    this.formError.classList.remove('visible');
  }

  /**
   * Controls the loading state of the interactive controls.
   * @param {boolean} isLoading - Whether a network request is in progress
   */
  setLoading(isLoading) {
    this.isLoading = isLoading;

    if (this.app) {
      this.app.classList.toggle('is-loading', isLoading);
    }

    [this.searchBtn, this.createBtn, this.formSubmitBtn].forEach((button) => {
      if (button) {
        button.disabled = isLoading;
      }
    });

    if (this.formSubmitBtn) {
      this.formSubmitBtn.classList.toggle('loading', isLoading);
    }
    if (this.formSubmitText) {
      this.formSubmitText.textContent = isLoading ? 'Guardando...' : 'Guardar';
    }
  }

  /**
   * Prompts the user with a confirmation dialog before deactivating a test type.
   * @param {Object} testType - Test type selected by the user
   * @returns {boolean} True if confirmed, false otherwise
   */
  confirmDeactivate(testType) {
    const name = testType && testType.name ? testType.name : 'este tipo de prueba';
    return window.confirm(
      `¿Desea desactivar "${name}"? El registro se conservará como inactivo.`
    );
  }

  /**
   * Navigates the browser to the specified route.
   * @param {string} route - Target destination path
   */
  navigateTo(route) {
    window.location.assign(route);
  }

  /**
   * Builds a single catalog row with its action buttons.
   * @private
   */
  _buildRow(testType) {
    const row = document.createElement('tr');
    row.dataset.testTypeId = String(testType.id ?? '');

    this._appendCell(row, testType.name || '—', 'Nombre');
    this._appendCell(row, this._resolveModalityName(testType), 'Modalidad');
    this._appendCell(row, `${testType.estimatedDuration ?? '—'} min`, 'Duración');
    this._appendCell(row, testType.requiresContrast ? 'Sí' : 'No', 'Contraste');
    this._appendCell(
      row,
      testType.requiresConsent ? 'Sí' : 'No',
      'Consentimiento'
    );

    const statusCell = document.createElement('td');
    statusCell.dataset.label = 'Estado';
    const badge = document.createElement('span');
    badge.className = `status-pill ${testType.active ? 'active' : 'inactive'}`;
    badge.textContent = testType.active ? 'Activo' : 'Inactivo';
    statusCell.appendChild(badge);
    row.appendChild(statusCell);

    const actionsCell = document.createElement('td');
    actionsCell.className = 'actions-cell col-actions';
    actionsCell.dataset.label = 'Acciones';
    actionsCell.appendChild(this._buildEditButton(testType));
    actionsCell.appendChild(this._buildDeactivateButton(testType));
    row.appendChild(actionsCell);

    return row;
  }

  /**
   * Appends a labelled data cell to the given row.
   * @private
   */
  _appendCell(row, text, label) {
    const cell = document.createElement('td');
    cell.dataset.label = label;
    cell.textContent = text;
    row.appendChild(cell);
  }

  /**
   * Builds the edition button of a catalog row.
   * @private
   */
  _buildEditButton(testType) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'icon-btn';
    button.setAttribute('aria-label', `Editar ${testType.name || 'tipo de prueba'}`);
    button.appendChild(this._buildIcon('edit'));
    button.addEventListener('click', () => {
      this.showTestTypeForm(testType);
    });
    return button;
  }

  /**
   * Builds the deactivation button of a catalog row.
   * @private
   */
  _buildDeactivateButton(testType) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'icon-btn danger';
    button.setAttribute('aria-label', `Desactivar ${testType.name || 'tipo de prueba'}`);
    button.appendChild(this._buildIcon('block'));
    button.disabled = !testType.active;

    button.addEventListener('click', () => {
      if (this.deactivateCallback) {
        this.deactivateCallback(testType);
      }
    });
    return button;
  }

  /**
   * Builds a Material Symbols icon element.
   * @private
   */
  _buildIcon(name) {
    const icon = document.createElement('span');
    icon.className = 'material-symbols-outlined';
    icon.setAttribute('aria-hidden', 'true');
    icon.textContent = name;
    return icon;
  }

  /**
   * Resolves the modality name declared by the server for a test type (D-037).
   * @private
   */
  _resolveModalityName(testType) {
    return testType && testType.type ? testType.type : '—';
  }

  /**
   * Fills the modality filter select preserving the previously selected value.
   * @private
   */
  _fillModalityFilter(placeholder) {
    const select = this.modalityFilter;
    if (!select) return;

    const previousValue = select.value;
    select.innerHTML = '';

    const firstOption = document.createElement('option');
    firstOption.value = '';
    firstOption.textContent = placeholder;
    select.appendChild(firstOption);

    this.modalities.forEach((name) => {
      const option = document.createElement('option');
      option.value = name;
      option.textContent = name;
      select.appendChild(option);
    });

    select.value = previousValue;
  }

  /**
   * Fills the datalist bound to the modality field with the known values (D-037).
   * @private
   */
  _fillModalitySuggestions() {
    const datalist = this.modalitySuggestions;
    if (!datalist) return;

    datalist.innerHTML = '';
    this.modalities.forEach((name) => {
      const option = document.createElement('option');
      option.value = name;
      datalist.appendChild(option);
    });
  }

  /**
   * Internal helper to attach UI events.
   * @private
   */
  _bindEvents() {
    if (this.searchForm) {
      this.searchForm.addEventListener('submit', (event) => {
        event.preventDefault();
        this.clearFeedback();
        this._emitSearch();
      });
    }

    [this.modalityFilter, this.stateFilter].forEach((select) => {
      if (select) {
        select.addEventListener('change', () => {
          this.clearFeedback();
          this._emitSearch();
        });
      }
    });

    if (this.createBtn) {
      this.createBtn.addEventListener('click', () => {
        this.showTestTypeForm(null);
      });
    }

    if (this.backBtn) {
      this.backBtn.addEventListener('click', () => {
        this.navigateTo('dashboard.html');
      });
    }

    if (this.form) {
      this.form.addEventListener('submit', (event) => {
        event.preventDefault();
        this._submitForm();
      });
    }

    [this.formCloseBtn, this.formCancelBtn].forEach((button) => {
      if (button) {
        button.addEventListener('click', () => {
          this.closeTestTypeForm();
        });
      }
    });
  }

  /**
   * Emits the search request with the currently selected filters.
   * @private
   */
  _emitSearch() {
    if (!this.searchCallback) return;

    this.searchCallback({
      q: this.searchInput ? this.searchInput.value.trim() : '',
      modality: this.modalityFilter ? this.modalityFilter.value : '',
      active: this.stateFilter ? this.stateFilter.value : ''
    });
  }

  /**
   * Validates the modal form and delegates the submission to the controller.
   * @private
   */
  _submitForm() {
    const data = this._collectFormData();
    const validationError = this._validateForm(data);

    if (validationError) {
      this.showFormError(validationError);
      return;
    }

    this.clearFormError();
    if (this.formSubmitCallback) {
      this.formSubmitCallback(data);
    }
  }

  /**
   * Collects the current values of the modal form.
   * @private
   */
  _collectFormData() {
    return {
      id: this.testTypeIdInput ? this.testTypeIdInput.value : '',
      name: this.nameInput ? this.nameInput.value.trim() : '',
      type: this.modalityInput ? this.modalityInput.value.trim() : '',
      estimatedDuration: this.durationInput ? Number(this.durationInput.value) : 0,
      priorPreparation: this.preparationInput
        ? this.preparationInput.value.trim()
        : '',
      requiresContrast: this.contrastInput ? this.contrastInput.checked : false,
      requiresConsent: this.consentInput ? this.consentInput.checked : false
    };
  }

  /**
   * Applies the client-side validation rules before contacting the server.
   * @private
   * @returns {string|null} Validation message, or null when the data is valid
   */
  _validateForm(data) {
    if (!data.name) {
      return 'La denominación es obligatoria.';
    }
    if (data.name.length < 2 || data.name.length > 100) {
      return 'La denominación debe tener entre 2 y 100 caracteres.';
    }
    if (!data.type) {
      return 'Debe indicar una modalidad.';
    }
    if (!Number.isInteger(data.estimatedDuration) ||
        data.estimatedDuration < 1 || data.estimatedDuration > 240) {
      return 'La duración estimada debe estar entre 1 y 240 minutos.';
    }
    if (data.priorPreparation.length > 500) {
      return 'Los requisitos de preparación no pueden superar los 500 caracteres.';
    }
    return null;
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
