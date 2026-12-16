# Documentación — Persona 1: autenticación, autorización y servicio de email

**Proyecto:** Sistema de Gestión de Eventos (trabajo grupal, Spring Boot)
**Autor:** Josué (Persona 1)
**Rama de GitHub:** `feature/auth-email`

---

## Índice

1. [Qué incluye mi módulo](#1-qué-incluye-mi-módulo)
2. [Estructura de archivos](#2-estructura-de-archivos)
3. [Modelo de datos](#3-modelo-de-datos)
4. [Autenticación y autorización](#4-autenticación-y-autorización)
5. [OAuth2 con Google y GitHub](#5-oauth2-con-google-y-github)
6. [Integración con MailJet](#6-integración-con-mailjet)
7. [Confirmación de cuenta y recuperación de contraseña](#7-confirmación-de-cuenta-y-recuperación-de-contraseña)
8. [Credenciales y datos de prueba](#8-credenciales-y-datos-de-prueba)
9. [Puesta en marcha](#9-puesta-en-marcha)
10. [Pruebas realizadas](#10-pruebas-realizadas)
11. [Decisiones de diseño y seguridad](#11-decisiones-de-diseño-y-seguridad)
12. [Capturas](#12-capturas)

---

## 1. Qué incluye mi módulo

| Funcionalidad | Estado |
|---|---|
| Entidad `Usuario` y gestión de roles (`ADMIN`, `USER`) | Hecho |
| Registro de usuarios | Hecho |
| Inicio y cierre de sesión tradicional | Hecho |
| Configuración de Spring Security | Hecho |
| Autenticación OAuth2 con Google | Hecho |
| Autenticación OAuth2 con GitHub | Hecho |
| Permisos para administradores, usuarios registrados e invitados | Hecho |
| Mostrar y ocultar elementos de la interfaz según permisos | Hecho |
| Información del usuario autenticado en la barra de navegación | Hecho |
| Impedir el acceso a cuentas desactivadas (formulario y OAuth2) | Hecho |
| Servicio de email reutilizable (`EmailService`) con MailJet | Hecho |
| Correo de bienvenida | Hecho |
| Correo y flujo de confirmación de cuenta | Hecho |
| Recuperación de contraseña por correo (endpoint, formulario y tokens) | Hecho |
| Datos de prueba (25 usuarios y 20 tokens) | Hecho |

---

## 2. Estructura de archivos

Todas las clases Java están en `src/main/java/com/daw/eventos/`.

```
com/daw/eventos/
├── model/
│   ├── Rol.java                      enum ADMIN, USER
│   ├── TipoToken.java                enum CONFIRMACION_EMAIL, RESET_PASSWORD
│   ├── Usuario.java                  entidad (tabla usuarios)
│   └── TokenSeguridad.java           entidad (tabla tokens_seguridad)
├── repository/
│   ├── UsuarioRepository.java
│   └── TokenSeguridadRepository.java
├── service/
│   ├── UsuarioService.java           registro, confirmación, recuperación, OAuth2
│   ├── TokenService.java             creación y validación de tokens
│   └── EmailService.java             envío de correos (MailJet)
├── config/
│   └── SecurityConfig.java           reglas de acceso, PasswordEncoder, OAuth2
├── security/
│   ├── UsuarioPrincipal.java         usuario autenticado (formulario y OAuth2)
│   ├── CustomUserDetailsService.java carga usuarios para el login por formulario
│   ├── CustomOAuth2UserService.java  procesa el login con Google y GitHub
│   └── CuentaActivaFilter.java       cierra la sesión de cuentas desactivadas
├── dto/
│   ├── RegistroDto.java
│   └── RestablecerPasswordDto.java
└── controller/
    ├── AuthController.java           /login, /registro, /confirmar
    ├── PasswordController.java       /recuperar, /restablecer
    └── UsuarioActualAdvice.java      datos del usuario para todas las plantillas
```

Plantillas Thymeleaf en `src/main/resources/templates/`:

```
templates/
├── auth/
│   ├── login.html
│   ├── registro.html
│   ├── recuperar.html
│   └── restablecer.html
└── fragments/
    └── navbar.html                   barra de navegación común
```

---

## 3. Modelo de datos

### Tabla `usuarios` (entidad `Usuario`)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | `Long` | PK autogenerada |
| `nombre`, `apellidos` | `String` | obligatorios |
| `email` | `String` | obligatorio y **único** |
| `password` | `String` | hash BCrypt; **`null`** si el usuario entra solo con Google o GitHub |
| `rol` | `Rol` | `ADMIN` o `USER`; se guarda como texto (`@Enumerated(EnumType.STRING)`) |
| `activo` | `boolean` | lo controla el administrador; por defecto `true` |
| `email_confirmado` | `boolean` | indica si verificó su correo; por defecto `false` |
| `foto_url` | `String` | opcional (foto del proveedor OAuth2) |
| `google_id`, `github_id` | `String` | únicos, opcionales |
| `fecha_registro` | `LocalDateTime` | se rellena sola antes de guardar (`@PrePersist`) |

`activo` y `email_confirmado` son independientes: el primero lo decide un administrador y el segundo depende de que el usuario confirme su correo.

### Tabla `tokens_seguridad` (entidad `TokenSeguridad`)

| Columna | Tipo | Notas |
|---|---|---|
| `id` | `Long` | PK autogenerada |
| `token_hash` | `String` | **hash SHA-256** del token (64 caracteres), único. **Nunca se guarda el token en claro** |
| `tipo` | `TipoToken` | `CONFIRMACION_EMAIL` o `RESET_PASSWORD` |
| `fecha_expiracion` | `LocalDateTime` | caducidad del token |
| `utilizado` | `boolean` | un token solo vale una vez |
| `usuario_id` | FK → `usuarios` | `@ManyToOne(fetch = LAZY)`, obligatorio |

Relación: un usuario puede tener muchos tokens (1:N).

---

## 4. Autenticación y autorización

**Autenticación** es comprobar *quién eres* (login). **Autorización** es decidir *qué puedes hacer* (permisos).

### 4.1 Tipos de usuario

| Tipo | Cómo se representa | Qué puede hacer |
|---|---|---|
| **Invitado** | Sin sesión (no es una fila de la tabla) | Consultar información pública, registrarse e iniciar sesión |
| **Usuario registrado** | `Usuario` con `rol = USER` | Además, sus inscripciones, tickets, perfil y dashboard (módulos de otros compañeros) |
| **Administrador** | `Usuario` con `rol = ADMIN` | Además, todo lo de `/admin/**` (gestión global, usuarios, auditoría) |

### 4.2 Login por formulario

1. El usuario escribe su email y su contraseña en `/login`.
2. Spring Security llama a `CustomUserDetailsService.loadUserByUsername(email)`, que busca al usuario por email (en minúsculas).
3. Se devuelve un `UsuarioPrincipal`. Spring cifra la contraseña escrita con **BCrypt** y la compara con el hash guardado. **Nunca se descifra nada.**
4. Si coincide y la cuenta está habilitada, se crea la sesión y se redirige a `/`.
5. Un usuario sin contraseña (cuenta solo de Google o GitHub) no puede entrar por formulario.

### 4.3 `UsuarioPrincipal` y el ID del usuario autenticado

`UsuarioPrincipal` es la clase que representa al usuario autenticado. Implementa **`UserDetails`** (login por formulario) y **`OAuth2User`** (Google y GitHub), de modo que **un único objeto sirve para los dos tipos de login**.

Es el **mecanismo único para conocer el ID del usuario autenticado**, que es el contrato que necesitan los demás módulos:

```java
@GetMapping("/mis-tickets")
public String misTickets(@AuthenticationPrincipal UsuarioPrincipal principal) {
    Long usuarioId = principal.getId();
    ...
}
```

> **No se debe asumir que `Authentication.getName()` es el email.** En `UsuarioPrincipal`, `getName()` devuelve el ID interno.

El rol se expone como autoridad `ROLE_ADMIN` o `ROLE_USER`.

### 4.4 Reglas de acceso (`SecurityConfig`)

Las reglas se evalúan **de arriba abajo** y gana la primera que coincide.

| Ruta | Quién puede entrar |
|---|---|
| `/`, `/login`, `/registro`, `/confirmar`, `/recuperar`, `/restablecer`, `/error`, `/css/**`, `/js/**`, `/img/**` | Todos (incluidos invitados) |
| `/admin/**` | Solo `ADMIN` (un `USER` recibe **403**) |
| Cualquier otra ruta | Usuario autenticado |

Otras medidas:

- **CSRF activado.** Los formularios usan `th:action`, que añade el token automáticamente.
- **El cierre de sesión es `POST /logout`** (un formulario con botón, no un enlace).
- Contraseñas con **BCrypt** (`BCryptPasswordEncoder`).

### 4.5 Cuentas desactivadas y emails sin confirmar

Una cuenta solo puede entrar si está **activa** y su **email está confirmado**:

- **Login por formulario:** `UsuarioPrincipal.isEnabled()` devuelve `activo && emailConfirmado`. Si es `false`, Spring rechaza el login.
- **Login con Google o GitHub:** `CustomOAuth2UserService` comprueba `activo` y rechaza el login si la cuenta está desactivada (Spring no hace esta comprobación solo en OAuth2).
- **Sesiones ya abiertas:** `CuentaActivaFilter` se ejecuta **en cada petición** de un usuario con sesión, consulta si su cuenta sigue activa y, si no lo está, **cierra la sesión** y redirige a `/login?desactivada`. Así funciona aunque la cuenta se desactive desde cualquier sitio (incluso directamente en la base de datos).

El mensaje de error del login es **genérico a propósito** («Email o contraseña incorrectos, cuenta desactivada o email sin confirmar») para no revelar qué emails están registrados.

### 4.6 Mostrar y ocultar elementos según permisos

`UsuarioActualAdvice` es un `@ControllerAdvice` que añade dos variables al modelo de **todas** las páginas:

| Variable | Contenido |
|---|---|
| `usuarioNombre` | Nombre completo del usuario, o `null` si es invitado |
| `esAdmin` | `true` si tiene `ROLE_ADMIN` |

La barra (`fragments/navbar.html`) las usa con `th:if`:

| Situación | Qué muestra la barra |
|---|---|
| Invitado | «Iniciar sesión» y «Registrarse» |
| Usuario registrado | Su nombre y «Cerrar sesión» |
| Administrador | Además, el enlace «Administración» |

Para incluir la barra en una página:

```html
<div th:replace="~{fragments/navbar :: navbar}"></div>
```

> **Ocultar un enlace no es seguridad.** Si un usuario normal escribe `/admin` a mano, lo que lo detiene es la regla de `SecurityConfig` (403), no la barra. La barra solo evita confundir al usuario. Las plantillas no sustituyen los controles de permisos del servidor.

### 4.7 Rutas de mi módulo

| Método y ruta | Qué hace |
|---|---|
| `GET /login` | Formulario de inicio de sesión |
| `POST /login` | Lo gestiona Spring Security |
| `POST /logout` | Cierra la sesión |
| `GET /registro` · `POST /registro` | Formulario y alta de usuario |
| `GET /confirmar?token=...` | Confirma el email de la cuenta |
| `GET /recuperar` · `POST /recuperar` | Pide el enlace de recuperación |
| `GET /restablecer?token=...` · `POST /restablecer` | Formulario y cambio de contraseña |
| `GET /oauth2/authorization/google` y `/github` | Inicia el login con el proveedor (Spring) |
| `GET /login/oauth2/code/google` y `/github` | Vuelta desde el proveedor (Spring) |

### 4.8 Registro de usuarios

1. El formulario `/registro` se valida con `RegistroDto`: nombre y apellidos obligatorios, email válido, contraseña de **mínimo 8 caracteres** y que las dos contraseñas coincidan.
2. `UsuarioService.registrar` pone el email en minúsculas y comprueba que no exista ya.
3. Se guarda el usuario con la contraseña cifrada (BCrypt), `rol = USER`, `activo = true` y `email_confirmado = false`.
4. Se envían el correo de **bienvenida** y el de **confirmación**.
5. Se redirige a `/login?registrado`.

Se usa un **DTO** en lugar de la entidad para que el usuario no pueda enviar campos como `rol` o `activo`. El nombre se escapa (`HtmlUtils.htmlEscape`) antes de ponerlo en el correo HTML.

---

## 5. OAuth2 con Google y GitHub

### 5.1 Cómo funciona

1. El usuario pulsa «Continuar con Google» o «Continuar con GitHub» en `/login`.
2. Spring lo redirige al proveedor, que comprueba su identidad y le pide permiso.
3. El proveedor devuelve al usuario a `/login/oauth2/code/{proveedor}`.
4. Spring descarga los datos del usuario (id, nombre, email, foto) y llama a `CustomOAuth2UserService`.
5. Mi código busca o crea el `Usuario` en la base de datos y deja la sesión iniciada con un `UsuarioPrincipal`.

La aplicación **nunca recibe la contraseña** del usuario: la comprueba el proveedor. Por eso estos usuarios se guardan con `password = null`.

### 5.2 Qué hace `UsuarioService.procesarOAuth`

| Caso | Qué ocurre |
|---|---|
| **Ya entró antes** con ese proveedor (`google_id` o `github_id` ya guardado) | Se usa ese usuario, sin crear otro |
| **Existe una cuenta con el mismo email** y el proveedor dice que el email está **verificado** | Se **vincula**: se guarda el id del proveedor en la cuenta existente. Si esa cuenta no tenía el email confirmado, se confirma y **se anula su contraseña** |
| **Cuenta nueva** | Se crea con `rol = USER`, `email_confirmado = true`, `password = null`, y se envía el correo de bienvenida |
| **Email ausente o no verificado** | Se rechaza el login (`email_no_verificado`) |
| **Cuenta desactivada** (`activo = false`) | Se rechaza el login (`cuenta_desactivada`) |

Cuando algo falla, el usuario vuelve a `/login?errorOauth` con un aviso.

**Por qué se anula la contraseña al vincular una cuenta no confirmada:** si alguien registrara por formulario el email de otra persona sin confirmarlo, y esa persona entrara luego con Google, el primero seguiría teniendo una contraseña válida para esa cuenta. Al vincular, esa contraseña se borra.

### 5.3 Particularidades de cada proveedor

| | Google | GitHub |
|---|---|---|
| Scopes | `profile,email` | `read:user,user:email` |
| Identificador | `sub` | `id` |
| Nombre | `given_name` y `family_name` | `name` (o `login` si no hay nombre) |
| Email | `email`, con `email_verified` | El email puede ser privado: se consulta `https://api.github.com/user/emails` y se usa el email **principal y verificado** |
| Foto | `picture` | `avatar_url` |

En Google **se omite el scope `openid`** a propósito: con `openid`, Spring usaría otro servicio (el de OpenID Connect) y haría falta un segundo servicio de usuario. Sin él se usa OAuth2 normal y basta uno solo para los dos proveedores.

### 5.4 Configuración en GitHub

1. GitHub → **Settings → Developer settings → OAuth Apps → New OAuth App**.
2. **Homepage URL:** `http://localhost:8080`
3. **Redirect URI** (en la sección *Redirect URIs*): `http://localhost:8080/login/oauth2/code/github`
4. Crear la app, copiar el **Client ID** y generar un **Client secret** (solo se muestra una vez).

### 5.5 Configuración en Google

1. En `console.cloud.google.com`, crear un proyecto.
2. En **Google Auth Platform**, configurar la pantalla de consentimiento: nombre de la app, correo de asistencia, público **Externo**.
3. Mientras la app esté en modo prueba, solo pueden entrar las cuentas añadidas en **Público → Usuarios de prueba**.
4. En **Clientes → Crear cliente**: tipo **Aplicación web** y, en *URI de redireccionamiento autorizados*, `http://localhost:8080/login/oauth2/code/google`.
5. Copiar el **ID de cliente** y el **secreto**.

### 5.6 Propiedades y variables de entorno

En `application.properties` (los valores salen de variables de entorno, **nunca se escriben las claves**):

```properties
spring.security.oauth2.client.registration.google.client-id=${GOOGLE_CLIENT_ID:no-configurado}
spring.security.oauth2.client.registration.google.client-secret=${GOOGLE_CLIENT_SECRET:no-configurado}
spring.security.oauth2.client.registration.google.scope=profile,email
spring.security.oauth2.client.registration.github.client-id=${GITHUB_CLIENT_ID:no-configurado}
spring.security.oauth2.client.registration.github.client-secret=${GITHUB_CLIENT_SECRET:no-configurado}
spring.security.oauth2.client.registration.github.scope=read:user,user:email
```

| Variable (`.env`) | Para qué |
|---|---|
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Credenciales del cliente de Google |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | Credenciales de la app de GitHub |

El valor por defecto `no-configurado` hace que **la aplicación arranque aunque falten las claves** (Spring no arranca si el `client-id` está vacío). En ese caso solo falla el botón del proveedor correspondiente.

---

## 6. Integración con MailJet

Se usa el **servidor SMTP de MailJet** a través de Spring Mail (`spring-boot-starter-mail`).

### 6.1 Configuración en MailJet

1. Crear una cuenta en mailjet.com.
2. Obtener la **API Key** y la **Secret Key** (menú superior **API**).
3. En **Remitentes y dominios**, añadir y **validar** la dirección desde la que se enviarán los correos (se confirma con un enlace que MailJet envía a esa dirección). **Si el remitente no está validado, MailJet no envía el correo.**

### 6.2 Propiedades y variables

```properties
spring.mail.host=in-v3.mailjet.com
spring.mail.port=587
spring.mail.username=${MAILJET_API_KEY:}
spring.mail.password=${MAILJET_SECRET_KEY:}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
app.mail.remitente=${MAILJET_SENDER:}
app.base-url=${APP_BASE_URL:http://localhost:8080}
```

| Variable (`.env`) | Para qué |
|---|---|
| `MAILJET_API_KEY` | Usuario SMTP (la API Key) |
| `MAILJET_SECRET_KEY` | Contraseña SMTP (la Secret Key) |
| `MAILJET_SENDER` | Remitente ya validado en MailJet |
| `APP_BASE_URL` | Dirección base de los enlaces de los correos (por defecto `http://localhost:8080`) |

Los valores por defecto vacíos permiten que **los compañeros arranquen la aplicación sin claves de MailJet**; solo fallará el envío.

### 6.3 `EmailService`, el servicio reutilizable

```java
public boolean enviar(String destinatario, String asunto, String contenidoHtml)
```

- Envía un correo con contenido **HTML** y devuelve `true` si se envió o `false` si falló.
- **No lanza excepciones:** si MailJet falla, se registra el error en el log (solo destinatario y motivo, **nunca el contenido**, porque puede llevar tokens) y la aplicación continúa. Por ejemplo, un usuario se registra aunque su correo de bienvenida no salga.
- Cualquier módulo puede usarlo inyectándolo en su servicio:

```java
private final EmailService emailService;
...
emailService.enviar(email, "Asunto", "<p>Contenido HTML</p>");
```

> Si el contenido incluye texto escrito por un usuario, debe escaparse con `HtmlUtils.htmlEscape(...)` antes de insertarlo en el HTML.

### 6.4 Correos que se envían

| Correo | Cuándo |
|---|---|
| **Bienvenida** | Al registrarse (formulario) y la primera vez que alguien entra con Google o GitHub |
| **Confirmación de cuenta** | Al registrarse por formulario; enlace válido 24 horas |
| **Recuperación de contraseña** | Al pedirla en `/recuperar`; enlace válido 1 hora |

---

## 7. Confirmación de cuenta y recuperación de contraseña

Los dos flujos comparten el mismo mecanismo de **tokens de seguridad** (`TokenService`).

### 7.1 Cómo son los tokens

- Se generan con `SecureRandom` (32 bytes aleatorios) y se codifican en Base64 *URL-safe*, para poder ir en un enlace.
- En la base de datos **solo se guarda el hash SHA-256**, no el token. Si alguien robara la base de datos, no podría usar los tokens (igual que ocurre con las contraseñas).
- **Un solo uso:** al usarse se marca `utilizado = true`.
- **Caducidad:** 24 horas para confirmar el email y 1 hora para recuperar la contraseña.
- Al crear un token nuevo del mismo tipo para un usuario, **los anteriores sin usar quedan anulados**: solo vale el último enlace pedido.
- La validación devuelve el mismo resultado (inválido) sea cual sea el motivo: no existe, es de otro tipo, ya se usó o caducó. Así no se revela información.

### 7.2 Confirmación de cuenta

1. Al registrarse se crea un token `CONFIRMACION_EMAIL` y se envía el enlace `…/confirmar?token=…`.
2. Al abrir el enlace, `GET /confirmar` valida el token, lo marca como usado y pone `email_confirmado = true`.
3. Redirige a `/login?confirmado` (o `/login?tokenInvalido` si no era válido).

Hasta que el email esté confirmado, **la cuenta no puede iniciar sesión**.

### 7.3 Recuperación de contraseña

1. En `/recuperar` el usuario escribe su email.
2. **La pantalla responde siempre lo mismo**, exista o no el email, para no revelar quién tiene cuenta.
3. Si el email existe y la cuenta está **activa**, se crea un token `RESET_PASSWORD` y se envía el enlace `…/restablecer?token=…`. Las cuentas desactivadas no reciben nada.
4. `GET /restablecer` comprueba que el token es válido (sin gastarlo) y muestra el formulario de nueva contraseña. Si no es válido, redirige a `/login?tokenInvalido`.
5. `POST /restablecer` valida la contraseña (mínimo 8 caracteres y que coincidan), **consume el token**, guarda la nueva contraseña cifrada y **confirma el email** (el enlace llegó a su correo, así que le pertenece).
6. Redirige a `/login?passwordCambiada`.

Que restablecer la contraseña también confirme el email sirve de salida para quien perdió el enlace de confirmación (que caduca a las 24 horas).

> **Nota sobre los enlaces:** en desarrollo los enlaces apuntan a `http://localhost:8080`, así que **solo funcionan en el ordenador donde corre la aplicación**. Para usarlos desde otro equipo, hay que desplegar la aplicación y definir `APP_BASE_URL`.

---

## 8. Credenciales y datos de prueba

### 8.1 Credenciales de demostración

Contraseña de **todos** los usuarios con contraseña: `Prueba123!`

| Rol | Email | Contraseña |
|---|---|---|
| Administrador | `admin@eventos.test` | `Prueba123!` |
| Administrador | `admin2@eventos.test` | `Prueba123!` |
| Usuario | `usuario01@eventos.test` … `usuario23@eventos.test` | `Prueba123!` |

Casos especiales para probar:

| Usuario | Situación | Resultado esperado |
|---|---|---|
| `usuario20`, `usuario21` | Cuenta **desactivada** (`activo = 0`) | No pueden iniciar sesión |
| `usuario14`, `usuario15`, `usuario16`, `usuario22` | **Email sin confirmar** | No pueden iniciar sesión |
| `usuario10` | Solo Google (sin contraseña) | No puede entrar por formulario |
| `usuario11` | Solo GitHub (sin contraseña) | No puede entrar por formulario |

> Son datos ficticios. Los emails usan el dominio reservado `.test`, que no existe. **No deben usarse nunca en un entorno real.**

### 8.2 Datos de prueba (`datos_prueba_persona1.sql`)

| Tabla | Registros |
|---|---|
| `usuarios` | 25 (2 administradores y 23 usuarios) |
| `tokens_seguridad` | 20 |

- Las contraseñas están guardadas como **hash BCrypt** real.
- Los 20 tokens son ficticios: 12 ya utilizados y 8 caducados, mitad de confirmación y mitad de recuperación. **Ninguno puede usarse.**
- Se insertan directamente en la base de datos, por lo que **no se envía ningún correo**.
- El script se ejecuta **una sola vez** desde MySQL Workbench sobre la base `gestion_eventos`. No se llama `data.sql` para que Spring no lo ejecute solo.

---

## 9. Puesta en marcha

1. **Requisitos:** Java 25, MySQL en marcha y el proyecto clonado.
2. **Crear la base de datos:**
   ```sql
   CREATE DATABASE IF NOT EXISTS gestion_eventos CHARACTER SET utf8mb4;
   ```
3. **Crear el `.env`** (en la carpeta `eventos`, junto a `pom.xml`) copiando `.env.example` y rellenando los valores:
   ```
   DB_USERNAME=...
   DB_PASSWORD=...
   MAILJET_API_KEY=...
   MAILJET_SECRET_KEY=...
   MAILJET_SENDER=...
   GOOGLE_CLIENT_ID=...
   GOOGLE_CLIENT_SECRET=...
   GITHUB_CLIENT_ID=...
   GITHUB_CLIENT_SECRET=...
   ```
   El `.env` **no se sube a Git** (está en `.gitignore`). Las claves de MailJet, Google y GitHub son opcionales para arrancar la aplicación.
4. **Arrancar** desde la carpeta `eventos`:
   ```
   ./mvnw spring-boot:run
   ```
   Con `ddl-auto=update`, Hibernate crea las tablas la primera vez.
5. **Cargar los datos de prueba** ejecutando `datos_prueba_persona1.sql` en Workbench.
6. **Abrir** `http://localhost:8080/registro` o `http://localhost:8080/login`.

---

## 10. Pruebas realizadas

| Prueba | Resultado |
|---|---|
| Registro de un usuario nuevo y aviso en `/login` | OK |
| Registro con email repetido, contraseñas distintas o contraseña corta | OK (mensajes de error en el formulario) |
| Login correcto, login con contraseña incorrecta y logout | OK |
| La contraseña se guarda como hash BCrypt | OK |
| `usuario01` (USER) en `/admin` | **403** (acceso denegado) |
| `admin` en `/admin` | Pasa la seguridad (404 hasta que exista la página) |
| `usuario20` (desactivado) por formulario | No entra |
| `usuario10` (solo Google) por formulario | No entra |
| Correo de bienvenida | OK |
| Confirmación de cuenta con el enlace del correo | OK |
| Recuperación de contraseña completa | OK |
| Login con GitHub (usuario nuevo y repetido sin duplicar) | OK |
| Login con Google | OK |
| Barra: invitado, usuario, administrador y usuario de GitHub | OK |
| Cuenta con el email sin confirmar no puede entrar | OK |
| Sesión abierta de una cuenta que se desactiva se cierra | OK |
| Restablecer la contraseña confirma el email | OK |

---

## 11. Decisiones de diseño y seguridad

Puntos útiles para explicar en la defensa:

- **Contraseñas con BCrypt:** se guarda un hash con sal; nunca se descifra, solo se compara.
- **Tokens guardados como hash**, de un solo uso y con caducidad.
- **La recuperación responde igual** exista o no el email, para evitar descubrir qué cuentas existen.
- **El mensaje de error del login es genérico**, por el mismo motivo.
- **Se usan DTO** en los formularios para que el usuario no pueda manipular campos como `rol` o `activo`.
- **Vinculación OAuth2 solo con email verificado**, y se anula la contraseña de una cuenta local no confirmada al vincularla.
- **CSRF activo** y cambios de estado con `POST`.
- **Los permisos se aplican en el servidor.** La barra solo oculta enlaces.
- **Sesiones revalidadas en cada petición:** una cuenta desactivada pierde la sesión inmediatamente.
- **`EmailService` no rompe la aplicación** si MailJet falla y no escribe tokens en los logs.
- **Sin claves en el repositorio:** todo va por variables de entorno (`.env`), y la aplicación arranca aunque falten las de MailJet o los proveedores OAuth2.
- **Una única clase (`UsuarioPrincipal`)** representa al usuario autenticado con cualquier método de login.

---

## 12. Capturas

### Vistas de autenticación

**Inicio de sesión** (`/login`)

![Vista de login](img/01-login.png)

**Registro de usuarios** (`/registro`)

![Vista de registro](img/02-registro.png)

**Recuperación de contraseña** (`/recuperar`)

![Vista de recuperación de contraseña](img/03-recuperar.png)

**Nueva contraseña** (`/restablecer`)

![Formulario de nueva contraseña](img/04-restablecer.png)

### Permisos e interfaz

**Barra de navegación con un usuario registrado**

![Barra con usuario normal](img/05-barra-usuario.png)

**Barra de navegación con un administrador**

![Barra con administrador](img/06-barra-admin.png)

**Acceso denegado (403) a `/admin` con un usuario normal**

![403 al entrar en /admin con un usuario normal](img/07-admin-403.png)

**Aviso de cuenta desactivada**

![Aviso de cuenta desactivada](img/08-desactivada.png)

### Correos enviados

**Correo de bienvenida**

![Correo de bienvenida](img/09-correo-bienvenida.png)

**Correo de confirmación de cuenta**

![Correo de confirmación](img/10-correo-confirmacion.png)

**Correo de recuperación de contraseña**

![Correo de recuperación](img/11-correo-recuperacion.png)

### Base de datos

**Tabla `usuarios`**

![Tabla usuarios en MySQL](img/12-tabla-usuarios.png)

**Tabla `tokens_seguridad`**

![Tabla tokens_seguridad en MySQL](img/13-tabla-tokens.png)