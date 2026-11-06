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


# Listado de decisiones

## D-001 · Inicio del proyecto: Redacción de requisitos y casos de uso

**Fecha**: 9/10/26 · **It**. 0 · **Acta** [01 - 09/10/26](../../wiki/Acta-01)

**Contexto**: Nos encontramos al inicio de la iteración 0 y buscamos plantear el enunciado de una forma que nos resulte útil para fases posteriores del proyecto como podrían ser estimar el esfuerzo necesario y su reparto así como determinar prioridades en las funcionalidades del sistema.

**Decisión**: Hemos repartido el enunciado original proveído por el cliente entre los miembros de nuestro grupo en partes equitativas para digerir y relatar en formato de requisitos que más tarde podamos pasar al formato de esquema de casos de uso.

**Alternativas**: Podríamos dejar que un agente de IA asistiese en esta tarea en vez de realizarla completamente por nosotros mismos pero hemos visto cierto valor en leer y entender el enunciado por nosotros mismos.

**Motivo**: Hemos decidido como grupo que este reparto de la tarea nos era beneficioso y eficiente.

**Consecuencias**: Iniciaremos el desarrollo de la lista de requisitos y del esquema de casos de uso tan pronto nos sea posible.


## D-002 · Estructura Maven multimódulo
**Fecha**: 19/10 · It. 0 · Acta: 19/10 · Issue: #8 (en clase)

**Contexto**: hay dos aplicaciones, servidor y cliente, en un mismo repositorio.

**Decisión**: pom padre radiodiagnostico con dos módulos: servidor y cliente.

**Alternativas**: dos repositorios; un solo módulo.

**Motivo**: un mvn verify construye todo y las versiones se fijan una vez en el padre.

**Consecuencias**: cada módulo con su versión; al cambiar la del padre, actualizar <parent>


## D-003 · Uso de Workflow para integración continua (CI)
**Fecha**: 19/10 · It. 0 · Acta: 19/10 · Issue: #10 (en clase)

**Contexto**: hace falta utilizar integración continua para que cada pull request llegue a develop compilado y probado.

**Decisión**: automatizar el repositorio mediante un workflow descrito en un fichero YAML.

**Alternativas**: ejecutar scripts locales o hacer uso de Makefiles.

**Motivo**: sin integración continua se integra todo el último día y aparecen todos los errores juntos.

**Consecuencias**: cada miembro integra su trabajo en develop con frecuencia y cada integración se compila y se prueba automáticamente por lo que si algo falla se sabe muy rápido qué fue.


## D-004 · Definición de arquitectura base
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Necesitamos acotar la arquitectura para empezar con el primer caso de uso.

**Decisión**: Se acuerda emplear un Servidor Web/API REST en Java con base de datos centralizada y un Cliente de escritorio en Java Swing.

**Alternativas**: Buscar una implementación que sea compatible con todos los sistemas solicitados (Android/iOS/desktop/web)

**Motivo**: No tenemos recursos suficientes (de tiempo y materiales) para hacer un desarrollo completo para cada plataforma.

**Consecuencias**: El soporte para las plataformas móviles vendrá dado via web.


## D-005 · Mantenimiento de autenticación local
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Es necesario determinar cómo se van a autenticar los usuarios en el sistema.

**Decisión**: Se opta por la validación de usuario y contraseña sobre base de datos.

**Alternativas**: En los requisitos se menciona una integración con el SSO del sistema.

**Motivo**: No tenemos un sistema que integrar aún. Además, el soporte para SSO se puede implementar en una etapa posterior, dado que la autenticación estará desacoplada.

**Consecuencias**: Usuarios locales en la DB del sistema. Aún no hay soporte para SSO.


## D-006 · Uso de IA
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Tenemos poco tiempo para hacer el desarrollo, y necesitamos usar todas las herramientas que nos faciliten la tarea.

**Decisión**: Se acuerda utilizar la IA para agilizar la generación de código, focalizando el trabajo del equipo en las decisiones de diseño y el proceso PUD.

**Alternativas**: Implementación manual.

**Motivo**: La implementación manual requiere de una cantidad de tiempo que excede el límite impuesto en las restricciones del desarrollo.

**Consecuencias**: Usaremos una estrategia man-in-the-loop, tomando decisiones de diseño pero relegando cuestiones de implementación a los agentes.

## D-007 · Características de calidad
**Fecha:** 26/10/26 · **It.** 0 · **Acta** [03 - 26/10/26](../../wiki/Acta-03)

**Contexto**: El sistema gestiona información de pacientes y debe poder utilizarse de forma fiable por sus distintos perfiles de usuario.

**Decisión**: Se priorizarán la seguridad, la usabilidad y la eficiencia. La seguridad incluirá autenticación, control de acceso según el perfil y protección de la confidencialidad de los datos. La usabilidad buscará que las tareas principales sean claras y coherentes para cada perfil (buena estética de interfaces). La eficiencia exigirá que el sistema utilice la menor cantidad de recursos posible.

**Alternativas**: Mantener objetivos generales de calidad sin pensar demasiado en ellos.

**Motivo**: La protección de los datos y la ejecución correcta de las tareas son sapectos muy críticos del sistema, además, el sistema debe ser fácil de usar y eficiente.

**Consecuencias**: Habrá que modificar los requisitos para que se adapten a estas nuevas decisiones y por lo tanto la planificación también tendrá que adaptarse a la inclusión de nuevos requisitos.

## D-008 · Cliente móvil accesible desde la web
**Fecha:** 26/10/26 · **It.** 0 · **Acta** [03 - 26/10/26](../../wiki/Acta-03)

**Contexto**: El sistema debe poder utilizarse desde dispositivos móviles, pero desarrollar y mantener aplicaciones independientes para Android e iOS aumentaría el esfuerzo del proyecto.

**Decisión**: Para el acceso móvil se ofrecerá un único cliente web, compatible con Android e iOS, en lugar de desarrollar aplicaciones nativas independientes para cada sistema operativo. Esta decisión no afecta al cliente de escritorio.

**Alternativas**: Desarrollar y mantener una aplicación nativa para Android y otra para iOS; o no ofrecer acceso desde móviles.

**Motivo**: El cliente web permite acceder desde ambos sistemas móviles con una única solución y evita duplicar el trabajo de desarrollo y recursos que necesitaremos.

**Consecuencias**: La interfaz deberá adaptarse a cualquier formato de pantalla y se comprobará su funcionamiento en navegadores de Android e iOS. El acceso requerirá conexión a internet y dependerá de las capacidades del navegador.


## D-020 · Uso de tokens JWT sin estado (stateless) para autenticación cliente-servidor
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


