# AGENTS.md — Guía de Contexto para Agentes de IA (`ISO26-ISO2-3C2.05`)

Este documento define las reglas obligatorias y el contexto técnico del proyecto **Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica (SESCAM)** para cualquier asistente o agente de IA que trabaje en este repositorio (`D-016`: *Spec-Driven Development* y *Man-in-the-Loop*).

Antes de proponer cambios de arquitectura o implementar un caso de uso, consulta **`DECISIONS.md`** (registro oficial `D-001`..`D-043`) y las especificaciones de la Wiki del proyecto.

---

## 1. Principio Rector (*Man-in-the-Loop*, `D-016`)

- El equipo humano define requisitos, arquitectura, paquetes, contratos/interfaces y criterios de aceptación.
- La IA actúa como acelerador operativo: implementa contratos ya definidos, genera esqueletos y pruebas automatizadas, y propone refactorizaciones sin tomar decisiones arquitectónicas unilaterales ni introducir dependencias no aprobadas.
- Todo código asistido por IA debe ser revisado por el equipo humano y documentado en la sección **`## Uso de IA`** del Pull Request correspondiente.

---

## 2. Arquitectura y Estructura Multimódulo (`D-003`, `D-005`, `D-009`)

Proyecto Maven multimódulo (`radiodiagnostico`, Java 21):

- **`servidor/`**: Backend REST con **Spring Boot 3**, **Spring Security + JWT stateless** (`D-020`, `D-021`), JPA/Hibernate y base de datos **H2** (perfil `dev`).
- **`cliente-web/`**: Frontend web *responsive* (HTML5, CSS3, JavaScript ES6 Vanilla, arquitectura Multi-Página MPA, `D-023`, `D-024`) con tests en **`node --test`** + cobertura experimental.
- **`cliente-desktop/`**: Cliente de escritorio **Java Swing** siguiendo el patrón **Humble View** (`D-030`) y cliente HTTP desacoplado con inyección `Bearer` JWT (`D-032`).

---

## 3. Reglas y Convenciones Obligatorias

### Backend (`servidor/`)
- **Interfaces de servicio con prefijo `I`** (`D-025`, ej. `IAuthService`, `IRoleService`, `IPatientService`).
- **Segregación estricta de DTOs** (`D-028`): usar DTOs independientes de entrada (`*Request`) y salida (`*Response`); **nunca exponer entidades JPA** en los controladores REST.
- **Modelo base `User`** (`D-026`): las especializaciones de dominio (`Patient`, `Doctor`, etc.) heredan/se vinculan al modelo base.
- **SQL y palabras reservadas** (`D-027`): evitar nombres de columna reservados en SQL (ej. usar `permission_key`).
- **Seguridad y Calidad (`D-008`, `D-020`):**
  - Endpoints protegidos con validación **JWT** (`HMAC-SHA256`) y **RBAC** a nivel de método/controlador.
  - Contraseñas almacenadas con **BCrypt** con sal.
  - Paginación obligatoria en consultas de listados.

### Frontend Web (`cliente-web/`)
- **Cero CDNs externas** (`D-023`): todos los estilos, scripts, tipografías e iconos SVG deben alojarse localmente en `cliente-web/src/main/resources/static/`.
- **Estilos centralizados y DRY** (`D-029`): usar variables y componentes comunes en `theme.css`; diseño *responsive* (`360px` a `1920px`) sin desbordamiento horizontal.

### Cliente Desktop (`cliente-desktop/`)
- **Patrón Humble View** (`D-030`): mantener la lógica de presentación y validación fuera de los componentes Swing puros (vistas pasivas excluidas de JaCoCo según `D-033`).
- **Homogeneidad visual** (`D-031`): respetar la paleta cromática y criterios visuales compartidos con `cliente-web`.
- **Configuración en fichero de usuario** (`D-034`): no hardcodear rutas o credenciales locales en el código fuente.

---

## 4. Flujo de Trabajo, Git Flow y Versionado (`D-015`, `D-039`)

- **Ramas:**
  - `main`: solo código de producción/releases etiquetadas (`vX.Y.Z-...`). Prohibido hacer commits directos.
  - `develop`: rama de integración continua.
  - `feature/CU-XX-YY-<modulo>`: ramas de desarrollo por caso de uso y módulo (o por los 3 módulos si un miembro asume el CU completo según `D-039`), integradas en `develop` vía **Pull Request** con `Closes #<issue>` y revisión obligatoria de otro miembro.
  - `release/vX.Y.Z-...`: ramas de estabilización desde `develop` hacia `main`.
- **SemVer selectivo:** al cerrar un módulo de un CU en `develop`, incrementar su versión `-SNAPSHOT` en su `<modulo>/pom.xml` (si es `servidor`, mantener alineada la versión de `cliente-web` en el perfil `web`).
- **Commits:** mensajes descriptivos en español o Conventional Commits claros; verificar siempre `git config user.name` y `git config user.email` (`@alu.uclm.es`).

---

## 5. Validación y Puertas de Calidad (*Quality Gates*, `D-004`)

Antes de abrir o aprobar cualquier Pull Request, debe pasar en verde desde la raíz del repositorio:

```bash
mvn clean verify
```

Este comando valida:
1. Compilación limpia de los 4 módulos (`radiodiagnostico`, `servidor`, `cliente-desktop`, `cliente-web`).
2. 100 % de tests en verde (JUnit 5 / MockMvc en Java + `node --test` en `cliente-web`).
3. **Cobertura mínima ≥ 80 %** (JaCoCo en Java y `--experimental-test-coverage` en `cliente-web`), incluyendo pruebas negativas de seguridad (`401`/`403`) en endpoints protegidos.
