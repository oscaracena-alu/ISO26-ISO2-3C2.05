/**
 * RoleManagementView
 * Presentation layer component for roles.html (RBAC management).
 * Handles DOM manipulation, event binding, form state, and accessible modals.
 * Zero external dependencies.
 */
export class RoleManagementView {
  constructor() {
    this.container = null;
    this.userNameElem = null;
    this.userRoleBadge = null;
    this.logoutBtn = null;
    this.backBtn = null;

    this.btnOpenCreate = null;
    this.filterStatus = null;
    this.filterStats = null;

    this.loadingElem = null;
    this.emptyElem = null;
    this.tableSection = null;
    this.tableBody = null;

    // Role Modal elements
    this.roleModal = null;
    this.roleForm = null;
    this.modalTitle = null;
    this.btnCloseRoleModal = null;
    this.btnCancelRoleModal = null;
    this.btnSubmitRole = null;
    this.btnSubmitRoleLabel = null;

    this.inputRoleId = null;
    this.inputRoleName = null;
    this.inputRoleDesc = null;
    this.inputRoleActive = null;
    this.charCounter = null;
    this.permissionsCatalog = null;
    this.btnSelectAllPerms = null;
    this.btnDeselectAllPerms = null;

    this.errorRoleName = null;
    this.errorRoleDesc = null;
    this.errorRolePerms = null;

    // Delete Modal elements
    this.deleteModal = null;
    this.deleteRoleName = null;
    this.btnCloseDeleteModal = null;
    this.btnCancelDelete = null;
    this.btnConfirmDelete = null;

    // Toast container
    this.toastContainer = null;

    // Callbacks
    this.createClickCallback = null;
    this.logoutClickCallback = null;
    this.filterChangeCallback = null;
    this.formSubmitCallback = null;
    this.confirmDeleteCallback = null;
  }

  /**
   * Initializes DOM references and attaches UI listeners.
   */
  render() {
    this.container = document.getElementById('roles-app');
    this.userNameElem = document.getElementById('user-display-name');
    this.userRoleBadge = document.getElementById('user-role-badge');
    this.logoutBtn = document.getElementById('btn-logout');
    this.backBtn = document.getElementById('btn-back-dashboard');

    this.btnOpenCreate = document.getElementById('btn-open-create-modal');
    this.filterStatus = document.getElementById('filter-status');
    this.filterStats = document.getElementById('filter-stats');

    this.loadingElem = document.getElementById('roles-loading');
    this.emptyElem = document.getElementById('roles-empty');
    this.tableSection = document.getElementById('roles-table-section');
    this.tableBody = document.getElementById('roles-tbody');

    // Role Modal
    this.roleModal = document.getElementById('role-modal');
    this.roleForm = document.getElementById('role-form');
    this.modalTitle = document.getElementById('modal-title');
    this.btnCloseRoleModal = document.getElementById('btn-close-role-modal');
    this.btnCancelRoleModal = document.getElementById('btn-cancel-role-modal');
    this.btnSubmitRole = document.getElementById('btn-submit-role');
    this.btnSubmitRoleLabel = document.getElementById('btn-submit-role-label');

    this.inputRoleId = document.getElementById('form-role-id');
    this.inputRoleName = document.getElementById('form-role-name');
    this.inputRoleDesc = document.getElementById('form-role-description');
    this.inputRoleActive = document.getElementById('form-role-active');
    this.charCounter = document.getElementById('char-counter');
    this.permissionsCatalog = document.getElementById('permissions-catalog');
    this.btnSelectAllPerms = document.getElementById('btn-select-all-perms');
    this.btnDeselectAllPerms = document.getElementById('btn-deselect-all-perms');

    this.errorRoleName = document.getElementById('error-role-name');
    this.errorRoleDesc = document.getElementById('error-role-description');
    this.errorRolePerms = document.getElementById('error-role-permissions');

    // Delete Modal
    this.deleteModal = document.getElementById('delete-modal');
    this.deleteRoleName = document.getElementById('delete-role-name');
    this.btnCloseDeleteModal = document.getElementById('btn-close-delete-modal');
    this.btnCancelDelete = document.getElementById('btn-cancel-delete');
    this.btnConfirmDelete = document.getElementById('btn-confirm-delete');

    this.toastContainer = document.getElementById('toast-container');

    this._bindStaticEvents();
  }

  /**
   * Sets the user display name and role badge in the navbar.
   * @param {string} name
   * @param {string} role
   */
  setUserProfile(name, role) {
    if (this.userNameElem) {
      this.userNameElem.textContent = name && name.trim() ? name.trim() : 'Administrador General';
    }
    if (this.userRoleBadge) {
      const cleanRole = String(role || 'ADMIN').replace(/^ROLE_/, '');
      this.userRoleBadge.textContent = `Administrador · ${cleanRole}`;
    }
  }

  /**
   * Toggles the loading spinner visibility.
   * When loading begins, hides both the table and empty state.
   * When loading finishes, only hides the spinner, preserving the table/empty visibility.
   * @param {boolean} isLoading
   */
  setLoading(isLoading) {
    if (this.loadingElem) {
      this.loadingElem.hidden = !isLoading;
    }
    if (isLoading) {
      if (this.tableSection) {
        this.tableSection.hidden = true;
      }
      if (this.emptyElem) {
        this.emptyElem.hidden = true;
      }
    }
  }

  /**
   * Toggles the empty state visibility.
   * @param {boolean} isEmpty
   */
  setEmpty(isEmpty) {
    if (this.emptyElem) {
      this.emptyElem.hidden = !isEmpty;
    }
    if (this.tableSection) {
      this.tableSection.hidden = isEmpty;
    }
  }

  /**
   * Updates the filter counts text.
   * @param {number} displayed
   * @param {number} total
   */
  updateFilterStats(displayed, total) {
    if (this.filterStats) {
      this.filterStats.textContent = `Mostrando ${displayed} de ${total} rol${total === 1 ? '' : 'es'}`;
    }
  }

  /**
   * Renders the roles table rows safely using textContent.
   * @param {Array<Object>} roles
   * @param {Object} handlers - { onEdit: Function, onDelete: Function }
   */
  renderRolesTable(roles, { onEdit, onDelete }) {
    if (!this.tableBody) return;
    this.tableBody.innerHTML = '';

    if (!roles || roles.length === 0) {
      this.setEmpty(true);
      return;
    }

    this.setEmpty(false);

    roles.forEach((role) => {
      const tr = document.createElement('tr');

      // 1. Name
      const tdName = document.createElement('td');
      const spanCode = document.createElement('span');
      spanCode.className = 'role-code';
      spanCode.textContent = role.name;
      tdName.appendChild(spanCode);
      tr.appendChild(tdName);

      // 2. Description
      const tdDesc = document.createElement('td');
      const pDesc = document.createElement('p');
      pDesc.className = 'role-desc';
      pDesc.textContent = role.description || '—';
      tdDesc.appendChild(pDesc);
      tr.appendChild(tdDesc);

      // 3. Status
      const tdStatus = document.createElement('td');
      const badgeStatus = document.createElement('span');
      if (role.active) {
        badgeStatus.className = 'badge badge-success';
        badgeStatus.textContent = 'Activo';
      } else {
        badgeStatus.className = 'badge badge-inactive';
        badgeStatus.textContent = 'Inactivo';
      }
      tdStatus.appendChild(badgeStatus);
      tr.appendChild(tdStatus);

      // 4. Protection Type
      const tdProtected = document.createElement('td');
      const badgeType = document.createElement('span');
      if (role.isProtected) {
        badgeType.className = 'badge badge-protected';
        badgeType.textContent = 'Sistema';
      } else {
        badgeType.className = 'badge badge-custom';
        badgeType.textContent = 'Personalizado';
      }
      tdProtected.appendChild(badgeType);
      tr.appendChild(tdProtected);

      // 5. Permissions
      const tdPerms = document.createElement('td');
      const permsCount = role.permissions ? role.permissions.length : 0;
      const permPill = document.createElement('span');
      permPill.className = 'perm-pill';
      permPill.textContent = `${permsCount} permiso${permsCount === 1 ? '' : 's'}`;
      tdPerms.appendChild(permPill);
      tr.appendChild(tdPerms);

      // 6. Actions
      const tdActions = document.createElement('td');
      tdActions.className = 'text-right';

      const actionGroup = document.createElement('div');
      actionGroup.className = 'action-buttons';

      // Edit button
      const btnEdit = document.createElement('button');
      btnEdit.type = 'button';
      btnEdit.className = 'btn-icon-action';
      btnEdit.setAttribute('aria-label', `Editar rol ${role.name}`);
      btnEdit.title = 'Editar rol';
      const iconEdit = document.createElement('span');
      iconEdit.className = 'material-symbols-outlined';
      iconEdit.setAttribute('aria-hidden', 'true');
      iconEdit.textContent = 'edit';
      btnEdit.appendChild(iconEdit);
      btnEdit.addEventListener('click', () => onEdit(role));
      actionGroup.appendChild(btnEdit);

      // Delete button
      const btnDelete = document.createElement('button');
      btnDelete.type = 'button';
      btnDelete.className = 'btn-icon-action danger';
      btnDelete.setAttribute('aria-label', `Eliminar rol ${role.name}`);

      if (role.isProtected) {
        btnDelete.disabled = true;
        btnDelete.title = 'Los roles del sistema están protegidos y no se pueden eliminar';
      } else {
        btnDelete.title = 'Eliminar rol';
        btnDelete.addEventListener('click', () => onDelete(role));
      }

      const iconDelete = document.createElement('span');
      iconDelete.className = 'material-symbols-outlined';
      iconDelete.setAttribute('aria-hidden', 'true');
      iconDelete.textContent = 'delete';
      btnDelete.appendChild(iconDelete);
      actionGroup.appendChild(btnDelete);

      tdActions.appendChild(actionGroup);
      tr.appendChild(tdActions);

      this.tableBody.appendChild(tr);
    });
  }

  /**
   * Renders the permission catalog checkboxes grouped by module.
   * @param {Array<Object>} permissions
   */
  renderPermissionsCatalog(permissions) {
    if (!this.permissionsCatalog) return;
    this.permissionsCatalog.innerHTML = '';

    // Group by module
    const grouped = {};
    (permissions || []).forEach((perm) => {
      const moduleKey = perm.module || 'GENERAL';
      if (!grouped[moduleKey]) {
        grouped[moduleKey] = [];
      }
      grouped[moduleKey].push(perm);
    });

    Object.keys(grouped).sort().forEach((moduleName) => {
      const card = document.createElement('div');
      card.className = 'perm-module-card';

      const title = document.createElement('h3');
      title.className = 'perm-module-title';
      title.textContent = `Módulo: ${moduleName}`;
      card.appendChild(title);

      const list = document.createElement('div');
      list.className = 'perm-module-list';

      grouped[moduleName].forEach((perm) => {
        const label = document.createElement('label');
        label.className = 'perm-checkbox-item';

        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.value = String(perm.id);
        checkbox.name = 'permission_id';
        checkbox.dataset.key = perm.key;

        const info = document.createElement('div');
        info.className = 'perm-item-info';

        const nameSpan = document.createElement('span');
        nameSpan.className = 'perm-item-name';
        nameSpan.textContent = perm.name;

        const keySpan = document.createElement('span');
        keySpan.className = 'perm-item-key';
        keySpan.textContent = perm.key;

        info.appendChild(nameSpan);
        info.appendChild(keySpan);

        label.appendChild(checkbox);
        label.appendChild(info);
        list.appendChild(label);
      });

      card.appendChild(list);
      this.permissionsCatalog.appendChild(card);
    });
  }

  /**
   * Opens the Role Form Modal in create or edit mode.
   * @param {Object} params
   * @param {boolean} params.isEdit
   * @param {Object} [params.role]
   */
  openRoleModal({ isEdit, role = null }) {
    this.clearErrors();

    if (this.roleModal) {
      this.roleModal.hidden = false;
    }

    if (isEdit && role) {
      if (this.modalTitle) this.modalTitle.textContent = `Editar Rol: ${role.name}`;
      if (this.btnSubmitRoleLabel) this.btnSubmitRoleLabel.textContent = 'Actualizar Rol';
      if (this.inputRoleId) this.inputRoleId.value = role.id;
      if (this.inputRoleName) {
        this.inputRoleName.value = role.name;
        this.inputRoleName.disabled = true; // Name immutable in update
      }
      if (this.inputRoleDesc) {
        this.inputRoleDesc.value = role.description || '';
        this._updateCharCounter();
      }
      if (this.inputRoleActive) {
        this.inputRoleActive.checked = Boolean(role.active);
      }

      // Check assigned permissions
      const assignedIds = new Set((role.permissions || []).map((p) => String(p.id)));
      const checkboxes = this.permissionsCatalog.querySelectorAll('input[type="checkbox"]');
      checkboxes.forEach((cb) => {
        cb.checked = assignedIds.has(cb.value);
      });
    } else {
      if (this.modalTitle) this.modalTitle.textContent = 'Nuevo Rol';
      if (this.btnSubmitRoleLabel) this.btnSubmitRoleLabel.textContent = 'Guardar Rol';
      if (this.inputRoleId) this.inputRoleId.value = '';
      if (this.inputRoleName) {
        this.inputRoleName.value = '';
        this.inputRoleName.disabled = false;
      }
      if (this.inputRoleDesc) {
        this.inputRoleDesc.value = '';
        this._updateCharCounter();
      }
      if (this.inputRoleActive) {
        this.inputRoleActive.checked = true;
      }

      // Clear all checkboxes
      const checkboxes = this.permissionsCatalog.querySelectorAll('input[type="checkbox"]');
      checkboxes.forEach((cb) => {
        cb.checked = false;
      });
    }

    if (!isEdit && this.inputRoleName) {
      this.inputRoleName.focus();
    } else if (this.inputRoleDesc) {
      this.inputRoleDesc.focus();
    }
  }

  /**
   * Closes the role form modal and resets errors.
   */
  closeRoleModal() {
    if (this.roleModal) {
      this.roleModal.hidden = true;
    }
    this.clearErrors();
  }

  /**
   * Opens the confirmation modal for deleting a role.
   * @param {Object} role
   * @param {Function} onConfirm
   */
  openDeleteModal(role, onConfirm) {
    if (!role || !this.deleteModal) return;

    if (this.deleteRoleName) {
      this.deleteRoleName.textContent = role.name;
    }
    this.confirmDeleteCallback = onConfirm;
    this.deleteModal.hidden = false;

    if (this.btnCancelDelete) {
      this.btnCancelDelete.focus();
    }
  }

  /**
   * Closes the delete confirmation modal.
   */
  closeDeleteModal() {
    if (this.deleteModal) {
      this.deleteModal.hidden = true;
    }
    this.confirmDeleteCallback = null;
  }

  /**
   * Displays an inline validation error message for a specific field.
   * @param {'name'|'description'|'permissions'} field
   * @param {string} message
   */
  showError(field, message) {
    if (field === 'name') {
      if (this.inputRoleName) this.inputRoleName.classList.add('input-error');
      if (this.errorRoleName) {
        this.errorRoleName.textContent = message;
        this.errorRoleName.hidden = false;
      }
    } else if (field === 'description') {
      if (this.inputRoleDesc) this.inputRoleDesc.classList.add('input-error');
      if (this.errorRoleDesc) {
        this.errorRoleDesc.textContent = message;
        this.errorRoleDesc.hidden = false;
      }
    } else if (field === 'permissions') {
      if (this.errorRolePerms) {
        this.errorRolePerms.textContent = message;
        this.errorRolePerms.hidden = false;
      }
    }
  }

  /**
   * Clears all validation errors and input error styles.
   */
  clearErrors() {
    if (this.inputRoleName) this.inputRoleName.classList.remove('input-error');
    if (this.inputRoleDesc) this.inputRoleDesc.classList.remove('input-error');

    if (this.errorRoleName) {
      this.errorRoleName.textContent = '';
      this.errorRoleName.hidden = true;
    }
    if (this.errorRoleDesc) {
      this.errorRoleDesc.textContent = '';
      this.errorRoleDesc.hidden = true;
    }
    if (this.errorRolePerms) {
      this.errorRolePerms.textContent = '';
      this.errorRolePerms.hidden = true;
    }
  }

  /**
   * Controls submit button loading/disabled state to prevent duplicate submissions.
   * @param {boolean} isSubmitting
   */
  setSubmitting(isSubmitting) {
    if (this.btnSubmitRole) {
      this.btnSubmitRole.disabled = isSubmitting;
    }
    if (this.btnConfirmDelete) {
      this.btnConfirmDelete.disabled = isSubmitting;
    }
  }

  /**
   * Displays a toast notification.
   * @param {string} title
   * @param {string} message
   * @param {'success'|'error'|'info'} [type='info']
   */
  showToast(title, message, type = 'info') {
    if (!this.toastContainer) return;

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.setAttribute('role', 'alert');

    const icon = document.createElement('span');
    icon.className = 'material-symbols-outlined toast-icon';
    icon.setAttribute('aria-hidden', 'true');
    icon.textContent = type === 'success' ? 'check_circle' : type === 'error' ? 'error' : 'info';

    const content = document.createElement('div');
    content.className = 'toast-content';

    const titleElem = document.createElement('div');
    titleElem.className = 'toast-title';
    titleElem.textContent = title;

    const msgElem = document.createElement('div');
    msgElem.className = 'toast-message';
    msgElem.textContent = message;

    content.appendChild(titleElem);
    content.appendChild(msgElem);

    const closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'toast-close';
    closeBtn.setAttribute('aria-label', 'Cerrar notificación');
    const closeIcon = document.createElement('span');
    closeIcon.className = 'material-symbols-outlined';
    closeIcon.setAttribute('aria-hidden', 'true');
    closeIcon.textContent = 'close';
    closeBtn.appendChild(closeIcon);

    closeBtn.addEventListener('click', () => {
      toast.remove();
    });

    toast.appendChild(icon);
    toast.appendChild(content);
    toast.appendChild(closeBtn);

    this.toastContainer.appendChild(toast);

    // Auto-remove after 4 seconds
    setTimeout(() => {
      if (toast.isConnected) {
        toast.remove();
      }
    }, 4000);
  }

  /**
   * Navigates the browser to another page.
   * @param {string} route
   */
  navigateTo(route) {
    window.location.assign(route);
  }

  /**
   * Binds view event listeners.
   * @param {Object} handlers
   */
  bindEvents({ onOpenCreate, onLogout, onFilterChange, onFormSubmit }) {
    this.createClickCallback = onOpenCreate;
    this.logoutClickCallback = onLogout;
    this.filterChangeCallback = onFilterChange;
    this.formSubmitCallback = onFormSubmit;
  }

  /**
   * @private
   */
  _bindStaticEvents() {
    if (this.btnOpenCreate) {
      this.btnOpenCreate.addEventListener('click', () => {
        if (this.createClickCallback) this.createClickCallback();
      });
    }

    if (this.logoutBtn) {
      this.logoutBtn.addEventListener('click', () => {
        if (this.logoutClickCallback) this.logoutClickCallback();
      });
    }

    if (this.filterStatus) {
      this.filterStatus.addEventListener('change', (e) => {
        if (this.filterChangeCallback) {
          this.filterChangeCallback(e.target.value);
        }
      });
    }

    if (this.btnCloseRoleModal) {
      this.btnCloseRoleModal.addEventListener('click', () => this.closeRoleModal());
    }

    if (this.btnCancelRoleModal) {
      this.btnCancelRoleModal.addEventListener('click', () => this.closeRoleModal());
    }

    if (this.inputRoleDesc) {
      this.inputRoleDesc.addEventListener('input', () => this._updateCharCounter());
    }

    if (this.btnSelectAllPerms) {
      this.btnSelectAllPerms.addEventListener('click', () => {
        const checkboxes = this.permissionsCatalog.querySelectorAll('input[type="checkbox"]');
        checkboxes.forEach((cb) => (cb.checked = true));
      });
    }

    if (this.btnDeselectAllPerms) {
      this.btnDeselectAllPerms.addEventListener('click', () => {
        const checkboxes = this.permissionsCatalog.querySelectorAll('input[type="checkbox"]');
        checkboxes.forEach((cb) => (cb.checked = false));
      });
    }

    if (this.roleForm) {
      this.roleForm.addEventListener('submit', (e) => {
        e.preventDefault();
        if (this.formSubmitCallback) {
          const selectedPermIds = [];
          const checkboxes = this.permissionsCatalog.querySelectorAll('input[type="checkbox"]:checked');
          checkboxes.forEach((cb) => selectedPermIds.push(Number(cb.value)));

          this.formSubmitCallback({
            id: this.inputRoleId ? this.inputRoleId.value : '',
            name: this.inputRoleName ? this.inputRoleName.value.trim() : '',
            description: this.inputRoleDesc ? this.inputRoleDesc.value.trim() : '',
            active: this.inputRoleActive ? this.inputRoleActive.checked : true,
            permissionIds: selectedPermIds
          });
        }
      });
    }

    // Delete Modal
    if (this.btnCloseDeleteModal) {
      this.btnCloseDeleteModal.addEventListener('click', () => this.closeDeleteModal());
    }

    if (this.btnCancelDelete) {
      this.btnCancelDelete.addEventListener('click', () => this.closeDeleteModal());
    }

    if (this.btnConfirmDelete) {
      this.btnConfirmDelete.addEventListener('click', () => {
        if (this.confirmDeleteCallback) {
          this.confirmDeleteCallback();
        }
      });
    }

    // Close modals on Escape key
    window.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        if (this.roleModal && !this.roleModal.hidden) {
          this.closeRoleModal();
        } else if (this.deleteModal && !this.deleteModal.hidden) {
          this.closeDeleteModal();
        }
      }
    });
  }

  /**
   * @private
   */
  _updateCharCounter() {
    if (this.inputRoleDesc && this.charCounter) {
      const len = this.inputRoleDesc.value.length;
      this.charCounter.textContent = `${len} / 255`;
    }
  }
}
