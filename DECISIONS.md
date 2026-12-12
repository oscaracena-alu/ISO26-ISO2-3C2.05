# Sobre este documento

El **objetivo** de cada entrada en este documento es **justificar** nuestras decisiones. Se incluyen decisiones de requisitos, análisis, diseño y arquitectura, suposiciones, cambios en el plan, herramientas y modelos de IA. También sirve para **dar contexto al agente** de IA, lo que nos permite mantener el control sobre las decisiones de la arquitectura. Además, permite a otros miembros del equipo (o externos) **entender el porqué** de estas decisiones.

**No** se deben incluir detalles de código. Se ha de crear una entrada por cada decisión tomada, enlazada al acta de la reunión en la que se tomó.

Seguimos esta plantilla para cada decisión:

> **IMPORTANTE**: ¡Recuerda actualizar el enlace al Acta (cambiar Acta-NN por el número de acta)!

```md
## D-001 · Breve descripción de la decisión

**Fecha:** DD/MM/AA · **It.** X · **Acta** [NN - DD/MM/AA](../../wiki/Acta-NN)

**Contexto**:

**Decisión**:

**Alternativas**:

**Motivo**:

**Consecuencias**:

```


# Índice de decisiones

| | | | | | | | |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| [D-001](#d-001--inicio-del-proyecto-redacción-de-requisitos-y-casos-de-uso "Inicio del proyecto: Redacción de requisitos y casos de uso") | [D-002](#d-002--elección-de-java-como-lenguaje-de-programación-principal "Elección de Java como lenguaje de programación principal") | [D-003](#d-003--estructura-maven-multimódulo "Estructura Maven multimódulo") | [D-004](#d-004--uso-de-workflow-para-integración-continua-ci "Uso de Workflow para integración continua (CI)") | [D-005](#d-005--definición-de-arquitectura-base "Definición de arquitectura base") | [D-006](#d-006--mantenimiento-de-autenticación-local "Mantenimiento de autenticación local") | [D-007](#d-007--uso-de-ia "Uso de IA") | [D-008](#d-008--selección-de-subcaracterísticas-de-calidad-isoiec-25010 "Selección de subcaracterísticas de calidad (ISO/IEC 25010)") |
| [D-009](#d-009--arquitectura-de-clientes-frontend-desktop-y-web-responsive-y-cobertura-móvil "Arquitectura de clientes frontend (Desktop y Web responsive) y cobertura móvil") | [D-010](#d-010--regla-de-correspondencia-unívoca-111-1-rf--1-cu--1-iteración "Regla de correspondencia unívoca 1:1:1 (1 RF : 1 CU : 1 Iteración)") | [D-011](#d-011--estructura-del-equipo-en-3-subequipos-y-ejecución-en-15-rondas-en-paralelo "Estructura del equipo en 3 subequipos y ejecución en 15 rondas en paralelo") | [D-012](#d-012--definición-de-la-línea-base-de-la-arquitectura-fase-de-elaboración "Definición de la Línea Base de la Arquitectura (Fase de Elaboración)") | [D-013](#d-013--desacoplamiento-de-dependencias-en-ronda-1-mediante-contratos-e-interfaces-simuladas-mocks "Desacoplamiento de dependencias en Ronda 1 mediante contratos e interfaces simuladas (mocks)") | [D-014](#d-014--criterio-de-prioridad-numérica-1-a-10-y-regla-determinista-de-desempate "Criterio de prioridad numérica (1 a 10) y regla determinista de desempate") | [D-015](#d-015--estrategia-de-ramificación-git-flow-y-versionado-semántico-semver-20 "Estrategia de ramificación Git Flow y Versionado Semántico (SemVer 2.0)") | [D-016](#d-016--adopción-del-enfoque-spec-driven-development-con-ia-man-in-the-loop "Adopción del enfoque Spec-Driven Development con IA (Man-in-the-Loop)") |
| [D-017](#d-017--presupuesto-formal-incluyendo-costes-de-inferencia-de-tokens-de-ia "Presupuesto formal incluyendo costes de inferencia de tokens de IA") | [D-018](#d-018--evaluación-de-dos-escenarios-temporales-de-cronograma-40-hsem-vs-10-hsem "Evaluación de dos escenarios temporales de cronograma (40 h/sem vs. 10 h/sem)") | [D-019](#d-019--inicio-oficial-del-desarrollo-del-sistema "Inicio oficial del desarrollo del sistema") | [D-020](#d-020-uso-de-tokens-jwt-sin-estado-stateless-para-autenticación-cliente-servidor "Uso de tokens JWT sin estado (stateless) para autenticación cliente-servidor") | [D-021](#d-021--elección-de-spring-boot-3-como-framework-backend-y-base-de-datos-relacional-h2 "Elección de Spring Boot 3 como framework backend y base de datos relacional H2") | [D-022](#d-022--servicio-de-recursos-estáticos-de-cliente-web-mediante-spring-boot "Servicio de recursos estáticos de cliente-web mediante Spring Boot") | [D-023](#d-023--stack-tecnológico-frontend-ligero-html5-css3-js-vanilla-con-recursos-estáticos-locales "Stack tecnológico frontend ligero (HTML5, CSS3, JS Vanilla) con recursos estáticos locales") | [D-024](#d-024--arquitectura-multi-página-mpa-desacoplada-para-vistas-en-cliente-web "Arquitectura Multi-Página (MPA) desacoplada para vistas en cliente-web") |
| [D-025](#d-025--estandarización-del-prefijo-i-para-interfaces-de-servicio-iroleservice-iauthservice "Estandarización del prefijo 'I' para interfaces de servicio (IRoleService, IAuthService)") | [D-026](#d-026--adopción-del-modelo-base-user-para-especializaciones-de-dominio-patient-doctor-etc "Adopción del modelo base User para especializaciones de dominio (Patient, Doctor, etc.)") | [D-027](#d-027--nomenclatura-de-columnas-para-palabras-reservadas-de-sql-permission_key "Nomenclatura de columnas para palabras reservadas de SQL (permission_key)") | [D-028](#d-028--segregación-estricta-de-dtos-de-entrada-y-salida-request-vs-response-para-rbac "Segregación estricta de DTOs de Entrada y Salida (Request vs Response) para RBAC") | [D-029](#d-029--unificación-de-estilos-themecss-y-principio-dry-en-vistas-web "Unificación de estilos (theme.css) y principio DRY en vistas web") | [D-030](#d-030--patrón-humble-view-para-componentes-swing-en-cliente-de-escritorio "Patrón Humble View para componentes Swing en cliente de escritorio") | [D-031](#d-031--homogeneidad-visual-y-principio-dry-entre-cliente-web-y-desktop "Homogeneidad visual y principio DRY entre cliente web y desktop") | [D-032](#d-032--cliente-http-desacoplado-con-inyección-bearer-jwt-para-rbac "Cliente HTTP desacoplado con inyección Bearer JWT para RBAC") |
| [D-033](#d-033--exclusión-en-jacoco-de-clases-de-interfaz-gráfica-pasiva-swing "Exclusión en JaCoCo de clases de interfaz gráfica pasiva Swing") | [D-034](#d-034--configuración-del-cliente-desktop-en-fichero-de-usuario "Configuración del cliente desktop en fichero de usuario") | [D-035](#d-035--baja-del-tipo-de-prueba-mediante-actualización-de-su-estado-200 "Baja del tipo de prueba mediante actualización de su estado (200)") | [D-036](#d-036--unicidad-de-la-combinación-denominación--modalidad-409 "Unicidad de la combinación denominación + modalidad (409)") | [D-037](#d-037--filtrado-del-catálogo-búsqueda-en-servidor-y-refinado-en-cliente "Filtrado del catálogo: búsqueda en servidor y refinado en cliente") | [D-038](#d-038--modalidad-como-texto-libre-con-sugerencias-del-catálogo "Modalidad como texto libre con sugerencias del catálogo") | [D-039](#d-039--cada-miembro-trabaja-en-los-3-componentes-de-un-cu "Cada miembro trabaja en los 3 componentes de un CU") | [D-040](#d-040--inclusión-del-campo-updatedat-en-la-entidad-patient "Inclusión del campo updatedAt en la entidad Patient") |
| [D-041](#d-041--emisión-de-una-release-intermedia-inmediata "Emisión de una release intermedia inmediata") | [D-042](#d-042--replanificación-global-del-proyecto "Replanificación global del proyecto") | [D-043](#d-043--inclusión-de-tabla-detallada-de-planificación-en-la-wiki "Inclusión de tabla detallada de planificación en la Wiki") | [D-044](#d-044--separación-de-executionstatus-con-incidencias-respecto-al-estado-completed-de-cita-y-prescripción "Separación de ExecutionStatus con incidencias respecto al estado COMPLETED de cita y prescripción") | [D-045](#d-045--integración-pacs-simulada-y-auditoría-de-accesos-en-la-consulta-dicom "Integración PACS simulada y auditoría de accesos en la consulta DICOM") | | | |

# Listado de decisiones

## D-001 · Inicio del proyecto: Redacción de requisitos y casos de uso

**Fecha:** 09/10/26 · **It.** 0 · **Acta** [01 - 09/10/26](../../wiki/Acta-01)

**Contexto**: Nos encontramos al inicio de la iteración 0 y buscamos plantear el enunciado de una forma que nos resulte útil para fases posteriores del proyecto como podrían ser estimar el esfuerzo necesario y su reparto así como determinar prioridades en las funcionalidades del sistema.

**Decisión**: Hemos repartido el enunciado original proveído por el cliente entre los miembros de nuestro grupo en partes equitativas para digerir y relatar en formato de requisitos que más tarde podamos pasar al formato de esquema de casos de uso.

**Alternativas**: Podríamos dejar que un agente de IA asistiese en esta tarea en vez de realizarla completamente por nosotros mismos pero hemos visto cierto valor en leer y entender el enunciado por nosotros mismos.

**Motivo**: Hemos decidido como grupo que este reparto de la tarea nos era beneficioso y eficiente.

**Consecuencias**: Iniciaremos el desarrollo de la lista de requisitos y del esquema de casos de uso tan pronto nos sea posible.


## D-002 · Elección de Java como lenguaje de programación principal
**Fecha:** 09/10/26 · **It.** 0 · **Acta** [01 - 09/10/26](../../wiki/Acta-01)

**Contexto**: Es necesario fijar el lenguaje base sobre el que se construirán los módulos del servidor y el cliente de escritorio.

**Decisión**: Utilizar Java como lenguaje de programación principal para el desarrollo del backend y el cliente de escritorio.

**Alternativas**: Python, C#/.NET, o JavaScript/TypeScript (Node.js).

**Motivo**: Java es el lenguaje en el que los 7 integrantes del equipo comparten mayor dominio y experiencia previa, minimizando la curva de aprendizaje y el riesgo técnico.

**Consecuencias**: Toda la infraestructura se apoya en el ecosistema Java (Maven, JUnit, Swing, APIs REST y librerías especializadas para protocolos médicos como DICOM).


## D-003 · Estructura Maven multimódulo
**Fecha:** 19/10/26 · **It.** 0 · **Fuera de acta** (reunión en clase) · **Issue:** #8

**Contexto**: hay dos aplicaciones, servidor y cliente, en un mismo repositorio.

**Decisión**: pom padre radiodiagnostico con dos módulos: servidor y cliente.

**Alternativas**: dos repositorios; un solo módulo.

**Motivo**: un mvn verify construye todo y las versiones se fijan una vez en el padre.

**Consecuencias**: cada módulo con su versión; al cambiar la del padre, actualizar <parent>


## D-004 · Uso de Workflow para integración continua (CI)
**Fecha:** 19/10/26 · **It.** 0 · **Fuera de acta** (reunión en clase) · **Issue:** #10

**Contexto**: hace falta utilizar integración continua para que cada pull request llegue a develop compilado y probado.

**Decisión**: automatizar el repositorio mediante un workflow descrito en un fichero YAML.

**Alternativas**: ejecutar scripts locales o hacer uso de Makefiles.

**Motivo**: sin integración continua se integra todo el último día y aparecen todos los errores juntos.

**Consecuencias**: cada miembro integra su trabajo en develop con frecuencia y cada integración se compila y se prueba automáticamente por lo que si algo falla se sabe muy rápido qué fue.


## D-005 · Definición de arquitectura base
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Necesitamos acotar la arquitectura para empezar con el primer caso de uso.

**Decisión**: Se acuerda emplear un Servidor Web/API REST en Java con base de datos centralizada y un Cliente de escritorio en Java Swing.

**Alternativas**: Buscar una implementación que sea compatible con todos los sistemas solicitados (Android/iOS/desktop/web)

**Motivo**: No tenemos recursos suficientes (de tiempo y materiales) para hacer un desarrollo completo para cada plataforma.

**Consecuencias**: El soporte para las plataformas móviles vendrá dado via web.


## D-006 · Mantenimiento de autenticación local
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Es necesario determinar cómo se van a autenticar los usuarios en el sistema.

**Decisión**: Se opta por la validación de usuario y contraseña sobre base de datos.

**Alternativas**: En los requisitos se menciona una integración con el SSO del sistema.

**Motivo**: No tenemos un sistema que integrar aún. Además, el soporte para SSO se puede implementar en una etapa posterior, dado que la autenticación estará desacoplada.

**Consecuencias**: Usuarios locales en la DB del sistema. Aún no hay soporte para SSO.


## D-007 · Uso de IA
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Tenemos poco tiempo para hacer el desarrollo, y necesitamos usar todas las herramientas que nos faciliten la tarea.

**Decisión**: Se acuerda utilizar la IA para agilizar la generación de código, focalizando el trabajo del equipo en las decisiones de diseño y el proceso PUD.

**Alternativas**: Implementación manual.

**Motivo**: La implementación manual requiere de una cantidad de tiempo que excede el límite impuesto en las restricciones del desarrollo.

**Consecuencias**: Usaremos una estrategia man-in-the-loop, tomando decisiones de diseño pero relegando cuestiones de implementación a los agentes.


## D-008 · Selección de subcaracterísticas de calidad (ISO/IEC 25010)
**Fecha:** 26/10/26 · **It.** 0 · **Acta** [03 - 26/10/26](../../wiki/Acta-03)

**Contexto**: Es necesario incorporar la gestión y aseguramiento de la calidad en el proyecto, acotando el estándar ISO/IEC 25010 a los aspectos más relevantes del sistema radiológico sin sobrecargar al equipo.

**Decisión**: Seleccionar tres características principales y sus subcaracterísticas críticas: Usabilidad (estética de interfaces), Rendimiento y Eficiencia (utilización de recursos) y Seguridad (autenticidad y confidencialidad).

**Alternativas**: Intentar evaluar la totalidad de características del modelo ISO 25010 sin priorización, o no formalizar requisitos no funcionales de calidad.

**Motivo**: Permite enfocar los esfuerzos de verificación y testing en las dimensiones con mayor impacto directo para el personal clínico y la protección de datos médicos sensibles.

**Consecuencias**: Se definirán métricas concretas y pruebas automatizadas orientadas a validar la estética visual, el consumo de memoria/red y la confidencialidad en las transferencias.


## D-009 · Arquitectura de clientes frontend (Desktop y Web responsive) y cobertura móvil
**Fecha:** 26/10/26 · **It.** 0 · **Acta** [03 - 26/10/26](../../wiki/Acta-03)

**Contexto**: El sistema requiere acceso tanto desde puestos clínicos hospitalarios fijos (médicos, radiólogos, personal administrativo) como desde terminales de pacientes y facultativos en movilidad (requisito no funcional de compatibilidad con Android e iOS). Desarrollar aplicaciones móviles nativas independientes junto a clientes de escritorio y web desbordaría los recursos y tiempos del equipo.

**Decisión**: Desarrollar dos aplicaciones cliente frontend conectadas a la misma API REST del servidor (`servidor/`):
1. **Cliente de Escritorio (`cliente-desktop/`):** Aplicación de escritorio orientada a estaciones de trabajo clínicas y de admisión hospitalaria.
2. **Cliente Web (`cliente-web/`):** Aplicación web con diseño responsivo (*responsive*), que satisface íntegramente el acceso desde navegadores web y dispositivos móviles (smartphones y tablets con Android e iOS).

**Alternativas**: Desarrollar aplicaciones móviles nativas adicionales para Android (Kotlin) e iOS (Swift), o implementar un único cliente unificado sin cliente de escritorio.

**Motivo**: Ofrece una experiencia óptima y especializada en los puestos hospitalarios fijos mediante el cliente de escritorio, garantizando a la vez la compatibilidad completa con dispositivos móviles (Android e iOS) a través del cliente web responsivo, optimizando los recursos del equipo.

**Consecuencias**: La interfaz deberá adaptarse a cualquier formato de pantalla y se comprobará su funcionamiento en navegadores de Android e iOS. El acceso requerirá conexión a internet y dependerá de las capacidades del navegador.

**Consecuencias**: El repositorio multimódulo Maven se estructura en tres componentes clave (`servidor/`, `cliente-desktop/` y `cliente-web/`). El flujo de ramas de características y sub-issues por caso de uso sigue este mismo esquema jerárquico (`feature/CUxx-servidor`, `feature/CUxx-cliente-desktop`, `feature/CUxx-cliente-web`).


## D-010 · Regla de correspondencia unívoca 1:1:1 (1 RF : 1 CU : 1 Iteración)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: Se requiere estructurar el ciclo de vida del Proceso Unificado de Desarrollo (PUD) y vincular las necesidades del cliente con el trabajo de desarrollo de forma rigurosa.

**Decisión**: Aplicar una regla estricta de mapeo 1:1:1, donde cada Requisito Funcional (RF) da lugar a un único Caso de Uso (CU) formal, y cada Caso de Uso se desarrolla íntegramente dentro de su propia iteración independiente cubriendo las cinco disciplinas RADIT.

**Alternativas**: Agrupar varios casos de uso en iteraciones o sprints temporales fijos (*timeboxing* tipo Scrum), o desglosar un requisito funcional en múltiples casos de uso dispersos.

**Motivo**: Proporciona una trazabilidad bidireccional absoluta entre las especificaciones del cliente y los incrementos de software, facilitando la gestión de ramas, issues y pruebas.

**Consecuencias**: El catálogo funcional queda exactamente delimitado en 45 casos de uso distribuidos en 45 iteraciones numeradas.


## D-011 · Estructura del equipo en 3 subequipos y ejecución en 15 rondas en paralelo
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: El equipo está formado por 7 ingenieros. Trabajar todos en el mismo caso de uso genera cuellos de botella e ineficiencias, mientras que trabajar individualmente en 7 ramas separadas dispersa la coordinación.

**Decisión**: Organizar a los miembros en 3 subequipos simultáneos (Subequipo 1: 2 personas, Subequipo 2: 2 personas, Subequipo 3: 3 personas) y agrupar las 45 iteraciones en 15 rondas de desarrollo paralelo, donde cada subequipo ejecuta un caso de uso independiente por ronda.

**Alternativas**: Desarrollo completamente secuencial de las 45 iteraciones por el equipo en pleno, o asignación individual de 7 tareas simultáneas.

**Motivo**: Promueve el trabajo colaborativo en parejas/tríos, permite la revisión cruzada de código mediante *Pull Requests* entre subequipos y optimiza el rendimiento global sin colisiones.

**Consecuencias**: El cronograma de calendario se compacta a 15 rondas efectivas, requiriendo una estricta coordinación basada en el grafo de dependencias de dominio.


## D-012 · Definición de la Línea Base de la Arquitectura (Fase de Elaboración)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: Antes de abordar la masa de funcionalidades del sistema, el PUD exige estabilizar la arquitectura ejecutable y mitigar los riesgos técnicos de mayor severidad.

**Decisión**: Seleccionar los 9 Casos de Uso más críticos (`CU-COM-01`, `CU-ADM-01`, `CU-SYS-02`, `CU-SYS-03`, `CU-ADM-10`, `CU-MED-01`, `CU-ADM-04`, `CU-MED-05`, `CU-MED-07`) para constituir la Línea Base de la Arquitectura durante la Fase de Elaboración (Rondas 1 a 3 / Iteraciones 01 a 09).

**Alternativas**: Seleccionar solo la autenticación y la base de datos básica sin tocar casos clínicos complejos; o construir la arquitectura horizontalmente por capas completas.

**Motivo**: Realizar una «rebanada vertical» (*vertical slice*) de extremo a extremo que valide desde la sesión y persistencia hasta la gestión de citas concurrentes y la integración con el protocolo médico PACS/DICOM.

**Consecuencias**: Al finalizar la Ronda 3 se dispone de un núcleo de software ejecutable y probado que elimina la incertidumbre arquitectural antes de iniciar la Fase de Construcción.


## D-013 · Desacoplamiento de dependencias en Ronda 1 mediante contratos e interfaces simuladas (*mocks*)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: `CU-COM-01` (Autenticación e inicio de sesión) es asignado al Subequipo 3 en la Ronda 1. Si los subequipos 1 (`CU-ADM-01`) y 2 (`CU-SYS-02`) esperan a que el middleware de autenticación esté finalizado, sufrirían bloqueos improductivos (*waste*).

**Decisión**: Permitir el desarrollo concurrente en la Ronda 1 mediante contratos de interfaz acordados previamente y el empleo de objetos simulados (*mocks*) y tokens prefijados.

**Alternativas**: Frenar a los subequipos 1 y 2 hasta que el Subequipo 3 entregue la autenticación; o concentrar a los 7 desarrolladores en la autenticación.

**Motivo**: Eliminar dependencias temporales artificiales en el arranque del proyecto y garantizar el avance paralelo inmediato de todos los integrantes.

**Consecuencias**: La integración y sustitución de los *mocks* por el middleware de autenticación real se lleva a cabo de forma controlada al cierre de la iteración en la rama principal.


## D-014 · Criterio de prioridad numérica (1 a 10) y regla determinista de desempate
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: A medida que avanzan las rondas, múltiples casos de uso quedan desbloqueados de forma concurrente en el grafo de dependencias de dominio.

**Decisión**: Asignar a cada caso de uso un valor de prioridad numérica del 1 al 10 (1-3: crítico/arquitectura, 4-5: flujo asistencial central, 6-7: agendas/mantenimiento, 8-9: auditoría/notificaciones, 10: extensiones/analítica). Se establece como regla determinista que el subequipo libre elija siempre el caso disponible con menor número de prioridad.

**Alternativas**: Asignación arbitraria por preferencia de cada subequipo o por orden de aparición en el documento de requisitos.

**Motivo**: Maximizar la entrega temprana de valor clínico y resolver cualquier conflicto de selección de tareas sin reuniones adicionales de desbloqueo.

**Consecuencias**: Secuenciación objetiva, reproducible y sin ambigüedades a lo largo de las 15 rondas de desarrollo.


## D-015 · Estrategia de ramificación Git Flow y Versionado Semántico (SemVer 2.0)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: La colaboración concurrente de 7 ingenieros en un repositorio multimódulo exige un flujo de trabajo disciplinado que prevenga conflictos y código inestable en las ramas de integración.

**Decisión**: Adoptar la metodología Git Flow con ramas principales estables (`master` para versiones de producción y `develop` para integración continua), ramas efímeras de características (`feature/CUxx-modulo`) por cada caso de uso y aplicación, ramas `release/` para estabilización de entregables y ramas `hotfix/` para parches urgentes. Las versiones se etiquetan siguiendo Semantic Versioning 2.0 (`v0.1.0-alpha` a `v1.0.0`).

**Alternativas**: Trunk-Based Development directo sobre la rama principal, o ramificación libre por desarrollador sin convenciones de nomenclatura.

**Motivo**: Garantizar el aislamiento de cada caso de uso durante las disciplinas RADIT, permitir la revisión obligatoria por pares vía *Pull Request* y vincular los incrementos con los *issues* de GitHub.

**Consecuencias**: Integración limpia y predecible, con trazabilidad completa de cada cambio y control de versiones automatizado en el POM padre.


## D-016 · Adopción del enfoque Spec-Driven Development con IA (*Man-in-the-Loop*)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: El uso no supervisado de asistentes de IA (*vibe coding*) introduce riesgos de alucinación, inconsistencias de dominio y código huérfano en un sistema de misión crítica sanitaria.

**Decisión**: Regir la asistencia de IA bajo el paradigma *Spec-Driven Development*: los ingenieros humanos formulan y aprueban rigurosamente las especificaciones, modelos conceptuales BCE y contratos de interfaz en Requisitos, Análisis y Diseño. La IA actúa exclusivamente como asistente acelerador para generar esqueletos de código y suites de pruebas unitarias verificadas contra dichas especificaciones.

**Alternativas**: Delegar el diseño conceptual en la IA, o prescindir totalmente de herramientas generativas.

**Motivo**: Mantener la gobernanza humana y la integridad de la arquitectura, reduciendo drásticamente el tiempo de codificación y pruebas sin comprometer la seguridad clínica.

**Consecuencias**: El código generado se somete siempre a revisión humana y pruebas automatizadas antes de cualquier fusión en la rama `develop`.


## D-017 · Presupuesto formal incluyendo costes de inferencia de tokens de IA
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: Calcular el coste financiero del software asistido por IA considerando únicamente la tarifa horaria humana ignora el gasto computacional real derivado del consumo de modelos de lenguaje.

**Decisión**: Integrar en el presupuesto una partida explícita de costes de inferencia, cuantificada a razón de 5.000 tokens por hora asistida con una tarifa de 2,00 € por millón de tokens (totalizando 6.144.500 tokens y 12,29 €).

**Alternativas**: Omitir los tokens del presupuesto o tratarlos como costes indirectos no computables.

**Motivo**: Ofrecer un presupuesto de ingeniería de software exhaustivo y realista según los estándares profesionales actuales.

**Consecuencias**: Transparencia total en el desglose de costes: 11.788 € de desarrollo humano en CUs, 12 € de consumo de IA y 3.000 € de fases de inicio y transición, sumando un total optimizado de 14.372 €.


## D-018 · Evaluación de dos escenarios temporales de cronograma (40 h/sem vs. 10 h/sem)
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: El proyecto debe dimensionarse tanto desde una óptica de mercado profesional como desde la realidad organizativa del curso universitario.

**Decisión**: Formular y documentar dos escenarios de cronograma y diagramas de Gantt: el Escenario A a jornada completa (40 h/semana por persona, 12 días laborables) y el Escenario B de dedicación académica reducida (10 h/semana por persona, 37 días laborables / ~7,4 semanas).

**Alternativas**: Planificar únicamente bajo la dedicación académica o únicamente bajo dedicación laboral estándar.

**Motivo**: El Escenario A determina la duración mínima de calendario (*time-to-market*) industrial, mientras que el Escenario B valida la viabilidad de entregar el sistema dentro del calendario lectivo antes de la fecha límite oficial.

**Consecuencias**: Disponibilidad de dos planes temporales completos con sus correspondientes diagramas de Gantt en los anexos técnicos.


## D-019 · Inicio oficial del desarrollo del sistema
**Fecha:** 06/11/26 · **It.** 0 · **Acta** [04 - 06/11/26](../../wiki/Acta-04)

**Contexto**: Tras culminar los trabajos preliminares de especificación de requisitos, arquitectura inicial, estructura del repositorio y planificación formal en la Iteración 0, es necesario fijar el hito de arranque del desarrollo activo del software.

**Decisión**: Se acuerda fijar formalmente el día de hoy, 06/11/2026, como fecha oficial de inicio del desarrollo del sistema, sirviendo como hito temporal de partida para el calendario de ejecución propuesto y las rondas de trabajo.

**Alternativas**: Dejar la fecha de inicio sin concretar o demorar el arranque formal a semanas posteriores.

**Motivo**: Establecer una fecha de inicio oficial permite alinear de forma determinista el avance concurrente de los 3 subequipos con las semanas lectivas disponibles hasta la fecha de entrega final.

**Consecuencias**: El inicio de la Ronda 1 (Fase de Elaboración) queda formalmente fijado a fecha 06/11/2026 en el calendario del proyecto.

## D-020· Uso de tokens JWT sin estado (stateless) para autenticación cliente-servidor
**Fecha:** 06/11/26 · **It.** 1 · **Issue: #13** · **Fuera de Acta**

**Contexto**: Al implementar `CU-COM-01` (Autenticación e inicio de sesión) sobre la arquitectura cliente-servidor desacoplada (RES-01, D-005, D-009), es necesario establecer el mecanismo mediante el cual los clientes (`cliente-web` y `cliente-desktop`) acreditan la identidad del usuario y sus privilegios de acceso (RBAC) en las subsiguientes llamadas a los endpoints de la API REST del backend (`servidor/`).

**Decisión**: Adoptar tokens firmados bajo el estándar **JSON Web Token (JWT)** de forma completamente sin estado (*stateless*). Tras validar las credenciales del usuario en `POST /api/v1/auth/login`, el servidor emite un JWT firmado criptográficamente que contiene los *claims* estándar y de autorización (`sub`, `role`, `name`, `exp`). El cliente almacena el token y lo incluye en la cabecera `Authorization: Bearer <token>` de cada petición HTTP. El servidor verifica la firma y autoriza la petición de manera autónoma sin necesidad de consultar la base de datos ni mantener sesiones en memoria.

**Alternativas**:
1. Sesiones de servidor con estado mediante cookies HTTP estándar (`JSESSIONID`).
2. Almacén centralizado de sesiones en memoria compartida (ej. Redis).
3. Tokens de referencia opacos que requieran consultar la base de datos en cada llamada de la API.

**Motivo**:
* Mantiene la API REST puramente sin estado (*stateless*), garantizando alta escalabilidad y eliminando la necesidad de replicación de memoria de sesión en el backend.
* Facilita una interoperabilidad multiplataforma homogénea, permitiendo que tanto el cliente web responsive como el cliente de escritorio en Java Swing consuman la misma API sin depender de gestión de cookies complejas.
* Permite verificar de forma inmediata el control de acceso basado en roles (RBAC) en los controladores mediante la lectura del claim `role` validado criptográficamente.

**Consecuencias**:
* El módulo `servidor` debe integrar dependencias para el firmado y validación de tokens (ej. `jjwt` o Spring Security JWT) y configurar un filtro de autenticación que intercepte y valide la cabecera `Authorization`.
* Las aplicaciones cliente (`cliente-web` y `cliente-desktop`) deben almacenar el token de forma segura (ej. `sessionStorage` o almacenamiento en memoria de la aplicación) y enviarlo como Bearer token en sus clientes HTTP.
* Al ser tokens sin estado, la revocación inmediata previa a su tiempo de expiración exige mecanismos complementarios si fuera necesaria, mitigándose mediante tiempos de expiración (`exp`) controlados.


## D-021 · Elección de Spring Boot 3 como framework backend y base de datos relacional H2
**Fecha:** 06/11/26 · **It.** 1 · **Issue: #14** · **Fuera de Acta**

**Contexto**: Al iniciar la fase de implementación del módulo `servidor/` para el caso de uso `CU-COM-01` (Sub-issue #14) y planificar el soporte para los 45 casos de uso de la plataforma, es necesario determinar el framework de desarrollo web en Java 21 y la tecnología de base de datos relacional para persistencia y testing automatizado.

**Decisión**: Adoptar **Spring Boot 3.x** como framework principal para el módulo backend (`servidor/`), empleando `spring-boot-starter-web` para la exposición de endpoints REST, `spring-boot-starter-data-jpa` (Hibernate) para la gestión del modelo de persistencia ORM, y una base de datos relacional embebida **H2** para desarrollo y ejecución de pruebas.

**Alternativas**:
1. Microframeworks ligeros (como Javalin o SparkJava) acompañados de mapeo y consultas JDBC manuales.
2. Uso de APIs estándar nativas de la JDK (`com.sun.net.httpserver.HttpServer`) con persistencia JDBC directa.
3. Servidor de base de datos externo obligatorio (PostgreSQL o MySQL) administrado localmente o mediante Docker.

**Motivo**:
* **Alineación con el diseño:** Mapea directamente los estereotipos arquitecturales de diseño (`@RestController`, `@Service`, `@Repository`, `@Entity`) sin fricción ni adaptadores manuales.
* **Productividad y mantenibilidad:** Spring Data JPA automatiza las operaciones de acceso a datos y repositorios, eliminando la necesidad de escribir y mantener cientos de consultas SQL manuales (*boilerplate*) durante las 15 rondas de desarrollo.
* **Autonomía y reproducibilidad en CI/Testing:** La base de datos H2 embebida permite que cualquier integrante del equipo y los flujos de GitHub Actions ejecuten la suite completa de pruebas (`mvn clean test`) sin requerir instalar ni configurar previamente servidores de bases de datos externos.

**Consecuencias**:
* Se incorporan en `servidor/pom.xml` las dependencias de Spring Boot 3 (`web`, `data-jpa`, `h2`, `test`).
* Se garantiza una arquitectura limpia orientada a interfaces mediante la inyección de dependencias de Spring (`@Autowired` / inyección por constructor).
* Facilita la implementación de los contratos REST acordados en los issues mediante validación automática de DTOs con `@Valid` y respuestas JSON gestionadas por Jackson.


## D-022 · Servicio de recursos estáticos de cliente-web mediante Spring Boot
**Fecha:** 07/11/26 · **It.** 1 · **Issue: #15** · **Fuera de Acta**

**Contexto**: Para la entrega y ejecución del cliente web (`cliente-web`) dentro del alcance de la asignatura y la arquitectura del sistema (D-005, D-009), es necesario determinar el mecanismo de entrega de los archivos estáticos (HTML, CSS, JS) al navegador.

**Decisión**: Servir los recursos estáticos del módulo `cliente-web` directamente a través del servidor Spring Boot (`servidor`). En desarrollo y empaquetado, los artefactos estáticos de la interfaz web se integran para ser expuestos bajo la raíz del servidor (`/` o classpath `/static`), conviviendo con la API REST (`/api/v1/...`).

**Alternativas**:
1. Desplegar un servidor web dedicado e independiente (como Nginx o Apache HTTPD) como proxy inverso y servidor de estáticos.
2. Despliegue en servidores de desarrollo Node.js/Vite separados durante todo el ciclo de vida.

**Motivo**:
* **Simplicidad operativa y académica:** Evita imponer dependencias de infraestructura adicional (servidores web externos o contenedores adicionales) para evaluar o ejecutar el proyecto.
* **Eliminación de fricción de red y CORS:** Al convivir en el mismo origen HTTP (`http://localhost:8080`), se eliminan las complejidades y riesgos de seguridad asociados a la configuración de Cross-Origin Resource Sharing (CORS) en despliegue estándar.

**Consecuencias**:
* El módulo `servidor` incluye o mapea los recursos estáticos generados por `cliente-web`.
* Un único comando de arranque (`mvn spring-boot:run` en `servidor`) levanta simultáneamente tanto la API REST como la aplicación web accesible por navegador y dispositivos móviles.


## D-023 · Stack tecnológico frontend ligero (HTML5, CSS3, JS Vanilla) con recursos estáticos locales
**Fecha:** 07/11/26 · **It.** 1 · **Issue: #15** · **Fuera de Acta**

**Contexto**: Es necesario fijar la tecnología de desarrollo para el cliente web responsivo (`cliente-web`), garantizando accesibilidad, compatibilidad móvil (Android e iOS según D-009), conformidad con el modelo arquitectural MVC/BCE de diseño y la subcaracterística de estética y usabilidad (ISO/IEC 25010, D-008).

**Decisión**: Construir la interfaz de usuario con **HTML5 semántico, CSS3 moderno (con variables CSS y diseño responsive mobile-first con Flexbox/Grid)** y **JavaScript Vanilla estructurado mediante ES6 Modules**, sin introducir frameworks pesados tipo SPA (React/Angular/Vue) para este hito, y alojando todos los recursos de diseño (iconografía, estilos) de forma **100% local** sin recurrir a Content Delivery Networks (CDNs) externas. No se descarta la adopción puntual de librerías de soporte de terceros si futuros casos de uso lo demandan.

**Alternativas**:
1. Usar frameworks SPA pesados (React, Angular o Vue con bundlers Vite/Webpack) que exigen un toolchain de Node.js/npm obligatorio.
2. Cargar dependencias de estilo (Google Fonts, FontAwesome, Animate.css) a través de CDNs externas vía internet.

**Motivo**:
* **Alineación con el diseño:** Permite implementar directamente las clases `LoginView` y `LoginController` definidas en el modelo de diseño sin la sobrecarga ni el acoplamiento de frameworks reactivos.
* **Autonomía, robustez y reproducibilidad:** El alojamiento local de todos los recursos asegura el funcionamiento autónomo del sistema en entornos aislados o sin conexión externa a internet, evitando roturas por fallos en CDNs externas o restricciones de seguridad CSP (Content Security Policy).
* **Rendimiento y eficiencia (ISO 25010):** Tiempos de carga mínimos y consumo de recursos muy reducido en navegadores móviles.

**Consecuencias**:
* Cualquier recurso adicional de diseño (tipografías, iconos SVG o estilos de animación) debe descargarse y comitearse localmente en la carpeta de recursos estáticos de `cliente-web`.
* El código JS se estructura limpiamente en módulos nativos (`import`/`export`), mapeando las clases y responsabilidades de diseño.


## D-024 · Arquitectura Multi-Página (MPA) desacoplada para vistas en cliente-web
**Fecha:** 14/11/26 · **It.** 1 · **Issue:** #36 · **Fuera de Acta**

**Contexto**: Al implementar el dashboard en `cliente-web` (CU-COM-01) y proyectar la evolución hacia los siguientes 44 casos de uso (con visores DICOM, agendas complejas, prescripciones, etc.), agrupar todas las vistas y componentes en un único documento `index.html` (SPA monolítica) incrementa exponencialmente el acoplamiento en el DOM, colisiones entre hojas de estilo CSS y la complejidad del ciclo de vida de componentes sin un framework reactivo.

**Decisión**: Adoptar una arquitectura frontend **Multi-Página (MPA)** basada en páginas HTML independientes (`index.html` para acceso/login, `dashboard.html` para la vista principal tras autenticación, y páginas dedicadas futuras), compartiendo sesión mediante `sessionStorage` (D-020) y estructurando cada vista con su correspondiente par Vista/Controlador ES6 y hoja de estilos `.css` aislada.

**Alternativas**:
1. Single Page Application (SPA) monolítica concentrando todas las vistas en `index.html` con gestión de visibilidad (`hidden` / rutas hash `#`).
2. Introducir un router/framework SPA externo (como React Router o Vue).

**Motivo**:
* **Bajo acoplamiento y modularidad (RNF-08):** Aísla por completo los contextos de presentación (HTML y CSS), eliminando interferencias de layout y especificidad entre pantallas.
* **Escalabilidad y mantenibilidad:** Facilita que cada subequipo trabaje en casos de uso futuros sin riesgo de modificar o colisionar con las vistas de otros módulos.
* **Carga bajo demanda y rendimiento (ISO 25010):** El navegador descarga y procesa únicamente los recursos necesarios para la pantalla en la que se encuentra el usuario.
* **Simplicidad con Spring Boot (D-022):** Cada archivo HTML reside directamente en `static/` y es servido de forma nativa e inmediata por el servidor web.

**Consecuencias**:
* `index.html` aloja exclusivamente la interfaz de login conectada con `LoginController.js` y `login.css`.
* `dashboard.html` aloja la interfaz del panel de navegación conectada con `DashboardController.js` y `dashboard.css`.
* Al autenticarse con éxito, `LoginController` redirige a `dashboard.html`. Si un usuario intenta acceder a `dashboard.html` sin token válido en `sessionStorage`, el controlador redirige automáticamente a `index.html`.


## D-025 · Estandarización del prefijo 'I' para interfaces de servicio (IRoleService, IAuthService)
**Fecha:** 16/11/26 · **It.** 4 · **Issue:** #21 · **Fuera de Acta**

**Contexto**: La restricción metodológica RES-03 exige programación orientada a interfaces. En casos de uso previos se utilizó el sufijo `Contract` (como `AuthServiceContract`), mientras que en el diseño de `CU-SYS-03` se propuso la convención estándar `IRoleService`. Era necesario unificar la nomenclatura en todo el backend para evitar disparidad de convenciones.

**Decisión**: Adoptar formalmente el prefijo `I` para todas las interfaces de servicio del backend (`IRoleService`, `IAuthService`), refactorizando las interfaces preexistentes para garantizar coherencia arquitectural.

**Alternativas**:
1. Mantener el sufijo `Contract` (`RoleServiceContract`, `AuthServiceContract`).
2. No definir interfaces para servicios con una única implementación.

**Motivo**: El prefijo `I` es una convención altamente reconocible en ingeniería de software que identifica de forma inmediata el contrato frente a la clase concreta de implementación, satisfaciendo estrictamente RES-03.

**Consecuencias**: Se refactorizó `AuthServiceContract` a `IAuthService` y la nueva interfaz de roles se definió como `IRoleService` con implementación `RoleServiceImpl`.


## D-026 · Adopción del modelo base User para especializaciones de dominio (Patient, Doctor, etc.)
**Fecha:** 16/11/26 · **It.** 4 · **Issue:** #21 · **Fuera de Acta**

**Contexto**: Al implementar la verificación de roles en uso previo al borrado y la asignación de roles (`PUT /api/v1/users/{id}/role`), era necesario determinar cómo interactúa el módulo de seguridad con las cuentas de usuario, considerando que en otras ramas se desarrollaba `Patient` de forma aislada.

**Decisión**: Establecer que la entidad `User` (y su DTO `UserResponseDTO`) constituye la clase base del modelo de dominio hospitalario, de la cual deben heredar o especializarse los perfiles asistenciales (`Patient`, `Doctor`, etc.), centralizando la persistencia y consulta de roles en `UserRepository`.

**Alternativas**:
1. Crear un puerto/adaptador intermedio desacoplado (`IUserRolePort`) para aislar la rama.
2. Mantener entidades de usuario independientes y no polimórficas por cada rol.

**Motivo**: Cohesiona el dominio conforme a la especificación de actores de la Wiki (donde todos heredan de Usuario del Sistema) y simplifica la gestión relacional de RBAC sin adaptadores artificiales.

**Consecuencias**: `RoleServiceImpl` inyecta directamente `UserRepository` y comprueba dependencias mediante `userRepository.existsByRole(roleName)`. En las ramas asistenciales correspondientes se ajustará la herencia de `Patient` sobre `User`.


## D-027 · Nomenclatura de columnas para palabras reservadas de SQL (permission_key)
**Fecha:** 16/11/26 · **It.** 4 · **Issue:** #21 · **Fuera de Acta**

**Contexto**: La palabra `KEY` es una palabra reservada en SQL estándar y en la base de datos H2. Mapear un atributo con `@Column(name = "key")` provocaba fallos de sintaxis en el motor de base de datos durante la inicialización DDL de las pruebas.

**Decisión**: Nombrar la columna física en base de datos como `permission_key` en la tabla `permissions`, manteniendo el nombre del atributo Java, sus getters/setters (`getKey()`) y la propiedad JSON en la API REST como `key`.

**Alternativas**:
1. Usar comillas de escape en JPA (`@Column(name = "\"key\"")`).
2. Renombrar la propiedad en toda la API REST y en los contratos DTO a `permissionKey`.

**Motivo**: Garantiza compatibilidad universal con cualquier motor de base de datos relacional (H2, PostgreSQL, MySQL) sin depender de sintaxis de escape propietarias y preservando los contratos REST acordados en los issues.

**Consecuencias**: El esquema relacional en H2 genera la columna `permission_key VARCHAR(50)`, mientras que la capa REST y los DTOs siguen exponiendo el campo `key`.


## D-028 · Segregación estricta de DTOs de Entrada y Salida (Request vs Response) para RBAC
**Fecha:** 16/11/26 · **It.** 4 · **Issue:** #21 · **Fuera de Acta**

**Contexto**: Se evaluó si unificar las estructuras de datos de transferencia en un único `RoleDTO` mutable o mantener DTOs segregados para cada verbo y operación de la API REST.

**Decisión**: Mantener DTOs específicos de petición (`RoleCreateRequestDTO`, `RoleUpdateRequestDTO`, `AssignRoleRequestDTO`) y de respuesta (`RoleResponseDTO`, `PermissionResponseDTO`), aplicando validaciones estrictas Jakarta Bean Validation (`@NotBlank`, `@Size`, `@Pattern`, `@NotEmpty`).

**Alternativas**:
1. Emplear un único `RoleDTO` con todos los campos opcionales para request y response.

**Motivo**:
* Previene ataques de sobreescritura masiva (*Mass Assignment / Over-Posting*) que permitirían a un atacante inyectar banderas protegidas (`isProtected`, `active`) o IDs no autorizados en peticiones de creación.
* Aísla las reglas de validación de entrada (obligatoriedad del nombre y formato al crear frente a inmutabilidad al actualizar).

**Consecuencias**: Se definen y mantienen clases DTO específicas desacopladas que garantizan la integridad de los contratos REST y validación robusta con oráculos MINIMAX.


## D-029 · Unificación de estilos (theme.css) y principio DRY en vistas web
**Fecha:** 17/11/26 · **It.** 4 · **Issue:** #23 · **Fuera de Acta**

**Contexto**: Al coexistir múltiples pantallas web en la aplicación, cada una contaba con su propio archivo de estilos independiente. Esto provocaba duplicación de código, discrepancias visuales en cabeceras y elementos compartidos, y comportamientos incoherentes entre vistas.

**Decisión**: Centralizar los estilos compartidos en una hoja base común (`theme.css`) que defina la paleta visual, tipografías y componentes globales (cabecera, pie, navegación y botones principales). Las pantallas individuales reutilizan esta base y solo definen los elementos exclusivos de su funcionalidad.

**Alternativas**:
1. Mantener hojas de estilo independientes por pantalla (descartado por redundancia y riesgo de incoherencias visuales).
2. Utilizar librerías o frameworks externos (descartado por la restricción de evitar dependencias externas en el cliente).

**Motivo**: Aplicar el principio DRY (*Don't Repeat Yourself*), asegurar homogeneidad estética en toda la aplicación y simplificar futuros cambios de diseño o temas desde un único punto.

**Consecuencias**: Todas las vistas web cargan la hoja base compartida, garantizando una experiencia visual uniforme y facilitando el mantenimiento del diseño global.


## D-030 · Patrón Humble View para componentes Swing en cliente de escritorio
**Fecha:** 18/11/26 · **It.** 4 · **Issue:** #24 · **Fuera de Acta**

**Contexto**: En interfaces de escritorio basadas en Java Swing, acoplar la lógica de presentación, eventos y peticiones de red dentro de las clases visuales (`JFrame`, `JDialog`) dificulta enormemente la realización de pruebas unitarias automáticas sin inicializar el Event Dispatch Thread (EDT) o depender de componentes nativos del sistema operativo.

**Decisión**: Aplicar el patrón de diseño **Humble View** mediante la definición de interfaces desacopladas (`RoleManagementView`) que exponen únicamente operaciones de visualización pasiva. Toda la lógica de control, validación previa de datos de entrada (reglas MINIMAX $CE_1$ a $CE_9$) y gestión del ciclo de vida reside en `RoleManagementController`, el cual recibe ejecutores asíncronos desacoplados (`asyncExecutor` y `uiExecutor`).

**Alternativas**:
1. Lógica embebida directamente dentro de manejadores de eventos anónimos en clases `JFrame`.
2. Empleo de frameworks de UI adicionales como JavaFX.

**Motivo**: Permite la ejecución de suites de pruebas unitarias 100% deterministas, rápidas y fiables con JUnit 5 mediante vistas simuladas (*fakes*), aislando la lógica de negocio de la infraestructura gráfica de la JVM.

**Consecuencias**: `RoleManagementControllerTest` valida de forma exhaustiva todos los flujos de éxito, validación y errores de API en milisegundos sin bloquear ni requerir un monitor gráfico.


## D-031 · Homogeneidad visual y principio DRY entre cliente web y desktop
**Fecha:** 18/11/26 · **It.** 4 · **Issue:** #24 · **Fuera de Acta**

**Contexto**: El cliente de escritorio Java Swing debe mantener coherencia estética y ergonomía clínica con el cliente web (ISO/IEC 25010, D-008, D-009), evitando discrepancias cromáticas o duplicidad de estilos en componentes comunes.

**Decisión**: Reutilizar de forma centralizada la paleta corporativa hospitalaria en `UiTheme.java` (colores primarios, secundarios, estados de éxito, advertencia y error, y tipografías normalizadas), y emplear el componente reutilizable `RoundedButton.java` incorporando las variantes semánticas `primary` (azul), `secondary` (azul suave) y `danger` (rojo carmesí `#DC2626`).

**Alternativas**:
1. Dejar la apariencia nativa no estilizada de cada sistema operativo (Look & Feel estándar heterogéneo).
2. Redefinir estilos y colores dispersos en cada diálogo o panel.

**Motivo**: Aplicar el principio DRY en la capa de interfaz de escritorio, ofreciendo una experiencia de usuario idéntica entre puestos de trabajo web y estaciones clínicas fijas.

**Consecuencias**: Todas las ventanas modales (`RoleDialog`, `DeleteConfirmDialog`, `AssignRoleDialog`) y la pantalla principal de roles (`SwingRoleManagementView`) comparten una identidad visual unificada.


## D-032 · Cliente HTTP desacoplado con inyección Bearer JWT para RBAC
**Fecha:** 18/11/26 · **It.** 4 · **Issue:** #24 · **Fuera de Acta**

**Contexto**: La comunicación con el backend para la administración de roles exige invocar los endpoints protegidos `/api/v1/roles`, `/api/v1/permissions` y `/api/v1/users/{id}/role` adjuntando credenciales de autorización administrativa.

**Decisión**: Implementar la interfaz `RoleApiClient` y su clase concreta `HttpRoleApiClient` utilizando `HttpClient` de Java 21 y Jackson para serialización JSON, inyectando de forma sistemática la cabecera `Authorization: Bearer <token_admin>` obtenida del `TokenStore` seguro y mapeando códigos de respuesta HTTP a la jerarquía tipada `RoleApiException`.

**Alternativas**:
1. Uso de librerías externas de cliente REST como Retrofit u OpenFeign.
2. Llamadas HTTP directas desde los controladores.

**Motivo**: Evitar dependencias pesadas de terceros aprovechando el cliente HTTP moderno nativo de la JDK 21, y permitir la prueba unitaria aislada de la capa de red frente a un servidor `HttpServer` embebido sin levantar el backend completo.

**Consecuencias**: Desacoplamiento total entre la lógica del controlador de escritorio y el protocolo de red, garantizando un manejo robusto de excepciones de conectividad, autorización (401/403) y conflictos de negocio (409).


## D-033 · Exclusión en JaCoCo de clases de interfaz gráfica pasiva Swing
**Fecha:** 18/11/26 · **It.** 4 · **Issue:** #24 · **Fuera de Acta**

**Contexto**: En entornos de integración continua (CI) y terminales de desarrollo sin servidor gráfico X11 (modo *headless*), la instanciación de clases que heredan de `java.awt.Window` (`JFrame` y `JDialog`) provoca incondicionalmente `java.awt.HeadlessException` lanzada por el núcleo de la JVM. Al mismo tiempo, bajo el patrón *Humble View* (D-030), estas clases son componentes pasivos de maquetación pura sin lógica de negocio, cuya inclusión en el análisis de cobertura penaliza artificialmente la métrica global del proyecto.

**Decisión**: Excluir formalmente del informe de cobertura de JaCoCo en `cliente-desktop/pom.xml` las clases de vistas y diálogos pasivos de Swing (`**/ui/*Dialog.class`, `**/ui/Swing*.class`, `**/ui/MainFrame*.class`, `**/ui/AppNavigator*.class`) así como el punto de entrada ejecutable `DesktopApplication.class`. La verificación de la interfaz se concentra en los renderers de datos (`RoleTableRenderers`), utilidades visuales (`UiTheme`, `RoundedButton`) y en el 100% de la lógica de controladores, modelos y clientes de red.

**Alternativas**:
1. Intentar instanciar ventanas con emuladores virtuales de pantalla (como Xvfb) o librerías de prueba GUI complejas (AssertJ Swing), introduciendo fragilidad (*flakiness*) y dependencias pesadas del sistema operativo.
2. Mantener las clases en JaCoCo asumiendo un porcentaje artificialmente bajo (<40%) que no refleja la calidad del código probado.

**Motivo**: Focalizar el esfuerzo de aseguramiento de calidad en la lógica funcional, validaciones MINIMAX y contratos de comunicación, eliminando pruebas vacías o no ejecutables en entornos headless y reflejando la cobertura real del software probado (>90%).

**Consecuencias**: Las pruebas de Maven (`mvn test`) se ejecutan con rapidez y fiabilidad en cualquier entorno de integración continua, alcanzando los umbrales de cobertura exigidos (>80% de líneas e instrucciones en código con lógica) sin requerir pantalla física.


## D-034 · Configuración del cliente desktop en fichero de usuario
**Fecha:** 22/11/26 · **Issue:** #37 · **Fuera de Acta**

**Contexto**: `AppConfig` resolvía la URL base únicamente desde propiedades de sistema y variables de entorno, con el valor por defecto escrito en código. La issue #37 exige que la configuración dependa de un fichero del usuario, con valores por defecto y generación automática en la primera ejecución; las variables de entorno se admiten solo como alternativa, por ser una aproximación más habitual en el servidor.

**Decisión**: Extraer la resolución a `AppConfigLoader` y dejar `AppConfig` como `record` inmutable sin acceso a ficheros ni al entorno. `UserConfigFile` crea `config.properties` en el directorio de datos del usuario (`UserDataDirectory`) con los defaults y lo carga; la precedencia es propiedades de sistema → variables de entorno → fichero → defaults. Se configuran URL base y ambos timeouts; los endpoints siguen siendo constants del contrato API.

**Alternativas**:
1. Mantener solo propiedades y variables de entorno: incumple el requisito de fichero de usuario y su generación automática.
2. Empaquetar un `application.properties` en el JAR: no es editable por el usuario sin recompilar ni reinstalar.

**Motivo**: Separar la responsabilidad de resolución del valor inmutable de configuración, permitir el ajuste sin recompilación y conservar un punto único de directorio de datos compartido con el almacén cifrado de sesión.

**Consecuencias**: El cliente crea el fichero en el primer arranque y muestra un diálogo de error si los valores son inválidos. Las pruebas usan `@TempDir` y no escriben en el perfil real del usuario; `AppNavigator` recibe la configuración resuelta por inyección en lugar de leer el entorno.


## D-035 · Baja del tipo de prueba mediante actualización de su estado (200)
**Fecha:** 19/11/26 · **It.** 4 · **Issue:** #33 · **Fuera de Acta**

**Contexto**: Un tipo de prueba puede estar referenciado por prescripciones y citas ya registradas, de modo que un borrado físico rompería esas referencias y perdería trazabilidad clínica. El servidor expone `DELETE /api/v1/procedures/{id}` como borrado físico y aplica el campo `active` tal cual llega en cada actualización.

**Decisión**: La acción «Dar de baja» no invoca `DELETE`: envía `PUT /api/v1/procedures/{id}` con el resto de campos sin cambios y `active = false`. El listado conserva la fila marcada como «Inactivo» y deshabilita su acción de baja.

**Alternativas**:
1. `DELETE /api/v1/procedures/{id}` con borrado físico (descartado porque destruye el histórico asistencial).
2. Endpoint específico de cambio de estado (no existe en este servidor).

**Motivo**: Preserva la trazabilidad clínica usando exclusivamente los endpoints disponibles, sin introducir un contrato nuevo en el servidor.

**Consecuencias**: El cliente envía el DTO completo en cada actualización, porque el servidor no admite actualizaciones parciales; reactivar un registro es el mismo `PUT` con `active = true`. La reactivación queda fuera del alcance de este caso de uso.


## D-036 · Unicidad de la combinación denominación + modalidad (409)
**Fecha:** 19/11/26 · **It.** 4 · **Issue:** #33 · **Fuera de Acta**

**Contexto**: Dos registros con la misma denominación y la misma modalidad resultan ambiguos en el catálogo y en las prescripciones, y el servidor declara la restricción de unicidad sobre el par `(name, type)`.

**Decisión**: La unicidad la valida el servidor, que responde `409 Conflict` ante un duplicado. El cliente muestra el mensaje recibido en la banda `role="status"` y mantiene el diálogo abierto con los datos ya introducidos.

**Alternativas**:
1. Validar la unicidad solo en el cliente.
2. Devolver `400 Bad Request` con un código de error propio.

**Motivo**: La unicidad es una regla de negocio y no una validación de formulario; `409` la expresa sin ambigüedad y evita condiciones de carrera entre pestañas.

**Consecuencias**: El controlador cubre el 409 con una prueba explícita y el formulario no descarta lo escrito cuando el alta falla. El cliente no puede anticipar el conflicto: la misma denominación con otra modalidad es válida.


## D-037 · Filtrado del catálogo: búsqueda en servidor y refinado en cliente
**Fecha:** 19/11/26 · **It.** 4 · **Issue:** #33 · **Fuera de Acta**

**Contexto**: El servidor ofrece `GET /api/v1/procedures/search?name=` y `GET /api/v1/procedures/status/{active}`, pero no permite combinar ambos criterios ni filtrar por modalidad en una misma petición, y el catálogo crecerá con el uso del sistema.

**Decisión**: El texto de búsqueda viaja al endpoint `/search`; el estado viaja a `/status/{active}`; cuando ambos criterios están activos se envía uno de ellos y el otro se refina en memoria. La modalidad se refina siempre en el cliente.

**Alternativas**:
1. Descargar siempre la colección completa y filtrar en el cliente (descartado como comportamiento por defecto porque desaprovecha los endpoints del servidor).

**Motivo**: Aprovechar el filtrado del servidor sin multiplicar peticiones ni duplicar la lógica de búsqueda.

**Consecuencias**: `loadProcedures(filters)` elige el endpoint según los criterios activos y aplica el refinado en memoria sobre la respuesta; el 200 recibido no es necesariamente la vista final del catálogo.


## D-038 · Modalidad como texto libre con sugerencias del catálogo
**Fecha:** 19/11/26 · **It.** 4 · **Issue:** #33 · **Fuera de Acta**

**Contexto**: El servidor modela la modalidad como el campo de texto `type` y no expone ningún endpoint de modalidades, por lo que no existe un catálogo de referencia que poblar.

**Decisión**: El formulario usa un `<input>` con `list` asociada a un `<datalist>` construido con las modalidades distintas ya presentes en el catálogo cargado. No se ofrece alta, edición ni baja de modalidades.

**Alternativas**:
1. Selector cerrado con los valores fijos en el HTML (se desincroniza en cuanto el servidor añade una modalidad).
2. Consumir `GET /api/v1/test-modalities` (no existe en este servidor).

**Motivo**: Mantener un vocabulario homogéneo sin duplicar datos y sin romper la pantalla cuando el servidor incorpore una modalidad nueva.

**Consecuencias**: Si el catálogo está vacío no hay sugerencias y el campo admite cualquier valor no vacío; la validación de que la modalidad sea conocida queda del lado del servidor.

## D-039 · Cada miembro trabaja en los 3 componentes de un CU
**Fecha:** 23/11/26 · **It.** 4 · **Acta** [05 - 23/11/26](../../wiki/Acta-05)

**Contexto**: El equipo se encuentra retrasado respecto a la planificación acordada y el reparto anterior, basado en que una pareja asumía un caso de uso y cada miembro se encargaba de uno o varios componentes, está dificultando que el trabajo avance y cierre funcionalidades completas.

**Decisión**: Cada miembro del equipo asumirá la implementación completa de uno o varios casos de uso, incluyendo los tres componentes asociados: servidor, cliente web y cliente desktop. Cada integrante será responsable de que el caso de uso quede implementado de extremo a extremo, en vez de repartir los componentes entre los miembros de una pareja.

**Alternativas**:
1. Mantener el reparto por parejas y asignar a cada miembro una parte de los componentes (descartado porque produce un avance fragmentado y dificulta entregar casos de uso completos).
2. Mantener el reparto actual y confiar únicamente en una integración posterior (descartado por el retraso acumulado y el riesgo de detectar tarde inconsistencias entre componentes).

**Motivo**: El reparto por caso de uso y componente completo reduce dependencias internas entre miembros, favorece la responsabilidad individual y permite integrar y validar cada funcionalidad de forma íntegra con una carga de trabajo más clara.

**Consecuencias**: Cada miembro deberá conocer y modificar las partes necesarias del servidor y de ambos clientes para completar su caso de uso. Las revisiones deberán comprobar el comportamiento del caso de uso completo y no solo la implementación de un componente aislado. Esta decisión puede aumentar temporalmente la carga individual, pero evita que una funcionalidad quede incompleta por la ausencia o el retraso de otro miembro.

## D-040 · Inclusión del campo updatedAt en la entidad Patient
**Fecha:** 25/11/26 · **It.** 5 · **Issue:** #50 · **Fuera de Acta**

**Contexto**: La entidad `Patient` implementada en `CU-ADM-01` (que hereda de `User` según `D-026`) registra únicamente `createdAt` y carece de la marca temporal de última modificación. Sin embargo, el contrato REST de consulta detallada (`PatientDetailResponseDTO` en `CU-ADM-10`) y los futuros casos de uso de modificación y baja censal (`CU-ADM-02`, `CU-ADM-03`) requieren exponer el campo `updatedAt`.

**Decisión**: Añadir el atributo `updatedAt` (`LocalDateTime`, columna nullable `updated_at` en la tabla `patients`) directamente sobre la entidad `Patient` existente, inicializándolo/actualizándolo mediante ciclo de vida JPA (`@PreUpdate`) o en los servicios de escritura y exponiéndolo en `PatientDetailResponseDTO`.

**Alternativas**:
1. Omitir `updatedAt` en `PatientDetailResponseDTO` y devolver siempre `null` o eliminarlo del contrato REST.
2. Mantener la fecha de actualización exclusivamente en `AuditLog` y consultarla mediante una unión adicional en cada lectura de ficha.

**Motivo**: Mantiene la coherencia exacta con el contrato REST acordado en `#50`, evita consultas costosas sobre `AuditLog` para mostrar la ficha de un paciente y deja preparada la entidad para `CU-ADM-02` y `CU-ADM-03` sin romper compatibilidad con `CU-ADM-01`.

**Consecuencias**: La tabla `patients` en H2 incorpora la columna `updated_at` (nullable para registros recién creados en `CU-ADM-01` o inicializada al actualizar). `PatientDetailResponseDTO` refleja fielmente tanto `createdAt` como `updatedAt`.

---

## D-041 · Emisión de una release intermedia inmediata

**Fecha:** 30/11/2026 · **It.** 6 · **Acta** [06 - 30/11/2026](../../wiki/Acta-06)

**Contexto**:
La profesora de prácticas ha solicitado que el equipo publique una versión funcional (*release*) de forma inmediata con el estado actual del desarrollo para evaluar el progreso realizado hasta la fecha.

**Decisión**:
Priorizar el empaquetado, etiquetado y publicación de una *release* inmediata en el repositorio con los casos de uso y funcionalidades completadas hasta el momento.

**Alternativas**:

* Esperar a finalizar la iteración completa o la fase de elaboración antes de generar ninguna versión pública.

**Motivo**:
Cumplir con los requisitos de seguimiento y evaluación exigidos por el profesorado de prácticas, proporcionando un punto de control tangible del estado del sistema.

**Consecuencias**:

* Se detiene temporalmente el avance en nuevas funcionalidades para estabilizar y empaquetar el código actual.
* Se establece una línea base verificable en el repositorio antes de iniciar el nuevo cronograma.

---

## D-042 · Replanificación global del proyecto

**Fecha:** 30/11/2026 · **It.** 6 · **Acta** [06 - 30/11/2026](../../wiki/Acta-06)

**Contexto**: 
Durante el desarrollo del proyecto se ha detectado una desviación importante respecto al cronograma inicial, lo que hace inviable seguir cumpliendo los plazos previstos sin modificar la estrategia temporal.

**Decisión**: 
Realizar una replanificación completa del proyecto, manteniendo el histórico de la planificación anterior para documentar la evolución.

**Alternativas**: 
* Mantener la planificación original asumiendo retrasos inevitables en las entregas finales.
* Reducir el alcance del proyecto de forma drástica sin un análisis estructurado previo.

**Motivo**: 
Garantizar la viabilidad del desarrollo evitando la pérdida de control sobre los plazos y objetivos marcados.

**Consecuencias**: 
* Se conserva la documentación de la planificación inicial como referencia histórica.
* Se reajustan las fechas y entregas de las siguientes iteraciones a la capacidad real del equipo.

---

## D-043 · Inclusión de tabla detallada de planificación en la Wiki

**Fecha:** 30/11/2026 · **It.** 6 · **Acta** [06 - 30/11/2026](../../wiki/Acta-06)

**Contexto**: 
Tras la replanificación global, es necesario reflejar de forma clara y accesible para todo el equipo y los evaluadores la nueva distribución temporal y de tareas.

**Decisión**: 
Crear una tabla estructurada dentro del apartado de planificación de la Wiki del repositorio que desglose cada iteración, los casos de uso asociados, sus fechas de inicio y fin, y el número de versión correspondiente.

**Alternativas**: 
* Mantener los cambios únicamente en documentos locales o en el archivo PDF/LaTeX principal sin reflejarlos en la Wiki.

**Motivo**: 
Facilitar la visibilidad del estado del proyecto en la Wiki de GitHub y asegurar que todos los miembros del equipo consulten una única fuente de verdad actualizada.

**Consecuencias**: 
* Mayor transparencia y facilidad de seguimiento para el profesorado y el equipo.
* Necesidad de mantener actualizada dicha tabla conforme se avance en las siguientes iteraciones.

---

## D-044 · Separación de `ExecutionStatus` con incidencias respecto al estado `COMPLETED` de cita y prescripción

**Fecha:** 07/12/2026 · **It.** 8 · **CU:** `CU-MED-05`

**Contexto**:
Al registrar la realización técnica de una prueba diagnóstica (`StudyExecution`), pueden haberse producido incidencias operativas o técnicas (`hasIncidents = true`) que deben quedar reflejadas en el registro de ejecución sin bloquear el cierre del flujo de citación ni impedir el posterior informe diagnóstico (`CU-MED-06`).

**Decisión**:
Modelar `ExecutionStatus` con los valores `COMPLETED` y `COMPLETED_WITH_INCIDENTS` para la entidad `StudyExecution`, manteniendo la transición tanto de `Appointment.status` como de `Prescription.status` a `COMPLETED` en ambos escenarios.

**Alternativas**:
* Añadir un estado `COMPLETED_WITH_INCIDENTS` también a `AppointmentStatus` y `PrescriptionStatus`, propagando la casuística a todos los módulos previos.
* Omitir el estado diferenciado en `StudyExecution` y confiar únicamente en el booleano `hasIncidents`.

**Motivo**:
Preservar la estabilidad de las máquinas de estados de `CU-ADM-04` (`Appointment`) y `CU-MED-01` (`Prescription`) mientras se ofrece trazabilidad explícita de incidencias en `StudyExecution` y en la integración con RIS (`RES-12`).

**Consecuencias**:
* `Appointment` y `Prescription` cierran su ciclo en `COMPLETED` de forma uniforme.
* Los consumidores de `CU-MED-05` y RIS distinguen de inmediato si la prueba tuvo incidencias mediante `StudyExecution.status` y `hasIncidents`.

---

## D-045 · Integración PACS simulada y auditoría de accesos en la consulta DICOM

**Fecha:** 07/12/2026 · **It.** 9 · **CU:** `CU-MED-07`

**Contexto**:
La consulta de informes e imágenes DICOM (`CU-MED-07`) necesita construir un listado de estudios con el resumen del informe y, bajo demanda, recuperar los metadatos DICOM y las referencias WADO de un estudio concreto. El proyecto no dispone de un PACS real y el requisito `RES-12` exige un adaptador simulado. Además, `RNF-06` obliga a dejar trazabilidad de cada acceso a datos clínicos.

**Decisión**:
* Ampliar el puerto `IPacsClientPort` con `fetchReportSummary`, además de `fetchDicomStudy`, para que el listado no cargue las series completas (`RNF-CAL-05`). El puerto se implementa con `SimulatedPacsClientAdapter`, determinista a partir del `studyUid`.
* Registrar cada consulta autorizada en la tabla `imaging_access_logs` dentro de la misma transacción: `LIST_STUDIES` con `study_uid` nulo y `VIEW_DICOM` con el UID consultado.
* Degradar el listado a `reportStatus = UNAVAILABLE` cuando el PACS falle para un estudio, y responder `502 Bad Gateway` si el fallo ocurre al recuperar el detalle.

**Alternativas**:
* Resolver el resumen del informe con una única llamada `fetchDicomStudy` por estudio del listado, asumiendo el coste de cargar todas las series.
* No auditar las consultas de solo lectura y confiar únicamente en los logs de aplicación.
* Devolver `502` también en el listado, bloqueando el historial completo por un fallo parcial del PACS.

**Motivo**:
Mantener el listado ágil y disponible aunque el PACS falle (`RNF-CAL-05`), garantizar la trazabilidad clínica exigida por `RNF-06` y permitir pruebas reproducibles sin depender de un servidor DICOM/WADO externo.

**Consecuencias**:
* Los tests y la demo usan datos deterministas derivados del `studyUid`; los UID que comienzan por `PACS-FAIL` simulan un PACS no disponible.
* La auditoría es inmutable y se revierte con la transacción si no puede persistirse.
* El esquema de `imaging_access_logs` se declara explícitamente en `servidor/src/main/resources/schema.sql` (`CREATE TABLE IF NOT EXISTS`, índices y `CHECK` sobre `action_type`) y se aplica al arrancar mediante `spring.sql.init.mode=always` (la BD H2 en fichero no cuenta como embebida para Spring), manteniendo `ddl-auto=update` para el resto del modelo.
* No se descargan ni almacenan ficheros DICOM binarios en esta iteración.
