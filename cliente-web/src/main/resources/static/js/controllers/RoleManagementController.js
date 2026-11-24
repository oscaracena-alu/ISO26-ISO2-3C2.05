/**
 * RoleManagementController
 * Coordinates business flow, session checks, REST API communication,
 * and view updates for the RBAC Role Management interface (roles.html).
 * Zero external dependencies.
 */
export class RoleManagementController {
  /**
   * @param {import('../views/RoleManagementView.js').RoleManagementView} view
   * @param {Object} [options]
   */
  constructor(view, options = {}) {
    this.view = view;
    this.sessionStore = options.sessionStore || globalThis.sessionStorage;
    this.fetchFn = options.fetch || globalThis.fetch.bind(globalThis);
    this.apiBase = options.apiBase || '/api/v1';
    this.loginRoute = options.loginRoute || 'index.html';
    this.dashboardRoute = options.dashboardRoute || 'dashboard.html';

    this.allRoles = [];
    this.catalogPermissions = [];
    this.currentFilter = 'active';
  }

  /**
   * Initializes the controller lifecycle, verifies admin authentication,
   * binds view callbacks, and loads initial roles and permissions.
   * @returns {Promise<boolean>}
   */
  async init() {
    this.view.render();

    const isAuthorized = this.checkAuthentication();
    if (!isAuthorized) {
      return false;
    }

    const userName = this.sessionStore.getItem('user_name') || 'Administrador';
    const userRole = this.sessionStore.getItem('user_role') || 'ROLE_ADMIN';
    this.view.setUserProfile(userName, userRole);

    this.view.bindEvents({
      onOpenCreate: () => this.handleOpenCreateModal(),
      onLogout: () => this.handleLogout(),
      onFilterChange: (status) => this.handleFilterChange(status),
      onFormSubmit: (formData) => this.handleFormSubmit(formData)
    });

    return await this.loadInitialData();
  }

  /**
   * Checks whether there is an active session and the user has admin privileges.
   * @returns {boolean}
   */
  checkAuthentication() {
    const token = this.sessionStore.getItem('auth_token');
    const rawRole = this.sessionStore.getItem('user_role');

    if (!token) {
      this.view.navigateTo(this.loginRoute);
      return false;
    }

    const normalizedRole = String(rawRole || '').trim().toUpperCase();
    const isAdmin =
      normalizedRole === 'ADMIN' ||
      normalizedRole === 'ROLE_ADMIN' ||
      normalizedRole === 'ADMINISTRADOR';

    if (!isAdmin) {
      this.view.showToast('Acceso Denegado', 'Se requieren permisos de administrador para este módulo.', 'error');
      this.view.navigateTo(this.dashboardRoute);
      return false;
    }

    return true;
  }

  /**
   * Loads catalog permissions and roles concurrently from the backend.
   * @returns {Promise<boolean>}
   */
  async loadInitialData() {
    this.view.setLoading(true);
    try {
      const [permsResult, rolesResult] = await Promise.all([
        this.fetchPermissions(),
        this.fetchRoles()
      ]);

      if (permsResult.ok) {
        this.catalogPermissions = permsResult.data || [];
        this.view.renderPermissionsCatalog(this.catalogPermissions);
      } else if (permsResult.status === 401) {
        this.handleUnauthorized();
        return false;
      }

      if (rolesResult.ok) {
        this.allRoles = rolesResult.data || [];
        this.applyFilterAndRender();
      } else if (rolesResult.status === 401) {
        this.handleUnauthorized();
        return false;
      }

      return true;
    } catch (err) {
      this.view.showToast('Error de conexión', 'No se pudo conectar con el servidor backend.', 'error');
      return false;
    } finally {
      this.view.setLoading(false);
    }
  }

  /**
   * Fetches permissions catalog.
   * @returns {Promise<{ ok: boolean, status: number, data?: any }>}
   */
  async fetchPermissions() {
    const token = this.sessionStore.getItem('auth_token');
    try {
      const response = await this.fetchFn(`${this.apiBase}/permissions`, {
        headers: {
          'Authorization': `Bearer ${token}`,
          'Accept': 'application/json'
        }
      });

      if (!response.ok) {
        return { ok: false, status: response.status };
      }
      const data = await response.json();
      return { ok: true, status: response.status, data };
    } catch (err) {
      return { ok: false, status: 0 };
    }
  }

  /**
   * Fetches roles list.
   * @returns {Promise<{ ok: boolean, status: number, data?: any }>}
   */
  async fetchRoles() {
    const token = this.sessionStore.getItem('auth_token');
    try {
      const response = await this.fetchFn(`${this.apiBase}/roles`, {
        headers: {
          'Authorization': `Bearer ${token}`,
          'Accept': 'application/json'
        }
      });

      if (!response.ok) {
        return { ok: false, status: response.status };
      }
      const data = await response.json();
      return { ok: true, status: response.status, data };
    } catch (err) {
      return { ok: false, status: 0 };
    }
  }

  /**
   * Filters the cached roles and asks the view to render them.
   */
  applyFilterAndRender() {
    let filtered = this.allRoles;

    if (this.currentFilter === 'active') {
      filtered = this.allRoles.filter((r) => r.active === true);
    } else if (this.currentFilter === 'inactive') {
      filtered = this.allRoles.filter((r) => r.active === false);
    }

    this.view.updateFilterStats(filtered.length, this.allRoles.length);
    this.view.renderRolesTable(filtered, {
      onEdit: (role) => this.handleOpenEditModal(role),
      onDelete: (role) => this.handleDeleteRole(role)
    });
  }

  /**
   * Handles filter change from UI.
   * @param {string} statusFilter
   */
  handleFilterChange(statusFilter) {
    this.currentFilter = statusFilter || 'all';
    this.applyFilterAndRender();
  }

  /**
   * Opens modal to create a new role.
   */
  handleOpenCreateModal() {
    this.view.openRoleModal({ isEdit: false });
  }

  /**
   * Opens modal to edit an existing role.
   * @param {Object} role
   */
  handleOpenEditModal(role) {
    this.view.openRoleModal({ isEdit: true, role });
  }

  /**
   * Validates form data against MINIMAX equivalence classes.
   * @param {Object} formData
   * @returns {boolean}
   */
  validateFormData(formData, isEdit) {
    this.view.clearErrors();
    let isValid = true;

    // Validate Name (only if create)
    if (!isEdit) {
      const name = formData.name || '';
      if (!name) {
        this.view.showError('name', 'El nombre del rol es obligatorio.');
        isValid = false;
      } else if (name.length < 3 || name.length > 50) {
        this.view.showError('name', 'El nombre del rol debe tener entre 3 y 50 caracteres.');
        isValid = false;
      } else if (!/^ROLE_[A-Z0-9_]+$/.test(name)) {
        this.view.showError('name', 'Formato inválido: debe comenzar por ROLE_ seguido de mayúsculas, números o guiones bajos.');
        isValid = false;
      }
    }

    // Validate Description
    const desc = formData.description || '';
    if (desc.length > 255) {
      this.view.showError('description', 'La descripción no puede exceder los 255 caracteres.');
      isValid = false;
    }

    // Validate Permissions
    const perms = formData.permissionIds || [];
    if (!perms || perms.length === 0) {
      this.view.showError('permissions', 'Debe seleccionar al menos un permiso para el rol.');
      isValid = false;
    }

    return isValid;
  }

  /**
   * Handles submission of the create or update role form.
   * @param {Object} formData
   * @returns {Promise<boolean>}
   */
  async handleFormSubmit(formData) {
    const isEdit = Boolean(formData.id);

    if (!this.validateFormData(formData, isEdit)) {
      return false;
    }

    this.view.setSubmitting(true);
    const token = this.sessionStore.getItem('auth_token');

    try {
      let url = `${this.apiBase}/roles`;
      let method = 'POST';
      let payload;

      if (isEdit) {
        url = `${this.apiBase}/roles/${formData.id}`;
        method = 'PUT';
        payload = {
          description: formData.description,
          active: formData.active,
          permissionIds: formData.permissionIds
        };
      } else {
        payload = {
          name: formData.name,
          description: formData.description,
          permissionIds: formData.permissionIds
        };
      }

      const response = await this.fetchFn(url, {
        method,
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
          'Accept': 'application/json'
        },
        body: JSON.stringify(payload)
      });

      if (response.status === 200 || response.status === 201) {
        this.view.closeRoleModal();
        this.view.showToast(
          'Operación completada',
          isEdit ? 'Rol actualizado correctamente.' : 'Rol creado con éxito.',
          'success'
        );
        await this.reloadRoles();
        return true;
      }

      if (response.status === 401) {
        this.handleUnauthorized();
        return false;
      }

      // Handle 400 or 409 error responses
      const errorData = await response.json().catch(() => ({}));
      const errorMsg = errorData.message || (isEdit ? 'Error al actualizar el rol.' : 'Error al crear el rol.');

      if (response.status === 409) {
        this.view.showError('name', errorMsg);
      } else if (response.status === 400 && errorData.errors) {
        // Validation errors from GlobalExceptionHandler
        Object.keys(errorData.errors).forEach((prop) => {
          this.view.showError(prop, errorData.errors[prop]);
        });
      } else {
        this.view.showToast('Error', errorMsg, 'error');
      }

      return false;
    } catch (err) {
      this.view.showToast('Error de conexión', 'No se pudo comunicar con el servidor.', 'error');
      return false;
    } finally {
      this.view.setSubmitting(false);
    }
  }

  /**
   * Prompts and handles deletion of a custom role.
   * @param {Object} role
   */
  handleDeleteRole(role) {
    if (role.isProtected) {
      this.view.showToast('Acción no permitida', 'No se puede eliminar un rol protegido del sistema.', 'error');
      return;
    }

    this.view.openDeleteModal(role, async () => {
      this.view.setSubmitting(true);
      const token = this.sessionStore.getItem('auth_token');

      try {
        const response = await this.fetchFn(`${this.apiBase}/roles/${role.id}`, {
          method: 'DELETE',
          headers: {
            'Authorization': `Bearer ${token}`,
            'Accept': 'application/json'
          }
        });

        if (response.status === 204 || response.status === 200) {
          this.view.closeDeleteModal();
          this.view.showToast('Rol eliminado', `El rol ${role.name} ha sido eliminado satisfactoriamente.`, 'success');
          await this.reloadRoles();
        } else if (response.status === 401) {
          this.handleUnauthorized();
        } else {
          const errData = await response.json().catch(() => ({}));
          const msg = errData.message || 'No se pudo eliminar el rol.';
          this.view.showToast('Error al eliminar', msg, 'error');
          this.view.closeDeleteModal();
        }
      } catch (err) {
        this.view.showToast('Error de conexión', 'No se pudo comunicar con el servidor.', 'error');
        this.view.closeDeleteModal();
      } finally {
        this.view.setSubmitting(false);
      }
    });
  }

  /**
   * Assigns a role to a user account via PUT /api/v1/users/{id}/role.
   * @param {number|string} userId
   * @param {number|string} roleId
   * @returns {Promise<{ ok: boolean, status: number, message?: string }>}
   */
  async assignRoleToUser(userId, roleId) {
    const token = this.sessionStore.getItem('auth_token');
    try {
      const response = await this.fetchFn(`${this.apiBase}/users/${userId}/role`, {
        method: 'PUT',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
          'Accept': 'application/json'
        },
        body: JSON.stringify({ roleId: Number(roleId) })
      });

      if (response.status === 200) {
        this.view.showToast('Rol asignado', 'El rol ha sido asignado al usuario con éxito.', 'success');
        return { ok: true, status: 200 };
      }
      if (response.status === 401) {
        this.handleUnauthorized();
        return { ok: false, status: 401 };
      }

      const errData = await response.json().catch(() => ({}));
      const msg = errData.message || 'No se pudo asignar el rol al usuario.';
      this.view.showToast('Error de asignación', msg, 'error');
      return { ok: false, status: response.status, message: msg };
    } catch (err) {
      this.view.showToast('Error de conexión', 'No se pudo comunicar con el servidor.', 'error');
      return { ok: false, status: 0 };
    }
  }

  /**
   * Reloads the roles list from the backend without full page refresh.
   */
  async reloadRoles() {
    const rolesResult = await this.fetchRoles();
    if (rolesResult.ok) {
      this.allRoles = rolesResult.data || [];
      this.applyFilterAndRender();
    }
  }

  /**
   * Handles user logout.
   */
  handleLogout() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
    this.view.navigateTo(this.loginRoute);
  }

  /**
   * Handles 401 unauthorized / session expired.
   */
  handleUnauthorized() {
    this.sessionStore.removeItem('auth_token');
    this.sessionStore.removeItem('user_role');
    this.sessionStore.removeItem('user_name');
    this.view.showToast('Sesión caducada', 'Su sesión ha expirado. Por favor, vuelva a identificarse.', 'error');
    setTimeout(() => {
      this.view.navigateTo(this.loginRoute);
    }, 1200);
  }
}
