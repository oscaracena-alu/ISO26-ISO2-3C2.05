# 🖥️ Módulo Cliente de Escritorio - Servicio de Radiodiagnóstico

Cliente de escritorio desarrollado en **Java 21 + Swing** para estaciones de trabajo clínicas y de admisión, bajo la decisión de arquitectura `D-005`. Implementa el caso de uso **CU-COM-01 (Autenticación e inicio de sesión)** contra la API REST del módulo `servidor`.

La interfaz sigue el patrón **BCE/MVC**: la vista depende de contratos (`LoginView`, `Navigator`), el controlador orquesta el flujo y el acceso HTTP/almacenamiento se encapsula tras interfaces sustituibles en pruebas (`AuthApiClient`, `TokenStore`).

---

## 📋 Requisitos Previos

* **Java JDK 21** (obligatorio; se usa `java.net.http.HttpClient` y `record`).
* **Apache Maven 3.8+**.
* **Servidor de desarrollo** arrancado en `http://localhost:8080` (ver `servidor/README.md`).
* Entorno gráfico disponible (Windows, macOS o Linux con servidor X/Wayland). No se requiere Node.js.

---

## 🧪 1. Ejecución de Pruebas Automáticas

Desde la **raíz del repositorio**:

```bash
mvn -pl cliente-desktop test
```

La batería cubre 55 pruebas unitarias y de integración, sin dependencias de red externas:

| Área | Clase de prueba | Qué verifica |
| :--- | :--- | :--- |
| Controlador | `LoginControllerTest` | Flujo principal, campos vacíos, 400/401/403/5xx, error de red, token caducado, fallo de persistencia, limpieza de contraseña y despacho al EDT. |
| HTTP | `HttpAuthApiClientTest` | Contrato exacto (`POST /api/v1/auth/login`, JSON, cabeceras), parseo de la respuesta y traducción de errores HTTP mediante un `HttpServer` embebido de la JDK. |
| Seguridad | `EncryptedFileTokenStoreTest` | Cifrado AES-256-GCM, ausencia del token en claro, persistencia entre instancias, manipulación, corrupción, caducidad y errores de escritura. |
| Modelo | `SessionTokenTest` | Extracción de `iat`/`exp` del JWT, caducidad, mapeo de roles y módulos por rol. |
| Configuración | `AppConfigTest` | URL base por propiedad de sistema, normalización, endpoint de login y validación de parámetros. |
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

La URL base por defecto es `http://localhost:8080`. Se puede sobrescribir sin recompilar:

```bash
# Propiedad de sistema:
java -Dradiodiagnostico.api.baseUrl=https://ris.hospital.local:8443 \
     -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar

# Variable de entorno (PowerShell):
$env:RADIODIAGNOSTICO_API_BASE_URL = "https://ris.hospital.local:8443"
java -jar cliente-desktop/target/cliente-desktop-0.1.0-SNAPSHOT.jar
```

El endpoint utilizado es siempre `<URL_BASE>/api/v1/auth/login`. Los tiempos de espera son 5 s de conexión y 15 s de petición.

---

## 👥 3. Credenciales de Prueba Precargadas

Con el perfil `dev` del servidor:

| Usuario | Contraseña | Rol | Nombre | Vista principal |
| :--- | :--- | :--- | :--- | :--- |
| `doctor.garcia` | `secret123` | `DOCTOR` | Dr. Carlos García | Módulos médicos |
| `paciente.perez` | `secret123` | `PATIENT` | Juan Pérez Gómez | Módulos de paciente |
| `admision.lopez` | `secret123` | `ADMISSION` | Ana López Martín | Módulos de admisión |
| `admin.sistema` | `admin123` | `ADMIN` | Administrador General | Módulos de administración |

---

## 🔍 4. Batería de Pruebas Manuales (Paso a Paso)

Arranca primero el servidor (`mvn spring-boot:run -pl servidor -Pdev` o el comando indicado en `servidor/README.md`) y después el cliente.

### Prueba 1: Validación local de campos vacíos (Flujo 3a)
1. Deja el usuario y/o la contraseña vacíos y pulsa **Iniciar Sesión**.
2. **Resultado esperado:** aparece el aviso *"Por favor, introduzca su usuario y su contraseña."* y **no** se realiza ninguna petición HTTP.

### Prueba 2: Alternancia de visibilidad de contraseña
1. Escribe en el campo de contraseña y pulsa **Mostrar**.
2. **Resultado esperado:** el texto se hace visible y el botón cambia a **Ocultar**; al pulsarlo de nuevo se enmascara.

### Prueba 3: Credenciales erróneas (Flujo 4a — HTTP 401)
1. Introduce `doctor.garcia` con una contraseña incorrecta.
2. **Resultado esperado:** el botón muestra *"Verificando..."*, el campo se deshabilita y, al responder el servidor, aparece *"Credenciales no válidas. Compruebe usuario y contraseña."*; la contraseña se vacía y el usuario se conserva.

### Prueba 4: Cuenta bloqueada o inactiva (Flujo 5a — HTTP 403)
1. Usa una cuenta deshabilitada en el servidor.
2. **Resultado esperado:** aviso ámbar *"Su cuenta se encuentra inactiva o bloqueada. Contacte con soporte."* (requiere una cuenta bloqueada en el backend; no existe en el perfil `dev`).

### Prueba 5: Inicio de sesión correcto (Flujo principal — HTTP 200)
1. Introduce `doctor.garcia` / `secret123` y pulsa **Iniciar Sesión**.
2. **Resultado esperado:**
   - Se abre la vista principal con el nombre, el rol `Médico · DOCTOR` y los módulos propios del rol.
   - La ventana de login se cierra.
   - El JWT queda guardado cifrado en `%LOCALAPPDATA%\Radiodiagnostico\session.dat` (Windows). `session.key` contiene la clave AES de 256 bits.

### Prueba 6: Restauración de sesión y cierre de sesión
1. Cierra la aplicación y vuelve a abrirla sin que caduque el token.
2. **Resultado esperado:** se abre directamente la vista principal, sin pedir credenciales.
3. Pulsa **Cerrar sesión**.
4. **Resultado esperado:** se elimina `session.dat` y se vuelve al formulario de login.

### Prueba 7: Error de conectividad
1. Detén el servidor y pulsa **Iniciar Sesión**.
2. **Resultado esperado:** *"Error de conectividad: No es posible conectar con el servidor hospitalario."*; el formulario vuelve a estar operativo.

### Prueba 8: No exposición del token en disco
1. Tras un login correcto, abre `session.dat` con un editor hexadecimal o ejecuta:
   ```powershell
   Select-String -Path "$env:LOCALAPPDATA\Radiodiagnostico\session.dat" -Pattern "eyJ"
   ```
2. **Resultado esperado:** no aparece el JWT ni el nombre o rol en claro; solo bytes cifrados.

---

## 🗂️ 5. Estructura del Módulo

```text
cliente-desktop/
├── pom.xml
└── src/
    ├── main/java/es/uclm/esi/iso2/c5/cliente/
    │   ├── DesktopApplication.java        # Punto de entrada y composición de dependencias
    │   ├── config/AppConfig.java          # URL base, timeouts y endpoint de login
    │   ├── model/                         # AuthResponse, LoginRequest, SessionToken, UserRole, JwtUtils
    │   ├── net/                           # AuthApiClient, HttpAuthApiClient, AuthException
    │   ├── security/                      # TokenStore, EncryptedFileTokenStore
    │   ├── controller/LoginController.java # Flujo de CU-COM-01 y mapeo de errores
    │   └── ui/                            # LoginView, SwingLoginView, MainFrame, AppNavigator, tema
    ├── main/resources/images/
    │   └── hospital-icon.png              # Icono de la aplicación (PNG escalable)
    └── test/java/es/uclm/esi/iso2/c5/cliente/  # Pruebas JUnit 6
```

### Trazabilidad con el diagrama BCE

| Elemento BCE | Implementación |
| :--- | :--- |
| Frontera `LoginView` | `ui/LoginView.java` + `ui/SwingLoginView.java` |
| Control `LoginController` | `controller/LoginController.java` |
| Entidad `SessionToken` / `UserRole` | `model/SessionToken.java`, `model/UserRole.java` |
| Servicio HTTP | `net/HttpAuthApiClient.java` |
| Persistencia de sesión | `security/EncryptedFileTokenStore.java` |
| Navegación | `ui/Navigator.java` + `ui/AppNavigator.java` |

---

## 🔐 6. Seguridad y Limitaciones Conocidas

* **Cifrado en reposo:** la sesión se guarda con **AES-256-GCM** (IV aleatorio de 12 bytes y etiqueta de 128 bits). Nunca se escribe el JWT en claro.
* **Ubicación:** `%LOCALAPPDATA%\Radiodiagnostico` (Windows), `~/Library/Application Support/Radiodiagnostico` (macOS) o `$XDG_DATA_HOME/radiodiagnostico` / `~/.local/share/radiodiagnostico` (Linux).
* **Permisos:** se aplican permisos `rw-------` en POSIX y una ACL solo para el propietario en Windows (mejor esfuerzo).
* **Limitación principal:** la clave AES se almacena junto al dato cifrado bajo el mismo usuario. Sin un almacén del sistema operativo (**DPAPI** en Windows, **Keychain** en macOS, **libsecret** en Linux), una aplicación maliciosa ejecutada con la misma cuenta podría leer ambos ficheros. Para producción se recomienda sustituir `EncryptedFileTokenStore` por el almacén nativo del SO.
* **Firma del JWT:** el cliente **no verifica la firma**; solo lee `iat`/`exp` para descartar sesiones caducadas. La validación criptográfica es responsabilidad exclusiva del servidor.
* **Transporte:** el valor por defecto usa `http://localhost:8080` para desarrollo. En despliegues reales debe configurarse una URL `https://` con un certificado de confianza.
* **Revocación:** al ser JWT sin estado, no hay revocación inmediata antes de `exp`; el cierre de sesión solo borra el token local.

---

## 🛠️ 7. Resolución de Problemas

| Síntoma | Causa probable | Solución |
| :--- | :--- | :--- |
| *"Error de conectividad..."* | Servidor detenido o URL incorrecta | Arranca `servidor` y revisa `radiodiagnostico.api.baseUrl`. |
| *"No se pudo almacenar la sesión de forma segura..."* | Directorio de datos sin permisos de escritura | Revisa permisos de `%LOCALAPPDATA%\Radiodiagnostico` o define un perfil de usuario con escritura. |
| La ventana no aparece en Linux | Sin entorno gráfico o `DISPLAY` | Ejecuta el cliente en una sesión gráfica o con `xvfb-run` para pruebas de humo. |
| *"La configuración del servidor no es válida"* | URL sin `http(s)` o sin host | Corrige la propiedad/variable de entorno. |

---

## 🧭 8. Convenciones de Código

* **Salida única:** los métodos que devuelven un valor tienen como máximo un `return`, situado al final. Los métodos `void` no usan `return` anticipado.
* **Sin saltos abruptos:** no se utilizan `break` ni `continue` dentro de bucles.
* **Abstracciones en las fronteras:** el controlador depende de `LoginView`, `AuthApiClient`, `TokenStore` y `Navigator`, no de implementaciones concretas.
* **Inmutabilidad:** los modelos de sesión y configuración son `record` validados en su constructor.
* **Encapsulación:** cada rol (`UserRole`) encapsula sus propios módulos y el almacén de tokens oculta los detalles de cifrado.
* **Recursos gráficos:** los iconos se cargan desde `src/main/resources/images` y se escalan en tiempo de ejecución.

---

## 🔗 Referencias

* Contrato del endpoint: `servidor/src/main/java/es/uclm/esi/iso2/c5/controller/AuthRestController.java`.
* Decisiones de arquitectura y seguridad: `DECISIONS.md` (`D-005`, `D-013`, `D-020`).
* Caso de uso: issue **#16** — CU-COM-01 Autenticación e inicio de sesión.
