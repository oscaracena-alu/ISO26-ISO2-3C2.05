/**
 * LoginView
 * Presentation layer component representing the login interface.
 * Implements methods defined in cu-com-01-classes.puml.
 */
export class LoginView {
  constructor() {
    this.form = null;
    this.usernameInput = null;
    this.passwordInput = null;
    this.submitBtn = null;
    this.submitBtnText = null;
    this.feedbackBanner = null;
    this.feedbackMessage = null;
    this.togglePasswordBtn = null;
    this.toggleIcon = null;
    this.submitCallback = null;
  }

  /**
   * Initializes DOM references and attaches UI event handlers.
   */
  render() {
    this.form = document.getElementById('login-form');
    this.usernameInput = document.getElementById('username');
    this.passwordInput = document.getElementById('password');
    this.submitBtn = document.getElementById('submit-btn');
    this.submitBtnText = document.getElementById('submit-btn-text');
    this.feedbackBanner = document.getElementById('feedback-banner');
    this.feedbackMessage = document.getElementById('feedback-message');
    this.bannerIcon = document.getElementById('banner-icon');
    this.togglePasswordBtn = document.getElementById('toggle-password-btn');
    this.toggleIcon = document.getElementById('toggle-icon');

    this._bindEvents();
  }

  /**
   * Registers a listener callback for the form submission.
   * @param {Function} callback - Function receiving (username, password)
   */
  onLoginSubmit(callback) {
    this.submitCallback = callback;
  }

  /**
   * Displays an authentication error banner.
   * @param {string} message - Error description
   */
  showErrorMessage(message) {
    this._displayBanner(message, 'error');
  }

  /**
   * Displays an account blocked/inactive warning banner.
   * @param {string} message - Blocked account details
   */
  showBlockedMessage(message) {
    this._displayBanner(message, 'warning');
  }

  /**
   * Hides the active feedback banner.
   */
  clearFeedback() {
    if (this.feedbackBanner) {
      this.feedbackBanner.classList.remove('visible', 'error', 'warning');
      this.feedbackMessage.textContent = '';
    }
  }

  /**
   * Controls the loading spinner state of the submit button.
   * @param {boolean} isLoading - Whether a network request is in progress
   */
  setLoading(isLoading) {
    if (!this.submitBtn) return;
    this.submitBtn.disabled = isLoading;
    if (isLoading) {
      this.submitBtn.classList.add('loading');
      this.submitBtnText.textContent = 'Verificando...';
    } else {
      this.submitBtn.classList.remove('loading');
      this.submitBtnText.textContent = 'Iniciar Sesión';
    }
  }

  /**
   * Navigates the browser to the designated role destination route.
   * @param {string} route - Target destination path
   */
  navigateTo(route) {
    window.location.assign(route);
  }

  /**
   * Clears the password input field while preserving username.
   */
  clearPassword() {
    if (this.passwordInput) {
      this.passwordInput.value = '';
      this.passwordInput.focus();
    }
  }

  /**
   * Internal helper to attach UI events.
   * @private
   */
  _bindEvents() {
    if (this.form) {
      this.form.addEventListener('submit', (event) => {
        event.preventDefault();
        this.clearFeedback();

        const username = this.usernameInput.value.trim();
        const password = this.passwordInput.value;

        if (this.submitCallback) {
          this.submitCallback(username, password);
        }
      });
    }

    if (this.togglePasswordBtn) {
      this.togglePasswordBtn.addEventListener('click', () => {
        this._togglePasswordVisibility();
      });
    }
  }

  /**
   * Toggles the password field between text and password masks.
   * @private
   */
  _togglePasswordVisibility() {
    const isPassword = this.passwordInput.type === 'password';
    this.passwordInput.type = isPassword ? 'text' : 'password';

    this.toggleIcon.textContent = isPassword ? 'visibility_off' : 'visibility';
    const label = isPassword ? 'Ocultar contraseña' : 'Mostrar contraseña';
    this.togglePasswordBtn.setAttribute('aria-label', label);
  }

  /**
   * Internal helper to render messages in the feedback banner.
   * @private
   */
  _displayBanner(message, type) {
    if (!this.feedbackBanner || !this.feedbackMessage) return;
    this.feedbackBanner.classList.remove('error', 'warning');
    this.feedbackBanner.classList.add('visible', type);
    if (this.bannerIcon) {
      this.bannerIcon.textContent = type === 'warning' ? 'lock' : 'error';
    }
    this.feedbackMessage.textContent = message;
  }
}
