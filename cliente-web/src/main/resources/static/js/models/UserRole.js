/**
 * UserRole definition and module catalog for cliente-web.
 * 1:1 parity with cliente-desktop's UserRole.java (CU-COM-01).
 */
export const UserRole = {
  PATIENT: {
    key: 'PATIENT',
    displayName: 'Paciente',
    description: 'Acceda a sus citas, al historial de pruebas y a los informes disponibles.',
    modules: [
      {
        id: 'mis-citas',
        icon: 'calendar_month',
        title: 'Mis citas',
        description: 'Consulte, confirme o solicite el cambio de sus citas programadas.'
      },
      {
        id: 'historial-pruebas',
        icon: 'radiology',
        title: 'Historial de pruebas',
        description: 'Revise las pruebas diagnósticas realizadas y sus resultados.'
      },
      {
        id: 'notificaciones',
        icon: 'notifications',
        title: 'Notificaciones',
        description: 'Reciba recordatorios de citas, preparación e informes.'
      },
      {
        id: 'incidencias-encuestas',
        icon: 'rate_review',
        title: 'Incidencias y encuestas',
        description: 'Comunique incidencias y valore la atención recibida.'
      }
    ]
  },
  DOCTOR: {
    key: 'DOCTOR',
    displayName: 'Médico',
    description: 'Gestione prescripciones, seguimientos periódicos e informes clínicos.',
    modules: [
      {
        id: 'prescripcion-pruebas',
        icon: 'edit_document',
        title: 'Prescripción de pruebas',
        description: 'Solicite pruebas con indicación clínica y prioridad.',
        route: 'prescription-create.html'
      },
      {
        id: 'realizacion-pruebas',
        icon: 'task_alt',
        title: 'Realización de pruebas',
        description: 'Registre la ejecución técnica de pruebas citadas e incidencias.',
        route: 'study-execution.html'
      },
      {
        id: 'seguimiento-periodico',
        icon: 'update',
        title: 'Seguimiento periódico',
        description: 'Programe revisiones y controles de sus pacientes.'
      },
      {
        id: 'informes-clinicos',
        icon: 'description',
        title: 'Informes clínicos',
        description: 'Cree y consulte informes vinculados a estudios DICOM.',
        route: 'imaging-viewer.html'
      },
      {
        id: 'estadisticas',
        icon: 'bar_chart',
        title: 'Estadísticas',
        description: 'Analice tiempos de espera y uso de recursos.'
      }
    ]
  },
  ADMISSION: {
    key: 'ADMISSION',
    displayName: 'Admisión',
    description: 'Administre pacientes, citas, agendas de salas y listas de espera.',
    modules: [
      {
        id: 'maestro-pacientes',
        icon: 'people',
        title: 'Maestro de pacientes',
        description: 'Realice altas, modificaciones y bajas de pacientes.',
        route: 'patients.html'
      },
      {
        id: 'gestion-citas',
        icon: 'calendar_today',
        title: 'Gestión de citas',
        description: 'Asigne, reprograme y cancele citas solicitadas.',
        route: 'appointment-assign.html'
      },
      {
        id: 'agendas-salas',
        icon: 'meeting_room',
        title: 'Agendas y salas',
        description: 'Gestione agendas diarias, salas y equipos técnicos.'
      },
      {
        id: 'listas-espera',
        icon: 'pending_actions',
        title: 'Listas de espera',
        description: 'Optimice prioridades y huecos de agenda.'
      }
    ]
  },
  ADMIN: {
    key: 'ADMIN',
    displayName: 'Administrador',
    description: 'Configure el sistema, los roles, la auditoría y las integraciones.',
    modules: [
      {
        id: 'configuracion',
        icon: 'tune',
        title: 'Configuración',
        description: 'Defina protocolos, horarios y prioridades del servicio.'
      },
      {
        id: 'tipos-prueba',
        icon: 'science',
        title: 'Tipos de prueba',
        description: 'Gestione el catálogo de tipos de prueba y sus modalidades.',
        route: 'procedures.html'
      },
      {
        id: 'gestion-citas',
        icon: 'calendar_today',
        title: 'Gestión de citas',
        description: 'Asigne citas para prescripciones pendientes de programación.',
        route: 'appointment-assign.html'
      },
      {
        id: 'roles-permisos',
        icon: 'admin_panel_settings',
        title: 'Roles y permisos',
        description: 'Administre identidades y control de acceso.',
        route: 'roles.html'
      },
      {
        id: 'auditoria',
        icon: 'security',
        title: 'Auditoría',
        description: 'Consulte accesos y actividad sobre datos clínicos protegidos.'
      },
      {
        id: 'integraciones-metricas',
        icon: 'hub',
        title: 'Integraciones y métricas',
        description: 'Supervise SSO, HCE, RIS/PACS y métricas globales.'
      }
    ]
  },
  UNKNOWN: {
    key: 'UNKNOWN',
    displayName: 'Rol desconocido',
    description: 'El servidor devolvió un rol que esta versión del cliente no reconoce.',
    modules: [
      {
        id: 'modulos-no-disponibles',
        icon: 'help_outline',
        title: 'Módulos no disponibles',
        description: 'Contacte con el administrador del sistema.'
      }
    ]
  },

  /**
   * Resolves a UserRole object from a raw role string.
   * Tolerant to case and accent variations matching UserRole.java.
   * @param {string|null|undefined} roleString
   * @returns {typeof UserRole.PATIENT}
   */
  from(roleString) {
    if (!roleString) return this.UNKNOWN;
    const normalized = String(roleString).trim().toUpperCase();
    switch (normalized) {
      case 'PATIENT':
      case 'PACIENTE':
        return this.PATIENT;
      case 'DOCTOR':
      case 'MEDICO':
      case 'MÉDICO':
        return this.DOCTOR;
      case 'ADMISSION':
      case 'ADMISION':
      case 'ADMISIÓN':
        return this.ADMISSION;
      case 'ADMIN':
      case 'ADMINISTRATOR':
      case 'ADMINISTRADOR':
        return this.ADMIN;
      default:
        return this.UNKNOWN;
    }
  }
};

/**
 * Parses JWT and formats the expiration claim (exp) into dd/MM/yyyy HH:mm format.
 * Matches EXPIRATION_FORMATTER in MainFrame.java.
 * @param {string} token
 * @returns {string} Formatted date or 'No especificada'
 */
export function formatExpiration(token) {
  if (!token || typeof token !== 'string') return 'No especificada';
  try {
    const parts = token.split('.');
    if (parts.length < 2) return 'No especificada';
    const base64Url = parts[1];
    const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );
    const payload = JSON.parse(jsonPayload);
    if (!payload.exp) return 'No especificada';

    const date = new Date(payload.exp * 1000);
    const day = String(date.getDate()).padStart(2, '0');
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const year = date.getFullYear();
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');
    return `${day}/${month}/${year} ${hours}:${minutes}`;
  } catch {
    return 'No especificada';
  }
}
