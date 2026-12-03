/**
 * LoginController
 * Presentation controller handling authentication requests and session storage.
 * Implements methods defined in cu-com-01-classes.puml.
 */
export class LoginController {
  /**
   * @param {import('../views/LoginView.js').LoginView} view - Associated view instance
   * @param {Object} [options] - Optional configurations
   */
  constructor(view, options = {}) {
    this.view = view;
    this.apiEndpoint = options.apiEndpoint || '/api/v1/auth/login';
    this.roleRoutes = options.roleRoutes || {
      PATIENT: 'dashboard.html',
      DOCTOR: 'dashboard.html',
      ADMISSION: 'dashboard.html',
      ADMIN: 'dashboard.html'
    };
    this.onSuccess = options.onSuccess || null;
  }

  /**
   * Initializes controller hooks on the view.
   */
  init() {
    this.view.render();
    this.view.onLoginSubmit((username, password) => {
      this.handleLogin(username, password);
    });
  }

  /**
   * Validates user inputs, sends authentication request and manages response.
   * @param {string} username - User account identifier
   * @param {string} password - User plain secret password
   */
  async handleLogin(username, password) {
    // 3a. Local input validation
    if (!username || !password) {
      this.view.showErrorMessage('Por favor, introduzca su usuario y su contraseña.');
      return;
    }

    this.view.setLoading(true);

    try {
      const response = await fetch(this.apiEndpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'application/json'
        },
        body: JSON.stringify({ username, password })
      });

      if (response.ok) {
        const data = await response.json();
        this.storeSession(data.token, data.role, data.name);

        const targetRoute = this.roleRoutes[data.role] || '#/dashboard';
        this.view.navigateTo(targetRoute);
        if (this.onSuccess) {
          this.onSuccess(data);
        }
        return;
      }

      if (response.status === 401) {
        this.view.showErrorMessage('Credenciales no válidas. Compruebe usuario y contraseña.');
        this.view.clearPassword();
        return;
      }

      if (response.status === 403) {
        this.view.showBlockedMessage(
          'Su cuenta se encuentra inactiva o bloqueada. Contacte con soporte.'
        );
        return;
      }

      const errorPayload = await response.json().catch(() => null);
      const serverMessage = errorPayload?.message || 'Error en el servidor al autenticar.';
      this.view.showErrorMessage(serverMessage);

    } catch (networkError) {
      this.view.showErrorMessage(
        'Error de conectividad: No es posible conectar con el servidor hospitalario.'
      );
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Safely stores authenticated user session in sessionStorage.
   * @param {string} token - Signed JWT access token
   * @param {string} role - RBAC user role
   * @param {string} [name] - User display name
   */
  storeSession(token, role, name = '') {
    if (!token) return;
    sessionStorage.setItem('auth_token', token);
    sessionStorage.setItem('user_role', role);
    if (name) {
      sessionStorage.setItem('user_name', name);
    }
  }
}
