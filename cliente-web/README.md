# 🌐 Módulo Cliente Web - Servicio de Radiodiagnóstico

Cliente web responsive desarrollado con **HTML5 semántico, CSS3 moderno (con variables y diseño relative/nested)** y **JavaScript Vanilla orientado a objetos (OOP)**, bajo las decisiones de arquitectura `D-009`, `D-022` y `D-023`.

La aplicación se empaqueta como módulo Maven y se sirve directamente a través del servidor Spring Boot en `http://localhost:8080/`.

---

## 📋 Requisitos Previos

* **Navegador web moderno:** Google Chrome, Mozilla Firefox, Microsoft Edge o Apple Safari.
* **Java JDK 21** y **Apache Maven 3.8+** (para compilar y ejecutar el servidor que hospeda la web).
* **Node.js 18+** (necesario únicamente para la ejecución de pruebas unitarias automatizadas).

---

## 🧪 1. Ejecución de Pruebas Unitarias Automáticas

Las pruebas unitarias de JavaScript verifican la lógica de control (`LoginController`), simulando el almacenamiento en `sessionStorage` y las respuestas HTTP de la API sin dependencias de red externas:

```bash
# Desde la carpeta cliente-web/:
mvn test
```

También se pueden ejecutar directamente mediante el test runner nativo de Node.js:
```bash
node --test src/test/js/LoginController.test.js
```

---

## 🚀 2. Arranque de la Aplicación en Modo Desarrollo

Para probar el cliente web conectado con el backend y con los datos de prueba activos:

```bash
# Desde la raíz del repositorio de código (ISO26-ISO2-3C2.05):
mvn spring-boot:run -pl servidor -am -Pweb "-Dspring-boot.run.profiles=dev"
```

Una vez que el servidor indique que ha arrancado en el puerto `8080`, abre tu navegador en:
* **Desde el PC:** 👉 [http://localhost:8080/](http://localhost:8080/) (o [http://localhost:8080/index.html](http://localhost:8080/index.html))
* **Desde el móvil (misma Wi-Fi):** 👉 `http://<TU_IP_LOCAL>:8080/` (puedes obtener tu IP local ejecutando `hostname -I` en Linux).

---

## 👥 3. Credenciales de Prueba Precargadas

El perfil `dev` del servidor incluye las siguientes cuentas para probar los distintos perfiles de usuario:

| Usuario | Contraseña | Rol | Nombre | Destino de Redirección |
| :--- | :--- | :--- | :--- | :--- |
| `doctor.garcia` | `secret123` | `DOCTOR` | Dr. Carlos García | `#/doctor/dashboard` |
| `paciente.perez` | `secret123` | `PATIENT` | Juan Pérez Gómez | `#/patient/dashboard` |
| `admision.lopez` | `secret123` | `ADMISSION` | Ana López Martín | `#/admission/dashboard` |
| `admin.sistema` | `admin123` | `ADMIN` | Administrador General | `#/admin/dashboard` |

---

## 🔍 4. Batería de Pruebas Manuales (Paso a Paso)

Abre la herramienta de desarrollo del navegador (**F12**) en las pestañas **Console**, **Network** y **Application** para verificar cada escenario:

### Prueba 1: Validación local de campos vacíos (Flujo 3a)
1. Carga la página sin rellenar ningún campo (o rellena solo uno).
2. Haz clic en el botón **"Iniciar Sesión"**.
3. **Resultado esperado:**
   - Aparece un mensaje de error: *"Por favor, introduzca su usuario y su contraseña."*
   - En la pestaña **Network** se comprueba que **NO** se ha enviado ninguna petición HTTP (ahorro de llamadas de red innecesarias).

### Prueba 2: Alternancia de visibilidad de contraseña (UX)
1. Introduce texto en el campo de contraseña.
2. Pulsa el botón con el icono del ojo a la derecha del input.
3. **Resultado esperado:**
   - El campo cambia su tipo a texto visible y el icono conmuta a `visibility_off`.
   - Al volver a pulsar, se oculta de nuevo y el icono vuelve a `visibility`.

### Prueba 3: Credenciales erróneas (Flujo 4a - HTTP 401)
1. Introduce el usuario `doctor.garcia` con contraseña incorrecta (ej. `password_falsa`).
2. Haz clic en **"Iniciar Sesión"**.
3. **Resultado esperado:**
   - El botón muestra un spinner de carga y el texto *"Verificando..."* mientras espera la respuesta.
   - En la pestaña **Network** se observa la petición `POST /api/v1/auth/login` con respuesta **HTTP 401 Unauthorized**.
   - Aparece el banner rojo: *"Credenciales no válidas. Compruebe usuario y contraseña."*
   - El campo de contraseña se vacía automáticamente y recibe el foco, conservando el nombre de usuario intacto.

### Prueba 4: Inicio de sesión exitoso (Flujo Principal - HTTP 200)
1. Introduce el usuario `doctor.garcia` y contraseña `secret123`.
2. Haz clic en **"Iniciar Sesión"**.
3. **Resultado esperado:**
   - En la pestaña **Network** se observa la petición `POST /api/v1/auth/login` con código **HTTP 200 OK**.
   - En la pestaña **Application** $\rightarrow$ **Session Storage** ([http://localhost:8080](http://localhost:8080)), se comprueba que se han almacenado las claves:
     * `auth_token`: Cadena del JWT emitido por el servidor.
     * `user_role`: `"DOCTOR"`.
     * `user_name`: `"Dr. Carlos García"`.
   - La barra de direcciones del navegador actualiza la ruta al panel del rol: `#/doctor/dashboard`.

### Prueba 5: Diseño Responsive y Ergonomía Móvil (ISO/IEC 25010)
1. Pulsa el botón de emulación de dispositivos móviles en las herramientas de desarrollo (**Ctrl+Shift+M** en Chrome/Firefox).
2. Selecciona un tamaño de pantalla de smartphone (ej. iPhone SE o Pixel 7).
3. **Resultado esperado:**
   - El formulario ocupa de forma fluida el ancho de la pantalla sin barras de desplazamiento horizontal.
   - Los botones e inputs mantienen una altura táctil ergonómica ($\ge 2.75\text{rem}$ / 44px) facilitando la pulsación táctil.

### Prueba 6: Funcionamiento Offline y Cero CDNs (`D-023`)
1. En la pestaña **Network** de las herramientas de desarrollo, cambia el desplegable de velocidad a **"Offline"**.
2. Recarga la página con `Ctrl+F5` (o limpia caché).
3. **Resultado esperado:**
   - La fuente tipográfica e iconografía de Google Material Symbols carga correctamente desde `assets/fonts/material-symbols-outlined.woff2`.
   - No aparece ningún error de recurso bloqueado hacia dominios externos en la consola.

---

## 🛠️ 5. Desarrollo Frontend Aislado (Opcional)

Si necesitas maquetar o retocar estilos CSS/HTML sin necesidad de arrancar el servidor Spring Boot:

1. Abre directamente el archivo `src/main/resources/static/index.html` en tu navegador.
2. O utiliza un servidor estático local liviano desde la carpeta de recursos estáticos:
   ```bash
   cd cliente-web/src/main/resources/static
   python3 -m http.server 3000
   ```
   *(Nota: En modo estático puro sin backend, las peticiones a la API `/api/v1/auth/login` darán error de red, pero permite probar layouts, tipografías y validaciones locales).*
