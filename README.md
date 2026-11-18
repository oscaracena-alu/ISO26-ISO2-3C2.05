# Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica (SESCAM)

**Asignatura:** Ingeniería del Software II<br>
**Curso Académico:** 2026/2027<br>
**Titulación:** Grado en Ingeniería Informática (UCLM)<br>
**Grupo de Prácticas:** 3C2.05<br>

---

## 1. Descripción del Proyecto

El proyecto consiste en el desarrollo de un **Sistema Integral de Gestión de Radiodiagnóstico e Imagen Médica** para el Servicio de Salud de Castilla-La Mancha (**SESCAM**). Su propósito principal es gestionar de forma centralizada y eficiente el ciclo de vida completo de las pruebas diagnósticas e imagen médica, optimizando las agendas de trabajo, los recursos técnicos (salas y equipos) y la atención a los pacientes.

### Objetivos Principales
- **Automatización de procesos asistenciales clave**: Solicitud/prescripción de pruebas, citación inteligente, ejecución técnica, generación de informes radiológicos y seguimiento clínico.
- **Interoperabilidad sanitaria**: Integración progresiva con la infraestructura hospitalaria corporativa:
  - Sistema de Inicio de Sesión Único (**SSO**).
  - Historia Clínica Electrónica (**HCE**).
  - Sistema de gestión de pacientes y admisión.
  - Plataformas de imagen médica (**RIS/PACS**) mediante estándares sanitarios interoperables (**DICOM**, **HL7**, **FHIR**).
- **Acceso multiplataforma**: Arquitectura cliente-servidor accesible vía web y aplicaciones móviles, incorporando visor de imagen compatible con el estándar DICOM.

---

## 2. Tipos de Usuarios y Funcionalidades

El sistema da servicio a cuatro perfiles de usuario diferenciados:

1. **Pacientes:**
   - Consulta y gestión de citas (confirmación, solicitud de reprogramación o cancelación).
   - Recepción de notificaciones y recordatorios (instrucciones de preparación previa, disponibilidad de informes).
   - Historial de pruebas diagnósticas realizadas y acceso a información de seguimiento periódico.
   - Canal de incidencias y encuestas de satisfacción.

2. **Médicos (Prescriptores y Radiólogos):**
   - Prescripción de pruebas diagnósticas con indicación clínica, justificación y prioridad (*ordinario*, *preferente*, *urgente*).
   - Programación de seguimiento periódico (revisiones oncológicas, control de nódulos, programas de cribado) con generación automática de necesidades de citación.
   - Consulta del estado de solicitudes y agendas de realización.
   - Elaboración y consulta de informes clínicos vinculados a los estudios DICOM.
   - Registro de ejecución e incidencias, además de métricas de uso y tiempos de respuesta.

3. **Personal de Admisión / Administrativo:**
   - Gestión del maestro de pacientes (altas, modificaciones y bajas).
   - Asignación, reprogramación y balanceo de citas solicitadas por facultativos.
   - Gestión de agendas diarias de especialistas y salas/equipos técnicos.
   - Gestión de listas de espera y optimización de huecos de agenda.
   - Generación de reportes operativos (ocupación, tiempos de espera, cancelaciones).

4. **Administradores del Sistema:**
   - Configuración global (catálogo de tipos de prueba, protocolos, prioridades, horarios).
   - Gestión de identidades, roles y permisos de acceso.
   - Auditoría de actividad y accesos a datos clínicos protegidos (cumplimiento normativo y RGPD).
   - Monitorización de integraciones con sistemas hospitalarios y generación de métricas globales de rendimiento.

---

## 3. Catálogo de Pruebas Diagnósticas

El sistema modela una colección parametrizable de modalidades radiológicas con requerimientos específicos de preparación, consentimiento informado, uso de contraste, salas y tiempos estimados:
- **Radiografía convencional (Rx):** Tórax, extremidades, columna, abdomen.
- **Ecografía (US):** Abdominal, obstétrica, Doppler, partes blandas.
- **Mamografía y tomosíntesis:** Programas de cribado poblacional y diagnóstico.
- **Tomografía Computarizada (TAC):** Craneal, torácica, abdominal, angio-TC.
- **Resonancia Magnética (RM):** Cerebral, de columna, articular, cardíaca.

---

## 4. Metodología de Desarrollo: Proceso Unificado de Desarrollo (PUD)

El desarrollo del proyecto se rige formalmente bajo el **Proceso Unificado de Desarrollo (PUD)**, fundamentado en tres pilares:

1. **Dirigido por Casos de Uso:**
   - Los requisitos funcionales se mapean de manera estructurada a casos de uso (**1 RF : 1 CDU**).
   - El comportamiento del sistema se modela y valida a partir de las necesidades directas de los actores.

2. **Centrado en la Arquitectura:**
   - La arquitectura establece las directrices y contratos que guían la evolución del software, evitando el desvío técnico.
   - Se prioriza la **Programación Orientada a Interfaces** frente a la programación orientada a clases concretas, asegurando un bajo acoplamiento y alta cohesión (principios **SOLID** y patrón **MVC / Arquitectura Multicapa**).

3. **Iterativo e Incremental:**
   - El proyecto se descompone en iteraciones sucesivas (**1 CDU : 1 Iteración** como unidad de avance planificada):
     - **Iteración 0 (Fase de Inicio):** Concepción, análisis de requisitos, modelado de arquitectura base, planificación de costes y riesgos, y configuración del entorno de trabajo.
     - **Iteraciones Intermedias (Fases de Elaboración y Construcción):** Desarrollo progresivo y paquetizado de componentes funcionales con sus respectivas pruebas unitarias y de integración.
     - **Iteración N (Fase de Transición):** Integración completa de componentes, pruebas del sistema, empaquetado, despliegue y elaboración de documentación final.

---

## 5. Rol de la Inteligencia Artificial: Enfoque *Human-in-the-Loop* (AI4SE)

El equipo aplica técnicas de **Inteligencia Artificial para la Ingeniería de Software (AI4SE)** bajo una estricta supervisión humana (*Spec-Driven Development*), descartando prácticas no controladas (*vibe coding*):

- **El Ingeniero Software (Humano):**
  - Es el responsable último del producto, requisitos y decisiones.
  - Define requisitos, prioriza casos de uso, planifica iteraciones y costes.
  - Diseña la arquitectura, establece los paquetes y **diseña los contratos e interfaces**.
  - Audita el código generado, supervisa la calidad e inspecciona los resultados.

- **La Inteligencia Artificial (Herramienta de Asistencia):**
  - **Implementa los contratos** previamente establecidos por el ingeniero.
  - Genera esqueletos de código, implementa pruebas unitarias asociadas y propone refactorizaciones.
  - Se restringe mediante reglas y directrices contextuales explícitas para evitar alucinaciones y decisiones arquitectónicas no deseadas.

---

## 6. Estructura del Repositorio y Arquitectura

El repositorio está estructurado siguiendo un desacoplamiento claro entre servicios y clientes:

```text
ISO26-ISO2-3C2.05/
├── servidor/           # Backend del sistema (módulos Maven en Java)
├── cliente-web/        # Interfaz de usuario para entorno web y visor DICOM
├── cliente-desktop/    # Cliente de escritorio Java Swing para estaciones clínicas
├── .github/            # Plantillas de issues, workflows y configuración CI/CD
├── DECISIONS.md        # Registro formal de decisiones de diseño y arquitectura
└── README.md           # Descripción general y guía del proyecto
```

- **Backend Multimódulo:** El desarrollo del servidor se concibe como un proyecto Maven multimódulo, tratando los componentes de cada iteración de manera modular e independiente, comunicados a través de interfaces bien definidas.

---

## 7. Gestión de Configuración y Trabajo Colaborativo

- **Estrategia de Ramificación:** Implementación estricta de **Git Flow**. Quedan prohibidos los commits directos sobre la rama `main`. Toda incorporación de código se realiza mediante ramas `feature/*` y se integra mediante **Pull Requests** revisadas.
- **Control de Versiones:** Aplicación de **Semantic Versioning** ([SemVer](https://semver.org/)) (`MAJOR.MINOR.PATCH`) para el etiquetado y evolución de cada componente y entrega.
- **Trazabilidad y Gestión de Tareas:**
  - Uso de **GitHub Projects** con un tablero Kanban simplificado.
  - Creación rigurosa de **GitHub Issues** vinculados a decisiones de equipo, documentando: objetivos y disciplinas RADIT, interfaces/contratos implicados, criterios de aceptación (*Definition of Done*) y estimación horaria.
- **Registro de Decisiones ([DECISIONS.md](DECISIONS.md)):** Documento vivo donde se registra el contexto, alternativas evaluadas, justificación y consecuencias de cada decisión técnica o de gestión tomada por el equipo.
- **Wiki del Repositorio:** Constituye la guía central de lectura y auditoría del proyecto. Centraliza las actas de reuniones semanales, especificaciones detalladas de casos de uso, diagramas UML (Visual Paradigm / PlantUML), imputación de horas y la sección de autoevaluación del equipo.

---

## 8. Calidad del Software (ISO 25010)

El proyecto adopta un enfoque de **calidad por diseño** (*Quality by Design*), evaluando tanto requisitos funcionales como no funcionales basados en la norma **ISO 25010** (seguridad y privacidad de datos de salud, fiabilidad, mantenibilidad, rendimiento y compatibilidad con estándares clínicos).

---

## 9. Guía de Ejecución y Pruebas

### 9.1. Requisitos Previos

- **Java Development Kit (JDK):** Versión 21 o superior.
- **Apache Maven:** Versión 3.9+ instalada y configurada en el `PATH`.
- **Node.js:** Versión 18+ (requerido para ejecutar los tests de JavaScript con `node --test` en `cliente-web`).

---

### 9.2. Compilación y Construcción del Proyecto

Para compilar todos los módulos del proyecto desde la raíz:

```bash
mvn clean compile
```

Para empaquetar y generar los artefactos (`.jar`) de todos los módulos:

```bash
mvn clean package
```

---

### 9.3. Ejecución del Servidor Backend

El backend Spring Boot gestiona la lógica de negocio, la base de datos H2 embebida y expone la API REST bajo `/api/v1/...`. También se incluye una fixture con datos de prueba para el desarrollo.

- **Modo desarrollo estándar:**
  ```bash
  mvn -pl servidor spring-boot:run -Dspring-boot.run.profiles=dev
  ```

- **Modo integrado con el cliente web (Perfil `web` - D-022):**
  Sirve conjuntamente la API REST y la aplicación web responsive bajo `http://localhost:8080/`:
  ```bash
  mvn -pl servidor -am spring-boot:run -Pweb -Dspring-boot.run.profiles=dev
  ```

---

### 9.4. Ejecución del Cliente Web

- **Opción A (Recomendada - Servido desde Spring Boot, D-022):**
  1. Iniciar el servidor con el perfil web:
     ```bash
     mvn -pl servidor spring-boot:run -Pweb
     ```
  2. Acceder desde cualquier navegador web a:
     ```text
     http://localhost:8080/
     ```

- **Opción B (Servidor estático local para desarrollo frontend):**
  Al estar implementado con HTML5, CSS3 y JavaScript ES6 nativo:
  - Servidor HTTP ligero con Python:
    ```bash
    python3 -m http.server 3000 --directory cliente-web/src/main/resources/static
    ```
    Y acceder a `http://localhost:3000/`.

---

### 9.5. Ejecución del Cliente Desktop (Java Swing)

- **Ejecución directa en desarrollo con Maven:**
  ```bash
  mvn -pl cliente-desktop exec:java
  ```

- **Ejecución mediante JAR ejecutable (Shade Fat-JAR):**
  ```bash
  # 1. Empaquetar el cliente desktop
  mvn -pl cliente-desktop package

  # 2. Ejecutar el archivo JAR generado
  java -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar
  ```

---

### 9.6. Ejecución de Pruebas Automatizadas

- **Ejecutar todas las pruebas de todos los módulos (Servidor, Desktop y Web):**
  ```bash
  mvn clean test
  ```
  *(o `mvn verify` para ejecutar el ciclo de pruebas y validaciones completo)*

- **Ejecución modular de pruebas:**
  - **Solo Servidor (Spring Boot Test, JUnit 5, MockMvc):**
    ```bash
    mvn -pl servidor test
    ```
  - **Solo Cliente Desktop (JUnit 5):**
    ```bash
    mvn -pl cliente-desktop test
    ```
  - **Solo Cliente Web (Node.js Test Runner):**
    ```bash
    mvn -pl cliente-web test
    ```
    *(o directamente desde terminal: `node --test cliente-web/src/test/js/*.test.js`)*

---

### 9.7. Informes de Cobertura y Métricas (JaCoCo)

El proyecto cuenta con **JaCoCo** configurado en el ciclo de construcción Maven para medir la cobertura de código.

- **Generar los informes de cobertura tras los tests:**
  ```bash
  mvn clean test
  ```
  *(o específicamente `mvn jacoco:report`)*

- **Generar el sitio completo de informes Maven (Surefire + JaCoCo):**
  ```bash
  mvn clean install site site:stage
  ```

- **Ubicación de los informes generados (abrir en navegador web):**
  - **Servidor:** `servidor/target/site/jacoco/index.html`
  - **Cliente Desktop:** `cliente-desktop/target/site/jacoco/index.html`
  - **Sitio global / Agregado:** `target/site/index.html`
  - **Reportes XML/TXT de Surefire:** `servidor/target/surefire-reports/` y `cliente-desktop/target/surefire-reports/`