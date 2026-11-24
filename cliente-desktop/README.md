# 🖥️ Módulo Cliente de Escritorio - Servicio de Radiodiagnóstico

Cliente de escritorio desarrollado en **Java 21 + Swing** para estaciones de trabajo clínicas y de admisión, bajo la decisión de arquitectura `D-005`. Implementa dos casos de uso contra la API REST del módulo `servidor`:

* **CU-COM-01 (Autenticación e inicio de sesión)**.
* **CU-ADM-01 (Dar de alta a un paciente)**, disponible para el rol `ADMISSION` desde el módulo *Maestro de pacientes*.

La interfaz sigue el patrón **BCE/MVC**: las vistas dependen de contratos (`LoginView`, `PatientRegistrationView`, `Navigator`), los controladores orquestan el flujo y el acceso HTTP/almacenamiento se encapsula tras interfaces sustituibles en pruebas (`AuthApiClient`, `PatientApiClient`, `TokenStore`).

---

## 📋 Requisitos Previos

* **Java JDK 21** (obligatorio; se usa `java.net.http.HttpClient` y `record`).
* **Apache Maven 3.8+**.
* **Servidor de desarrollo** arrancado en `http://localhost:8080` (ver `servidor/README.md`). Para CU-ADM-01 debe incluir el endpoint `POST /api/v1/patients`.
* Entorno gráfico disponible (Windows, macOS o Linux con servidor X/Wayland). No se requiere Node.js.

---

## 🧪 1. Ejecución de Pruebas Automáticas

Desde la **raíz del repositorio**:

```bash
mvn -pl cliente-desktop test
```

La batería cubre 99 pruebas unitarias y de integración, sin dependencias de red externas:

| Área | Clase de prueba | Qué verifica |
| :--- | :--- | :--- |
| Controlador (COM-01) | `LoginControllerTest` | Flujo principal, campos vacíos, 400/401/403/5xx, error de red, token caducado, fallo de persistencia, limpieza de contraseña y despacho al EDT. |
| HTTP (COM-01) | `HttpAuthApiClientTest` | Contrato exacto (`POST /api/v1/auth/login`, JSON, cabeceras), parseo de la respuesta y traducción de errores HTTP mediante un `HttpServer` embebido de la JDK. |
| Controlador (ADM-01) | `PatientRegistrationDesktopControllerTest` | Alta correcta con datos normalizados y token de sesión, validación local (obligatorios, DNI/NIE, fecha, género, teléfono y correo) sin llamar al servidor, sesión caducada, errores 400 por campo, duplicado (409), 401/403/5xx, error de red, fallos inesperados y despacho al EDT. |
| HTTP (ADM-01) | `HttpPatientApiClientTest` | Contrato exacto (`POST /api/v1/patients`, JSON, cabecera `Authorization: Bearer`), campos opcionales omitidos, parseo del 201 y traducción de 400/401/403/409/5xx, respuestas vacías o mal formadas y error de conectividad con un `HttpServer` embebido. |
| Seguridad | `EncryptedFileTokenStoreTest` | Cifrado AES-256-GCM, ausencia del token en claro, persistencia entre instancias, manipulación, corrupción, caducidad y errores de escritura. |
| Modelo | `SessionTokenTest` | Extracción de `iat`/`exp` del JWT, caducidad, mapeo de roles y módulos por rol. |
| Configuración | `AppConfigTest` | URL base por propiedad de sistema, normalización, endpoints de login y de pacientes y validación de parámetros. |
| Interfaz | `HospitalIconTest` | Carga del PNG desde el classpath, escalado al tamaño solicitado y validación del tamaño. |

Para empaquetar el JAR ejecutable con todas las dependencias:

```bash
mvn -pl cliente-desktop package
```

---

## 🚀 2. Arranque de la Aplicación

### Opción A — Maven (desarrollo)

```bash
# Desde la raíz del repositorio:
mvn -pl cliente-desktop exec:java
```

### Opción B — JAR ejecutable

```bash
mvn -pl cliente-desktop package
java -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar
```

### Configuración del servidor

La configuración vive en un **fichero del usuario**, no en el código fuente. Se crea automáticamente con los valores por defecto la primera vez que se inicia el cliente:

| Sistema operativo | Fichero |
| :--- | :--- |
| Windows | `%LOCALAPPDATA%\Radiodiagnostico\config.properties` |
| macOS | `~/Library/Application Support/Radiodiagnostico/config.properties` |
| Linux/Unix | `$XDG_DATA_HOME/radiodiagnostico/config.properties` o `~/.local/share/radiodiagnostico/config.properties` |

El fichero generado se puede editar a mano sin recompilar:

```properties
api.baseUrl=http://localhost:8080
api.connectTimeoutSeconds=5
api.requestTimeoutSeconds=15
```

Orden de prioridad (de mayor a menor): propiedades de sistema, variables de entorno, fichero del usuario y valores por defecto. Las propiedades/variables sirven para sobrescribir puntualmente cualquier valor:

```bash
# Propiedad de sistema:
java -Dradiodiagnostico.api.baseUrl=https://ris.hospital.local:8443 \
     -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar

# Variable de entorno (PowerShell):
$env:RADIODIAGNOSTICO_API_BASE_URL = "https://ris.hospital.local:8443"
java -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar
```

También están disponibles `radiodiagnostico.api.connectTimeoutSeconds` / `RADIODIAGNOSTICO_API_CONNECT_TIMEOUT_SECONDS` y `radiodiagnostico.api.requestTimeoutSeconds` / `RADIODIAGNOSTICO_API_REQUEST_TIMEOUT_SECONDS`.

Los endpoints utilizados son siempre `<URL_BASE>/api/v1/auth/login` (CU-COM-01) y `<URL_BASE>/api/v1/patients` (CU-ADM-01); forman parte del contrato API y no se configuran. Los tiempos de espera por defecto son 5 s de conexión y 15 s de petición.

---

## 👥 3. Credenciales de Prueba Precargadas

Con el perfil `dev` del servidor:

| Usuario | Contraseña | Rol | Nombre | Vista principal |
| :--- | :--- | :--- | :--- | :--- |
| `doctor.garcia` | `secret123` | `DOCTOR` | Dr. Carlos García | Módulos médicos |
| `paciente.perez` | `secret123` | `PATIENT` | Juan Pérez Gómez | Módulos de paciente |
| `admision.lopez` | `secret123` | `ADMISSION` | Ana López Martín | Módulos de admisión (alta de pacientes) |
| `admin.sistema` | `admin123` | `ADMIN` | Administrador General | Módulos de administración |

---

## 🔍 4. Batería de Pruebas Manuales (Paso a Paso)

Arranca primero el servidor (`mvn spring-boot:run -pl servidor -Pdev` o el comando indicado en `servidor/README.md`) y después el cliente.

### 4.1 CU-COM-01 · Autenticación e inicio de sesión

#### Prueba 1: Validación local de campos vacíos (Flujo 3a)
1. Deja el usuario y/o la contraseña vacíos y pulsa **Iniciar Sesión**.
2. **Resultado esperado:** aparece el aviso *"Por favor, introduzca su usuario y su contraseña."* y **no** se realiza ninguna petición HTTP.

#### Prueba 2: Alternancia de visibilidad de contraseña
1. Escribe en el campo de contraseña y pulsa **Mostrar**.
2. **Resultado esperado:** el texto se hace visible y el botón cambia a **Ocultar**; al pulsarlo de nuevo se enmascara.

#### Prueba 3: Credenciales erróneas (Flujo 4a — HTTP 401)
1. Introduce `doctor.garcia` con una contraseña incorrecta.
2. **Resultado esperado:** el botón muestra *"Verificando..."*, el campo se deshabilita y, al responder el servidor, aparece *"Credenciales no válidas. Compruebe usuario y contraseña."*; la contraseña se vacía y el usuario se conserva.

#### Prueba 4: Cuenta bloqueada o inactiva (Flujo 5a — HTTP 403)
1. Usa una cuenta deshabilitada en el servidor.
2. **Resultado esperado:** aviso ámbar *"Su cuenta se encuentra inactiva o bloqueada. Contacte con soporte."* (requiere una cuenta bloqueada en el backend; no existe en el perfil `dev`).

#### Prueba 5: Inicio de sesión correcto (Flujo principal — HTTP 200)
1. Introduce `doctor.garcia` / `secret123` y pulsa **Iniciar Sesión**.
2. **Resultado esperado:**
   - Se abre la vista principal con el nombre, el rol `Médico · DOCTOR` y los módulos propios del rol.
   - La ventana de login se cierra.
   - El JWT queda guardado cifrado en `%LOCALAPPDATA%\Radiodiagnostico\session.dat` (Windows). `session.key` contiene la clave AES de 256 bits.

#### Prueba 6: Restauración de sesión y cierre de sesión
1. Cierra la aplicación y vuelve a abrirla sin que caduque el token.
2. **Resultado esperado:** se abre directamente la vista principal, sin pedir credenciales.
3. Pulsa **Cerrar sesión**.
4. **Resultado esperado:** se elimina `session.dat` y se vuelve al formulario de login.

#### Prueba 7: Error de conectividad
1. Detén el servidor y pulsa **Iniciar Sesión**.
2. **Resultado esperado:** *"Error de conectividad: No es posible conectar con el servidor hospitalario."*; el formulario vuelve a estar operativo.

#### Prueba 8: No exposición del token en disco
1. Tras un login correcto, abre `session.dat` con un editor hexadecimal o ejecuta:
   ```powershell
   Select-String -Path "$env:LOCALAPPDATA\Radiodiagnostico\session.dat" -Pattern "eyJ"
   ```
2. **Resultado esperado:** no aparece el JWT ni el nombre o rol en claro; solo bytes cifrados.

### 4.2 CU-ADM-01 · Dar de alta a un paciente

Requiere el servidor con `POST /api/v1/patients` disponible. Inicia sesión como `admision.lopez` / `secret123`. Datos válidos de ejemplo: DNI `12345678Z`, SIP `1234567890`, Nombre `Ana`, Apellidos `López Martín`, Fecha `1990-05-17`, Género `Femenino`.

#### Prueba 9: Acceso al alta desde el módulo de pacientes
1. En la vista principal, localiza la tarjeta **Maestro de pacientes**.
2. **Resultado esperado:** la tarjeta muestra el botón **Dar de alta paciente** (el resto de módulos siguen con *"Próximamente"*). Al pulsarlo se abre el diálogo modal **Alta de paciente**. Con `doctor.garcia`, `paciente.perez` o `admin.sistema` no aparece ningún botón de alta.

#### Prueba 10: Validación local de campos obligatorios (Flujo alternativo — datos incompletos)
1. Con el formulario vacío, pulsa **Registrar paciente**.
2. **Resultado esperado:** se marcan en rojo, con su mensaje bajo el campo, DNI, SIP, Nombre, Apellidos, Fecha de nacimiento y Género; el foco pasa al primer campo con error y **no** se realiza ninguna petición HTTP.

#### Prueba 11: Validación local de formatos
1. Introduce DNI `1234`, fecha `17/05/1990`, correo `no-es-un-correo` y teléfono `abc`, y pulsa **Registrar paciente**.
2. **Resultado esperado:** *"El DNI no tiene un formato válido..."*, *"La fecha de nacimiento debe ser una fecha real con el formato AAAA-MM-DD."*, *"El correo electrónico no tiene un formato válido."* y *"El teléfono no tiene un formato válido."*. Repite con una fecha futura: *"La fecha de nacimiento debe ser anterior a hoy."*
3. Al escribir de nuevo en un campo, su error desaparece.

#### Prueba 12: Botón Limpiar
1. Rellena varios campos, provoca algún error y pulsa **Limpiar**.
2. **Resultado esperado:** todos los campos quedan vacíos, el género vuelve a *"Seleccione género"* y desaparecen errores y avisos, sin llamar al servidor.

#### Prueba 13: Alta correcta (Flujo principal — HTTP 201)
1. Rellena los datos válidos y pulsa **Registrar paciente**.
2. **Resultado esperado:** el botón muestra *"Registrando..."* y los campos se deshabilitan; al responder el servidor aparece el aviso verde *"Paciente registrado correctamente."*, el formulario se vacía y queda listo para otra alta.

#### Prueba 14: Paciente duplicado (Flujo alternativo — HTTP 409)
1. Repite el alta con el mismo DNI (o SIP) que el de la prueba 13.
2. **Resultado esperado:** aviso ámbar *"Ya existe un paciente registrado con ese DNI o SIP."*; los datos escritos se conservan para poder corregirlos.

#### Prueba 15: Rechazo de validación del servidor (HTTP 400)
1. Introduce un dato que el cliente acepte pero el servidor rechace (por ejemplo, un SIP con un formato que el servidor no admita).
2. **Resultado esperado:** el mensaje del servidor aparece bajo el campo correspondiente (o como aviso general si no indica el campo) y el formulario vuelve a estar operativo.

#### Prueba 16: Error de conectividad
1. Detén el servidor y pulsa **Registrar paciente** con datos válidos.
2. **Resultado esperado:** *"Error de conectividad: No es posible conectar con el servidor hospitalario."*; el formulario vuelve a estar operativo con los datos intactos.

---

## 🗂️ 5. Estructura del Módulo

```text
cliente-desktop/
├── pom.xml
└── src/
    ├── main/java/es/uclm/esi/iso2/c5/cliente/
    │   ├── DesktopApplication.java        # Punto de entrada y composición de dependencias
    │   ├── config/AppConfig.java          # URL base, timeouts y endpoints (login, pacientes)
    │   ├── model/                         # AuthResponse, LoginRequest, SessionToken, UserRole, JwtUtils,
    │   │                                  # CreatePatientRequest, PatientResponse, Gender
    │   ├── net/                           # AuthApiClient, HttpAuthApiClient, AuthException,
    │   │                                  # PatientApiClient, HttpPatientApiClient, PatientApiException
    │   ├── security/                      # TokenStore, EncryptedFileTokenStore
    │   ├── controller/                    # LoginController (CU-COM-01),
    │   │                                  # PatientRegistrationDesktopController (CU-ADM-01)
    │   └── ui/                            # LoginView, SwingLoginView, MainFrame, AppNavigator, tema,
    │                                      # PatientRegistrationView, PatientRegistrationDialog
    ├── main/resources/images/
    │   └── hospital-icon.png              # Icono de la aplicación (PNG escalable)
    └── test/java/es/uclm/esi/iso2/c5/cliente/  # Pruebas JUnit 6
```

### Trazabilidad con los diagramas BCE

#### CU-COM-01

| Elemento BCE | Implementación |
| :--- | :--- |
| Frontera `LoginView` | `ui/LoginView.java` + `ui/SwingLoginView.java` |
| Control `LoginController` | `controller/LoginController.java` |
| Entidad `SessionToken` / `UserRole` | `model/SessionToken.java`, `model/UserRole.java` |
| Servicio HTTP | `net/HttpAuthApiClient.java` |
| Persistencia de sesión | `security/EncryptedFileTokenStore.java` |
| Navegación | `ui/Navigator.java` + `ui/AppNavigator.java` |

#### CU-ADM-01

| Elemento BCE / diseño | Implementación |
| :--- | :--- |
| Frontera `PatientBoundary` (`PatientRegistrationDialog`) | `ui/PatientRegistrationView.java` + `ui/PatientRegistrationDialog.java` |
| Control `PatientRegistrationControl` (`PatientRegistrationDesktopController`) | `controller/PatientRegistrationDesktopController.java` (`submit`, validación local, traducción de resultados) |
| `CreatePatientRequest` / `PatientResponse` (DTO del servidor) | `model/CreatePatientRequest.java`, `model/PatientResponse.java` |
| Servicio HTTP (`POST /api/v1/patients`) | `net/PatientApiClient.java`, `net/HttpPatientApiClient.java`, `net/PatientApiException.java` |
| Punto de acceso (rol `ADMISSION`, módulo *Maestro de pacientes*) | `ui/MainFrame.java` (`ModuleAction`) + `ui/AppNavigator.java` |

---

## 🔐 6. Seguridad y Limitaciones Conocidas

* **Cifrado en reposo:** la sesión se guarda con **AES-256-GCM** (IV aleatorio de 12 bytes y etiqueta de 128 bits). Nunca se escribe el JWT en claro.
* **Ubicación:** `%LOCALAPPDATA%\Radiodiagnostico` (Windows), `~/Library/Application Support/Radiodiagnostico` (macOS) o `$XDG_DATA_HOME/radiodiagnostico` / `~/.local/share/radiodiagnostico` (Linux).
* **Permisos:** se aplican permisos `rw-------` en POSIX y una ACL solo para el propietario en Windows (mejor esfuerzo).
* **Limitación principal:** la clave AES se almacena junto al dato cifrado bajo el mismo usuario. Sin un almacén del sistema operativo (**DPAPI** en Windows, **Keychain** en macOS, **libsecret** en Linux), una aplicación maliciosa ejecutada con la misma cuenta podría leer ambos ficheros. Para producción se recomienda sustituir `EncryptedFileTokenStore` por el almacén nativo del SO.
* **Firma del JWT:** el cliente **no verifica la firma**; solo lee `iat`/`exp` para descartar sesiones caducadas. La validación criptográfica es responsabilidad exclusiva del servidor.
* **Transporte:** el valor por defecto usa `http://localhost:8080` para desarrollo. En despliegues reales debe configurarse una URL `https://` con un certificado de confianza.
* **Revocación:** al ser JWT sin estado, no hay revocación inmediata antes de `exp`; el cierre de sesión solo borra el token local.
* **Autorización del alta de pacientes (CU-ADM-01):** el botón solo se muestra al rol `ADMISSION`, pero es una comodidad de interfaz. La autorización real la hace el servidor (HTTP 403 para otros roles).
* **Datos personales de pacientes:** el cliente no los guarda en disco ni los escribe en trazas; solo viajan en el cuerpo de la petición `POST /api/v1/patients`, junto con el JWT en la cabecera `Authorization: Bearer`.
* **Validación local:** es una ayuda inmediata al usuario, no una garantía. El servidor revalida todo y sus errores por campo (HTTP 400) se muestran en el formulario.

---

## 🛠️ 7. Resolución de Problemas

| Síntoma | Causa probable | Solución |
| :--- | :--- | :--- |
| *"Error de conectividad..."* | Servidor detenido o URL incorrecta | Arranca `servidor` y revisa `api.baseUrl` en el fichero de configuración del usuario. |
| *"No se pudo almacenar la sesión de forma segura..."* | Directorio de datos sin permisos de escritura | Revisa permisos de `%LOCALAPPDATA%\Radiodiagnostico` o define un perfil de usuario con escritura. |
| La ventana no aparece en Linux | Sin entorno gráfico o `DISPLAY` | Ejecuta el cliente en una sesión gráfica o con `xvfb-run` para pruebas de humo. |
| *"La configuración del servidor no es válida"* | URL sin `http(s)`/host o timeout no numérico | Corrige el fichero `config.properties`, la propiedad o la variable de entorno. |
| No aparece el botón **Dar de alta paciente** | La sesión no es de rol `ADMISSION` | Inicia sesión con `admision.lopez`. |
| *"Su sesión no es válida o ha caducado..."* al registrar | JWT caducado o rechazado por el servidor (HTTP 401) | Cierra sesión y vuelve a iniciarla. |
| *"No tiene permisos para dar de alta pacientes."* | El servidor devolvió HTTP 403 para el rol de la sesión | Usa un usuario con rol `ADMISSION`. |
| *"Ya existe un paciente registrado con ese DNI o SIP."* | Paciente duplicado (HTTP 409) | Comprueba el DNI y el SIP; si ya existe, no hace falta darlo de alta. |
| El servidor rechaza el género o un campo que el cliente acepta | El contrato de `POST /api/v1/patients` difiere del cliente | Revisa `model/Gender.java` (códigos de género) y las reglas de `controller/PatientRegistrationDesktopController.java` frente a `CreatePatientRequest` del servidor. |

---

## 🧭 8. Convenciones de Código

* **Salida única:** los métodos que devuelven un valor tienen como máximo un `return`, situado al final. Los métodos `void` no usan `return` anticipado.
* **Sin saltos abruptos:** no se utilizan `break` ni `continue` dentro de bucles.
* **Abstracciones en las fronteras:** los controladores dependen de `LoginView`, `PatientRegistrationView`, `AuthApiClient`, `PatientApiClient`, `TokenStore` y `Navigator`, no de implementaciones concretas.
* **Inmutabilidad:** los modelos de sesión, configuración y los DTO de pacientes son `record`. Las fechas de los DTO viajan como texto ISO-8601 para no depender de módulos adicionales de Jackson.
* **Encapsulación:** cada rol (`UserRole`) encapsula sus propios módulos, `Gender` encapsula los códigos de género y el almacén de tokens oculta los detalles de cifrado.
* **Nombres de campo únicos:** las constantes `CreatePatientRequest.FIELD_*` coinciden con los nombres JSON y se usan como claves de los errores por campo entre controlador y vista.
* **Recursos gráficos:** los iconos se cargan desde `src/main/resources/images` y se escalan en tiempo de ejecución.

---

## 🔗 Referencias

* Contrato del endpoint de login: `servidor/src/main/java/es/uclm/esi/iso2/c5/controller/AuthRestController.java`.
* Contrato del endpoint de alta de pacientes: `PatientController` del módulo `servidor` (`POST /api/v1/patients`, DTO `CreatePatientRequest` / `PatientResponse`) y ficha de CU-ADM-01 en la wiki.
* Decisiones de arquitectura y seguridad: `DECISIONS.md` (`D-005`, `D-013`, `D-020`).
* Casos de uso: issue **#16** — CU-COM-01 Autenticación e inicio de sesión; issue **#<nº del sub-issue cliente-desktop>** — CU-ADM-01 Dar de alta a un paciente.
