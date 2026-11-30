# 🖥️ Módulo Servidor - Servicio de Radiodiagnóstico

Backend desarrollado con **Spring Boot 3.3** sobre **Java 21**, siguiendo una arquitectura MVC desacoplada, persistencia JPA con base de datos relacional H2 y autenticación sin estado mediante **JSON Web Tokens (JWT)**.

---

## 📋 Requisitos Previos

* **Java JDK 21** o superior.
* **Apache Maven 3.8+**.

---

## 🧪 1. Compilación y Ejecución de Pruebas (Testing)

Las pruebas unitarias y de integración se ejecutan de forma aislada sobre una base de datos volátil en memoria RAM (`src/test/resources/application.properties`), sin modificar los datos del servidor real:

```bash
# Desde la carpeta servidor/:
mvn clean test

# O desde la raíz del repositorio de código:
mvn clean test -pl servidor
```

---

## 🚀 2. Ejecución del Servidor en Modo Desarrollo (`dev`)

El modo desarrollo activa las **fixtures de prueba** y habilita la **consola web H2** para depurar:

```bash
# Opción A: Ejecutar SOLO el servidor (backend puro API REST):
mvn spring-boot:run -pl servidor "-Dspring-boot.run.profiles=dev"

# Opción B: Ejecutar el servidor sirviendo TAMBIÉN el cliente-web (perfil -Pweb):
mvn spring-boot:run -pl servidor -am -Pweb "-Dspring-boot.run.profiles=dev"
```

* **Puerto del servidor:** [http://localhost:8080](http://localhost:8080)
* **Persistencia:** Los datos se guardan de forma permanente en `./data/radiodiagnostico.mv.db`.

### 👥 Usuarios de Prueba Precargados (Fixtures)

| Usuario | Contraseña | Rol | Nombre |
| :--- | :--- | :--- | :--- |
| `doctor.garcia` | `secret123` | `DOCTOR` | Dr. Carlos García |
| `paciente.perez` | `secret123` | `PATIENT` | Juan Pérez Gómez |
| `admision.lopez` | `secret123` | `ADMISSION` | Ana López Martín |
| `admin.sistema` | `admin123` | `ADMIN` | Administrador General |

---

## 🔍 3. Acceso a la Consola de Base de Datos H2 (Solo en modo `dev`)

Abre en tu navegador web:
👉 [http://localhost:8080/h2-console](http://localhost:8080/h2-console)

Configura los parámetros de conexión:
* **Saved Settings:** `Generic H2 (Embedded)`
* **Setting Name:** `Generic H2 (Embedded)`
* **Driver Class:** `org.h2.Driver`
* **JDBC URL:** `jdbc:h2:file:./data/radiodiagnostico`
* **User Name:** `sa`
* **Password:** *(dejar vacío)*

### Consultas SQL útiles:
```sql
-- Ver usuarios registrados y estado de sus cuentas
SELECT id, username, full_name, role, account_status, failed_attempts FROM users;

-- Consultar el registro inmutable de auditoría de accesos
SELECT id, timestamp, username, event_type, success, details FROM audit_logs ORDER BY timestamp DESC;
```

---

## 🌐 4. Cómo Probar el Endpoint de Autenticación (`CU-COM-01`)

### Opción A: Desde la Terminal con `curl`

**1. Login Exitoso (200 OK):**
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "doctor.garcia", "password": "secret123"}'
```

**2. Credenciales Erróneas (401 Unauthorized):**
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "doctor.garcia", "password": "password_incorrecta"}'
```

**3. Campos vacíos (400 Bad Request):**
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "", "password": ""}'
```

---

### Opción B: Desde la Consola del Navegador (F12)

Abre cualquier pestaña en tu navegador, pulsa **F12** (pestaña *Consola*) y ejecuta:

```javascript
fetch('http://localhost:8080/api/v1/auth/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    username: 'doctor.garcia',
    password: 'secret123'
  })
})
.then(async response => {
  const data = await response.json();
  console.log(`HTTP ${response.status}:`, data);
});
```

---

## 🔒 5. Ejecución en Modo Normal / Producción

Para arrancar sin datos de prueba y con la consola H2 bloqueada por seguridad:

```bash
mvn spring-boot:run
```

O empaquetando el archivo JAR ejecutable:

```bash
mvn clean package -DskipTests
java -jar target/servidor-1.0.0-SNAPSHOT.jar
```

---

## 🔐 6. Seguridad y Gestión de Secretos en Producción

> [!WARNING]
> **Aviso de Seguridad (CWE-798):**
> La clave `jwt.secret` presente en `application.properties` es un **valor de desarrollo/académico público y no es válida para producción**.
>
> En un entorno de producción o despliegue real en VPS/Cloud:
> 1. Debe suministrarse una clave criptográfica real de al menos 256 bits generada aleatoriamente.
> 2. Se inyecta mediante la variable de entorno `JWT_SECRET` del sistema operativo:
>    ```bash
>    export JWT_SECRET="$(openssl rand -hex 32)"
>    java -jar target/servidor-1.0.0-SNAPSHOT.jar
>    ```
> 3. Spring Boot sustituye automáticamente el valor por defecto de desarrollo por la variable de entorno `${JWT_SECRET}`.

