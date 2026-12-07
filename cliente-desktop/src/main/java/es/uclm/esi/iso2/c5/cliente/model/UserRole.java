package es.uclm.esi.iso2.c5.cliente.model;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Roles RBAC devueltos por el servidor en el claim {@code role} del JWT.
 *
 * Los módulos mostrados en la vista principal dependen del rol, tal y como
 * exige CU-COM-01. Se incluye un valor {@link #UNKNOWN} para tolerar versiones
 * futuras del servidor sin romper el cliente.
 */
public enum UserRole {

    PATIENT("Paciente", "Acceda a sus citas, al historial de pruebas y a los informes disponibles.",
            new Module("Mis citas", "Consulte, confirme o solicite el cambio de sus citas programadas."),
            new Module("Historial de pruebas", "Revise las pruebas diagnósticas realizadas y sus resultados."),
            new Module("Notificaciones", "Reciba recordatorios de citas, preparación e informes."),
            new Module("Incidencias y encuestas", "Comunique incidencias y valore la atención recibida.")),
    DOCTOR("Médico", "Gestione prescripciones, seguimientos periódicos e informes clínicos.",
            new Module("Prescripción de pruebas", "Solicite pruebas con indicación clínica y prioridad."),
            new Module("Realización de pruebas", "Registre la ejecución técnica de pruebas citadas e incidencias."),
            new Module("Tipos de prueba", "Consulte el catálogo de tipos de prueba y sus modalidades."),
            new Module("Seguimiento periódico", "Programe revisiones y controles de sus pacientes."),
            new Module("Informes clínicos", "Cree y consulte informes vinculados a estudios DICOM."),
            new Module("Estadísticas", "Analice tiempos de espera y uso de recursos.")),
    ADMISSION("Admisión", "Administre pacientes, citas, agendas de salas y listas de espera.",
            new Module("Maestro de pacientes", "Realice altas, modificaciones y bajas de pacientes."),
            new Module("Tipos de prueba", "Consulte el catálogo de tipos de prueba y sus modalidades."),
            new Module("Gestión de citas", "Asigne, reprograme y cancele citas solicitadas."),
            new Module("Agendas y salas", "Gestione agendas diarias, salas y equipos técnicos."),
            new Module("Listas de espera", "Optimice prioridades y huecos de agenda.")),
    ADMIN("Administrador", "Configure el sistema, los roles, la auditoría y las integraciones.",
            new Module("Configuración", "Defina protocolos, horarios y prioridades del servicio."),
            new Module("Tipos de prueba", "Gestione el catálogo de tipos de prueba y sus modalidades."),
            new Module("Gestión de citas", "Asigne citas para prescripciones pendientes de programación."),
            new Module("Roles y permisos", "Administre identidades y control de acceso."),
            new Module("Auditoría", "Consulte accesos y actividad sobre datos clínicos protegidos."),
            new Module("Integraciones y métricas", "Supervise SSO, HCE, RIS/PACS y métricas globales.")),
    UNKNOWN("Rol desconocido", "El servidor devolvió un rol que esta versión del cliente no reconoce.",
            new Module("Módulos no disponibles", "Contacte con el administrador del sistema."));

    private final String displayName;
    private final String description;
    private final List<Module> modules;

    UserRole(String displayName, String description, Module... modules) {
        this.displayName = displayName;
        this.description = description;
        this.modules = List.of(modules);
    }

    public static UserRole from(String value) {
        UserRole role;

        if (value == null) {
            role = UNKNOWN;
        } else {
            role = switch (value.trim().toUpperCase(Locale.ROOT)) {
                case "PATIENT", "PACIENTE" -> PATIENT;
                case "DOCTOR", "MEDICO", "MÉDICO" -> DOCTOR;
                case "ADMISSION", "ADMISION", "ADMISIÓN" -> ADMISSION;
                case "ADMIN", "ADMINISTRATOR", "ADMINISTRADOR" -> ADMIN;
                default -> UNKNOWN;
            };
        }

        return role;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    /**
     * Módulos funcionales que se habilitarán en las siguientes iteraciones.
     * Cada rol encapsula su propio conjunto de módulos de navegación.
     */
    public List<Module> modules() {
        return modules;
    }

    /**
     * Tarjeta funcional mostrada en la vista principal.
     */
    public record Module(String title, String description) {
        public Module {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(description, "description");
        }
    }

    /**
     * Utilidad de presentación: instante legible o texto alternativo.
     */
    public static String formatInstant(Instant instant) {
        return instant == null ? "No especificada" : instant.toString();
    }
}
