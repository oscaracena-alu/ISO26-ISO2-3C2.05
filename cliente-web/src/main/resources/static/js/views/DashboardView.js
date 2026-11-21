/**
 * DashboardView
 * Presentation layer component representing the main authenticated view.
 * 1:1 visual and functional parity with MainFrame.java in cliente-desktop.
 */
export class DashboardView {
  constructor() {
    this.container = null;
    this.userNameElem = null;
    this.roleLabelElem = null;
    this.logoutBtn = null;
    this.welcomeTitleElem = null;
    this.welcomeSubtitleElem = null;
    this.welcomeDescElem = null;
    this.sessionStatusElem = null;
    this.sessionExpirationElem = null;
    this.sectionTitleElem = null;
    this.modulesGridElem = null;
    this.logoutCallback = null;
  }

  /**
   * Initializes DOM references and attaches UI event handlers.
   */
  render() {
    this.container = document.getElementById('dashboard-app');
    this.userNameElem = document.getElementById('dashboard-user-name');
    this.roleLabelElem = document.getElementById('dashboard-role-label');
    this.logoutBtn = document.getElementById('dashboard-logout-btn');
    this.welcomeTitleElem = document.getElementById('welcome-card-title');
    this.welcomeSubtitleElem = document.getElementById('welcome-card-subtitle');
    this.welcomeDescElem = document.getElementById('welcome-card-desc');
    this.sessionStatusElem = document.getElementById('session-status-badge');
    this.sessionExpirationElem = document.getElementById('session-expiration-text');
    this.sectionTitleElem = document.getElementById('modules-section-title');
    this.modulesGridElem = document.getElementById('modules-grid');

    this._bindEvents();
  }

  /**
   * Registers a listener callback for the logout action.
   * @param {Function} callback
   */
  onLogoutClick(callback) {
    this.logoutCallback = callback;
  }

  /**
   * Updates the UI with authenticated session details and role modules.
   * @param {Object} data
   * @param {string} data.name - Display name of the user
   * @param {string} data.rawRole - Raw role code (e.g. DOCTOR, PATIENT)
   * @param {Object} data.role - Resolved UserRole object
   * @param {string} data.formattedExpiration - Formatted expiration text
   */
  update(data) {
    const { name, rawRole, role, formattedExpiration } = data;
    const displayName = name && name.trim() ? name.trim() : 'Usuario';
    const isUnknown = role.key === 'UNKNOWN';

    // Header updates
    if (this.userNameElem) {
      this.userNameElem.textContent = displayName;
    }
    if (this.roleLabelElem) {
      this.roleLabelElem.textContent = `${role.displayName} · ${rawRole}`;
    }

    // Welcome Card updates
    if (this.welcomeTitleElem) {
      this.welcomeTitleElem.textContent = `Bienvenido/a, ${displayName}`;
    }
    if (this.welcomeSubtitleElem) {
      this.welcomeSubtitleElem.textContent =
        `Ha iniciado sesión como ${role.displayName} (${rawRole})`;
    }
    if (this.welcomeDescElem) {
      this.welcomeDescElem.textContent = role.description;
    }

    // Session status and expiration
    if (this.sessionStatusElem) {
      this.sessionStatusElem.textContent =
        isUnknown ? 'Rol no reconocido' : 'Sesión activa';
      this.sessionStatusElem.className = isUnknown
        ? 'status-badge warning'
        : 'status-badge success';
    }
    if (this.sessionExpirationElem) {
      this.sessionExpirationElem.textContent =
        `Token JWT protegido · Válido hasta: ${formattedExpiration}`;
    }

    // Section title
    if (this.sectionTitleElem) {
      this.sectionTitleElem.textContent =
        `Módulos disponibles para ${role.displayName}`;
    }

    // Render module cards
    if (this.modulesGridElem) {
      this._renderModules(role.modules);
    }
  }

  /**
   * Prompts the user with a confirmation dialog before logging out.
   * Mirrors JOptionPane.showConfirmDialog in MainFrame.java.
   * @returns {boolean} True if confirmed, false otherwise
   */
  confirmLogout() {
    return window.confirm('¿Desea cerrar la sesión actual?');
  }

  /**
   * Navigates the browser to the specified route.
   * @param {string} route
   */
  navigateTo(route) {
    window.location.assign(route);
  }

  /**
   * Controls visibility of the dashboard container.
   * @param {boolean} visible
   */
  setVisible(visible) {
    if (this.container) {
      this.container.hidden = !visible;
    }
    if (document.body) {
      document.body.classList.toggle('in-dashboard', visible);
    }
  }

  /**
   * Renders the grid of module cards for the active role.
   * @private
   * @param {Array<Object>} modules
   */
  _renderModules(modules) {
    this.modulesGridElem.innerHTML = '';

    modules.forEach((module) => {
      const card = document.createElement('article');
      card.className = 'module-card';
      card.setAttribute('tabindex', '0');

      const header = document.createElement('div');
      header.className = 'module-header';

      const icon = document.createElement('span');
      icon.className = 'material-symbols-outlined module-icon';
      icon.setAttribute('aria-hidden', 'true');
      icon.textContent = module.icon || 'folder';

      const title = document.createElement('h3');
      title.className = 'module-title';
      title.textContent = module.title;

      header.appendChild(icon);
      header.appendChild(title);

      const description = document.createElement('p');
      description.className = 'module-desc';
      description.textContent = module.description;

      const footer = document.createElement('div');
      footer.className = 'module-footer';

      const badge = document.createElement('span');
      badge.className = 'module-badge';

      if (module.id === 'roles-permisos') {
        badge.textContent = 'Disponible';
        badge.classList.add('available');
        card.classList.add('card-interactive');
        card.setAttribute('role', 'button');
        card.setAttribute('aria-label', `Acceder al módulo ${module.title}`);
        card.addEventListener('click', () => {
          this.navigateTo('roles.html');
        });
        card.addEventListener('keydown', (e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            this.navigateTo('roles.html');
          }
        });
      } else {
        badge.textContent = 'Próximamente';
      }

      footer.appendChild(badge);

      card.appendChild(header);
      card.appendChild(description);
      card.appendChild(footer);

      this.modulesGridElem.appendChild(card);
    });
  }

  /**
   * Internal helper to attach UI events.
   * @private
   */
  _bindEvents() {
    if (this.logoutBtn) {
      this.logoutBtn.addEventListener('click', () => {
        if (this.logoutCallback) {
          this.logoutCallback();
        }
      });
    }
  }
}
