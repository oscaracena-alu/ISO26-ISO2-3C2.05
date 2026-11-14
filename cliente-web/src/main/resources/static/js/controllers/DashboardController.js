/**
 * DashboardController
 * Presentation controller handling the main authenticated dashboard lifecycle.
 * Manages session retrieval, role-based module display and logout flow.
 */
import { UserRole, formatExpiration } from '../models/UserRole.js';

export class DashboardController {
  /**
   * @param {import('../views/DashboardView.js').DashboardView} view - Associated view
   * @param {Object} [options] - Optional configurations
   */
  constructor(view, options = {}) {
    this.view = view;
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.loginRoute = options.loginRoute || 'index.html';
    this.onLogoutCallback = options.onLogout || null;
  }

  /**
   * Initializes controller hooks on the view and loads current session state.
   */
  init() {
    this.view.render();
    this.view.onLogoutClick(() => {
      this.handleLogout();
    });
    return this.loadDashboard();
  }

  /**
   * Loads the active session from sessionStorage, populates view or redirects to login.
   * @returns {boolean} True if authenticated session was loaded, false otherwise
   */
  loadDashboard() {
    const token = this.sessionStore.getItem('auth_token');
    const rawRole = this.sessionStore.getItem('user_role');
    const name = this.sessionStore.getItem('user_name') || '';

    if (!token) {
      this.view.setVisible(false);
      if (this.onLogoutCallback) {
        this.onLogoutCallback();
      } else {
        this.view.navigateTo(this.loginRoute);
      }
      return false;
    }

    const resolvedRole = UserRole.from(rawRole);
    const formattedExpiration = formatExpiration(token);

    this.view.update({
      name,
      rawRole: rawRole || 'UNKNOWN',
      role: resolvedRole,
      formattedExpiration
    });

    this.view.setVisible(true);
    return true;
  }

  /**
   * Confirms and processes the user logout request.
   */
  handleLogout() {
    const confirmed = this.view.confirmLogout();
    if (!confirmed) {
      return;
    }

    this.clearSession();
    this.view.setVisible(false);

    if (this.onLogoutCallback) {
      this.onLogoutCallback();
    } else {
      this.view.navigateTo(this.loginRoute);
    }
  }

  /**
   * Clears stored authentication keys from session storage.
   */
  clearSession() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
  }
}
