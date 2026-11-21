/**
 * Unit Tests for RoleManagementController
 * Uses Node.js native test runner (node:test and node:assert/strict).
 * Implements MINIMAX testing criteria: Equivalence Partitioning, Boundary Values,
 * and Error-Guessing.
 * Zero external dependencies.
 */
import { describe, it, beforeEach } from 'node:test';
import assert from 'node:assert/strict';
import { RoleManagementController } from '../../main/resources/static/js/controllers/RoleManagementController.js';

describe('RoleManagementController Unit Tests (MINIMAX Criteria)', () => {
  let mockView;
  let sessionStorageStore;
  let fetchCalls;
  let fetchMock;
  let controller;

  const mockPermissions = [
    { id: 1, key: 'ROLES_GESTION', name: 'Gestión de roles', module: 'SISTEMA' },
    { id: 2, key: 'PARAM_CONFIG', name: 'Configuración global', module: 'SISTEMA' },
    { id: 10, key: 'PRESCRIPCION_CREAR', name: 'Prescribir prueba', module: 'CLINICO' }
  ];

  const mockAdminRole = {
    id: 1,
    name: 'ROLE_ADMIN',
    description: 'Administrador total',
    active: true,
    isProtected: true,
    permissions: [mockPermissions[0], mockPermissions[1]]
  };

  const mockDoctorRole = {
    id: 2,
    name: 'ROLE_MEDICO',
    description: 'Facultativo clínico',
    active: true,
    isProtected: false,
    permissions: [mockPermissions[2]]
  };

  const mockInactiveRole = {
    id: 3,
    name: 'ROLE_INACTIVO',
    description: 'Rol en desuso',
    active: false,
    isProtected: false,
    permissions: [mockPermissions[0]]
  };

  beforeEach(() => {
    sessionStorageStore = {
      'auth_token': 'mock.jwt.token',
      'user_role': 'ROLE_ADMIN',
      'user_name': 'Admin User'
    };

    globalThis.sessionStorage = {
      getItem: (key) => sessionStorageStore[key] || null,
      setItem: (key, value) => { sessionStorageStore[key] = String(value); },
      removeItem: (key) => { delete sessionStorageStore[key]; },
      clear: () => { sessionStorageStore = {}; }
    };

    fetchCalls = [];
    fetchMock = async (url, options = {}) => {
      fetchCalls.push({ url, options });

      if (url.includes('/api/v1/permissions')) {
        return {
          ok: true,
          status: 200,
          json: async () => mockPermissions
        };
      }

      if (url.includes('/api/v1/roles') && (!options.method || options.method === 'GET')) {
        return {
          ok: true,
          status: 200,
          json: async () => [mockAdminRole, mockDoctorRole, mockInactiveRole]
        };
      }

      return {
        ok: true,
        status: 200,
        json: async () => ({})
      };
    };

    mockView = {
      rendered: false,
      userProfile: null,
      loading: false,
      empty: false,
      tableRoles: null,
      tableHandlers: null,
      permissions: null,
      modalState: null,
      deleteModalState: null,
      errors: {},
      toasts: [],
      submitting: false,
      filterStats: null,
      navigatedRoute: null,
      eventsBound: null,

      render() { this.rendered = true; },
      setUserProfile(name, role) { this.userProfile = { name, role }; },
      setLoading(isLoading) { this.loading = isLoading; },
      setEmpty(isEmpty) { this.empty = isEmpty; },
      updateFilterStats(displayed, total) { this.filterStats = { displayed, total }; },
      renderRolesTable(roles, handlers) { this.tableRoles = roles; this.tableHandlers = handlers; },
      renderPermissionsCatalog(perms) { this.permissions = perms; },
      openRoleModal(params) { this.modalState = params; },
      closeRoleModal() { this.modalState = null; },
      openDeleteModal(role, onConfirm) { this.deleteModalState = { role, onConfirm }; },
      closeDeleteModal() { this.deleteModalState = null; },
      showError(field, message) { this.errors[field] = message; },
      clearErrors() { this.errors = {}; },
      setSubmitting(isSubmitting) { this.submitting = isSubmitting; },
      showToast(title, message, type) { this.toasts.push({ title, message, type }); },
      navigateTo(route) { this.navigatedRoute = route; },
      bindEvents(handlers) { this.eventsBound = handlers; }
    };

    controller = new RoleManagementController(mockView, {
      sessionStore: globalThis.sessionStorage,
      fetch: fetchMock,
      apiBase: '/api/v1',
      loginRoute: 'index.html',
      dashboardRoute: 'dashboard.html'
    });
  });

  // =========================================================================
  // 1. Session & Access Control Partitions (CE_6, CE_7, CE_8)
  // =========================================================================
  describe('Control de Sesión y Autorización RBAC (CE_6, CE_7, CE_8)', () => {
    it('CE_7 (Inválida): Redirección inmediata a login si no existe token en sessionStorage', async () => {
      delete sessionStorageStore['auth_token'];
      const ok = await controller.init();

      assert.strictEqual(ok, false);
      assert.strictEqual(mockView.navigatedRoute, 'index.html');
      assert.strictEqual(fetchCalls.length, 0);
    });

    it('CE_8 (Inválida): Bloqueo y redirección a dashboard si el usuario no tiene rol administrador', async () => {
      sessionStorageStore['user_role'] = 'ROLE_MEDICO';
      const ok = await controller.init();

      assert.strictEqual(ok, false);
      assert.strictEqual(mockView.navigatedRoute, 'dashboard.html');
      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].type, 'error');
      assert.strictEqual(fetchCalls.length, 0);
    });

    it('CE_6 (Válida): Carga inicial completa para usuario con rol ROLE_ADMIN', async () => {
      sessionStorageStore['user_role'] = 'ROLE_ADMIN';
      const ok = await controller.init();

      assert.strictEqual(ok, true);
      assert.strictEqual(mockView.rendered, true);
      assert.strictEqual(mockView.userProfile.name, 'Admin User');
      assert.strictEqual(mockView.userProfile.role, 'ROLE_ADMIN');
      assert.strictEqual(mockView.permissions.length, 3);
      // Filter is 'active' by default -> 2 active roles
      assert.strictEqual(mockView.tableRoles.length, 2);
      assert.strictEqual(mockView.filterStats.displayed, 2);
      assert.strictEqual(mockView.filterStats.total, 3);
    });

    it('CE_6 (Válida - Variante): Permite acceso si el rol se almacena como "ADMIN" o "ADMINISTRADOR"', () => {
      sessionStorageStore['user_role'] = 'ADMIN';
      assert.strictEqual(controller.checkAuthentication(), true);

      sessionStorageStore['user_role'] = 'ADMINISTRADOR';
      assert.strictEqual(controller.checkAuthentication(), true);
    });
  });

  // =========================================================================
  // 2. Form Validation Partitions & Boundary Values (CE_1 to CE_5)
  // =========================================================================
  describe('Particiones de Formulario y Valores Límite (CE_1 a CE_5)', () => {
    beforeEach(async () => {
      await controller.init();
    });

    it('CE_1 (Válida): Envío correcto con nombre válido, descripción <= 255 y al menos 1 permiso', async () => {
      let createCall = null;
      controller.fetchFn = async (url, opts) => {
        if (opts.method === 'POST') {
          createCall = { url, opts };
          return { ok: true, status: 201, json: async () => ({ id: 5, name: 'ROLE_TECNICO' }) };
        }
        return { ok: true, status: 200, json: async () => [] };
      };

      const result = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_TECNICO_SALA',
        description: 'Personal de sala de radiología',
        active: true,
        permissionIds: [1, 2]
      });

      assert.strictEqual(result, true);
      assert.ok(createCall);
      assert.strictEqual(createCall.url, '/api/v1/roles');
      assert.strictEqual(createCall.opts.method, 'POST');
      assert.strictEqual(createCall.opts.headers['Authorization'], 'Bearer mock.jwt.token');

      const body = JSON.parse(createCall.opts.body);
      assert.strictEqual(body.name, 'ROLE_TECNICO_SALA');
      assert.deepStrictEqual(body.permissionIds, [1, 2]);

      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].type, 'success');
    });

    it('CE_2 (Inválida): Nombre vacío o menor a 3 caracteres es rechazado en cliente', async () => {
      const resEmpty = await controller.handleFormSubmit({
        id: '',
        name: '',
        description: 'Desc',
        permissionIds: [1]
      });
      assert.strictEqual(resEmpty, false);
      assert.ok(mockView.errors['name']);

      const resShort = await controller.handleFormSubmit({
        id: '',
        name: 'RO',
        description: 'Desc',
        permissionIds: [1]
      });
      assert.strictEqual(resShort, false);
      assert.strictEqual(mockView.errors['name'], 'El nombre del rol debe tener entre 3 y 50 caracteres.');
    });

    it('Valor Límite: Longitud de nombre exactamente en los límites [3, 50]', () => {
      // Longitud 2 (Inválido exterior)
      assert.strictEqual(controller.validateFormData({ name: 'RO', permissionIds: [1] }, false), false);

      // Longitud 3 (Límite inferior válido para regex ROLE_ -> ROLE_A = 6 chars)
      assert.strictEqual(controller.validateFormData({ name: 'ROLE_A', permissionIds: [1] }, false), true);

      // Longitud 50 (Límite superior válido)
      const name50 = 'ROLE_' + 'A'.repeat(45);
      assert.strictEqual(name50.length, 50);
      assert.strictEqual(controller.validateFormData({ name: name50, permissionIds: [1] }, false), true);

      // Longitud 51 (Inválido exterior)
      const name51 = 'ROLE_' + 'A'.repeat(46);
      assert.strictEqual(name51.length, 51);
      assert.strictEqual(controller.validateFormData({ name: name51, permissionIds: [1] }, false), false);
    });

    it('CE_2b (Inválida): Nombre sin prefijo ROLE_ o con caracteres no permitidos', async () => {
      const res = await controller.handleFormSubmit({
        id: '',
        name: 'TECNICO_SALA',
        permissionIds: [1]
      });
      assert.strictEqual(res, false);
      assert.ok(mockView.errors['name'].includes('ROLE_'));
    });

    it('CE_4 (Inválida): Sin permisos seleccionados es rechazado en cliente', async () => {
      const res = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_VALIDO',
        permissionIds: []
      });
      assert.strictEqual(res, false);
      assert.ok(mockView.errors['permissions']);
      assert.strictEqual(mockView.errors['permissions'], 'Debe seleccionar al menos un permiso para el rol.');
    });

    it('CE_5 (Inválida) y Valores Límite: Descripción superior a 255 caracteres', () => {
      // 0 caracteres (Válido vacío)
      assert.strictEqual(controller.validateFormData({ name: 'ROLE_OK', description: '', permissionIds: [1] }, false), true);

      // 255 caracteres (Límite superior válido)
      const desc255 = 'a'.repeat(255);
      assert.strictEqual(controller.validateFormData({ name: 'ROLE_OK', description: desc255, permissionIds: [1] }, false), true);

      // 256 caracteres (Inválido exterior - CE_5)
      const desc256 = 'a'.repeat(256);
      assert.strictEqual(controller.validateFormData({ name: 'ROLE_OK', description: desc256, permissionIds: [1] }, false), false);
      assert.ok(mockView.errors['description']);
    });

    it('Actualización de Rol (Edición): Realiza PUT /api/v1/roles/{id} sin validar obligatoriedad de nombre', async () => {
      let putCall = null;
      controller.fetchFn = async (url, opts) => {
        if (opts.method === 'PUT') {
          putCall = { url, opts };
          return { ok: true, status: 200, json: async () => ({ id: 2, name: 'ROLE_MEDICO' }) };
        }
        return { ok: true, status: 200, json: async () => [] };
      };

      const result = await controller.handleFormSubmit({
        id: '2',
        name: 'ROLE_MEDICO',
        description: 'Descripción actualizada',
        active: false,
        permissionIds: [10]
      });

      assert.strictEqual(result, true);
      assert.ok(putCall);
      assert.strictEqual(putCall.url, '/api/v1/roles/2');
      assert.strictEqual(putCall.opts.method, 'PUT');
      const body = JSON.parse(putCall.opts.body);
      assert.strictEqual(body.description, 'Descripción actualizada');
      assert.strictEqual(body.active, false);
      assert.deepStrictEqual(body.permissionIds, [10]);
    });
  });

  // =========================================================================
  // 3. Error-Guessing & Exceptional Paths
  // =========================================================================
  describe('Conjetura de Errores (Error-Guessing) y Flujos Alternativos', () => {
    beforeEach(async () => {
      await controller.init();
    });

    it('Error-Guessing: Protección contra doble clic - setSubmitting(true) durante llamada', async () => {
      let isSubmittingDuringCall = false;
      controller.fetchFn = async () => {
        isSubmittingDuringCall = mockView.submitting;
        return { ok: true, status: 200, json: async () => ({ id: 1 }) };
      };

      await controller.handleFormSubmit({
        id: '1',
        description: 'Desc',
        active: true,
        permissionIds: [1]
      });

      assert.strictEqual(isSubmittingDuringCall, true);
      assert.strictEqual(mockView.submitting, false); // Restored in finally
    });

    it('Error-Guessing: Conflicto 409 (Nombre de rol duplicado) muestra error en el campo name', async () => {
      controller.fetchFn = async () => {
        return {
          ok: false,
          status: 409,
          json: async () => ({ message: 'Ya existe un rol registrado con el nombre: ROLE_ADMIN' })
        };
      };

      const result = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_ADMIN',
        description: 'Duplicado',
        permissionIds: [1]
      });

      assert.strictEqual(result, false);
      assert.strictEqual(mockView.errors['name'], 'Ya existe un rol registrado con el nombre: ROLE_ADMIN');
    });

    it('Error-Guessing: Error 400 con mapa de validaciones resalta los campos afectados', async () => {
      controller.fetchFn = async () => {
        return {
          ok: false,
          status: 400,
          json: async () => ({
            message: 'Errores de validación',
            errors: {
              name: 'El nombre es obligatorio',
              description: 'Descripción excesivamente larga'
            }
          })
        };
      };

      const result = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_ERR',
        description: 'Desc',
        permissionIds: [1]
      });

      assert.strictEqual(result, false);
      assert.strictEqual(mockView.errors['name'], 'El nombre es obligatorio');
      assert.strictEqual(mockView.errors['description'], 'Descripción excesivamente larga');
    });

    it('Error-Guessing: Expiración de token (401) limpia sessionStorage y redirige a login', async () => {
      controller.fetchFn = async () => {
        return { ok: false, status: 401 };
      };

      const result = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_TEST',
        permissionIds: [1]
      });

      assert.strictEqual(result, false);
      assert.strictEqual(sessionStorageStore['auth_token'], undefined);
      assert.strictEqual(mockView.toasts[0].title, 'Sesión caducada');
    });

    it('Error-Guessing: Fallo de red (Failed to fetch / TypeError) muestra toast descriptivo', async () => {
      controller.fetchFn = async () => {
        throw new TypeError('Failed to fetch');
      };

      const result = await controller.handleFormSubmit({
        id: '',
        name: 'ROLE_TEST',
        permissionIds: [1]
      });

      assert.strictEqual(result, false);
      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].title, 'Error de conexión');
    });

    it('Error-Guessing: Intento de eliminar un rol protegido del sistema es bloqueado con advertencia', () => {
      controller.handleDeleteRole(mockAdminRole);

      assert.strictEqual(mockView.deleteModalState, null);
      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].title, 'Acción no permitida');
    });

    it('Flujo de Borrado: Eliminar rol personalizado ejecuta DELETE y actualiza la lista', async () => {
      let deleteCalled = false;
      controller.fetchFn = async (url, opts) => {
        if (opts.method === 'DELETE') {
          deleteCalled = true;
          return { ok: true, status: 204 };
        }
        return { ok: true, status: 200, json: async () => [] };
      };

      controller.handleDeleteRole(mockDoctorRole);
      assert.ok(mockView.deleteModalState);
      assert.strictEqual(mockView.deleteModalState.role.name, 'ROLE_MEDICO');

      // Trigger confirm callback
      await mockView.deleteModalState.onConfirm();

      assert.strictEqual(deleteCalled, true);
      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].type, 'success');
    });

    it('Error-Guessing: Error 409 al borrar (Rol en uso) muestra mensaje informativo', async () => {
      controller.fetchFn = async (url, opts) => {
        if (opts.method === 'DELETE') {
          return {
            ok: false,
            status: 409,
            json: async () => ({ message: 'No se puede eliminar: rol asignado a usuarios' })
          };
        }
        return { ok: true, status: 200, json: async () => [] };
      };

      controller.handleDeleteRole(mockDoctorRole);
      await mockView.deleteModalState.onConfirm();

      assert.strictEqual(mockView.toasts.length, 1);
      assert.strictEqual(mockView.toasts[0].title, 'Error al eliminar');
      assert.strictEqual(mockView.toasts[0].message, 'No se puede eliminar: rol asignado a usuarios');
    });
  });

  // =========================================================================
  // 4. Filtering and Navigation
  // =========================================================================
  describe('Filtrado reactivo y Navegación', () => {
    beforeEach(async () => {
      await controller.init();
    });

    it('Filtro "all": Muestra los 3 roles disponibles', () => {
      controller.handleFilterChange('all');

      assert.strictEqual(mockView.tableRoles.length, 3);
      assert.strictEqual(mockView.filterStats.displayed, 3);
      assert.strictEqual(mockView.filterStats.total, 3);
    });

    it('Filtro "inactive": Muestra únicamente el rol inactivo', () => {
      controller.handleFilterChange('inactive');

      assert.strictEqual(mockView.tableRoles.length, 1);
      assert.strictEqual(mockView.tableRoles[0].name, 'ROLE_INACTIVO');
      assert.strictEqual(mockView.filterStats.displayed, 1);
    });

    it('Asignar rol a usuario (PUT /api/v1/users/{id}/role)', async () => {
      let assignCall = null;
      controller.fetchFn = async (url, opts) => {
        assignCall = { url, opts };
        return { ok: true, status: 200, json: async () => ({}) };
      };

      const result = await controller.assignRoleToUser(10, 2);

      assert.strictEqual(result.ok, true);
      assert.strictEqual(assignCall.url, '/api/v1/users/10/role');
      assert.strictEqual(assignCall.opts.method, 'PUT');
      assert.deepStrictEqual(JSON.parse(assignCall.opts.body), { roleId: 2 });
      assert.strictEqual(mockView.toasts[0].type, 'success');
    });

    it('Cierre de sesión: limpia sessionStorage y redirige a index.html', () => {
      controller.handleLogout();

      assert.strictEqual(sessionStorageStore['auth_token'], undefined);
      assert.strictEqual(sessionStorageStore['user_role'], undefined);
      assert.strictEqual(mockView.navigatedRoute, 'index.html');
    });
  });
});
