# Sistema de Gestión de Eventos

Proyecto de 2.º de Desarrollo de Aplicaciones Web. El visitante encuentra actividades por fecha y ubicación. Al iniciar sesión puede reservar una plaza, acceder a su entrada y consultar su agenda. El administrador gestiona el catálogo y puede reconstruir los cambios a partir de la auditoría.

[Instalación](#instalación-local) · [Datos de prueba](#datos-de-prueba) · [Accesos](#cuentas-de-demostración) · [Capturas](#capturas) · [Pruebas](#pruebas)

![Panel personal con agenda y actividad reciente](eventos/docs/img/demo/dashboard.png)

## Funcionalidades por perfil

| Perfil | Funciones |
|---|---|
| Invitado | Catálogo público, detalle, filtros combinados, rango de fechas, ordenación y paginación. Registro e inicio de sesión. |
| Usuario registrado | Inscripción y cancelación, tickets propios, panel con agenda y actividad reciente, resumen por correo, edición del perfil y fotografía. |
| Administrador | Además de las opciones personales, gestiona eventos, lugares, organizadores, cuentas e inscripciones. Consulta el historial, exporta CSV y visualiza estadísticas. |

El registro local incluye confirmación de correo y recuperación de contraseña. El acceso admite también Google y GitHub. Spring Security controla los permisos de las rutas y los formularios POST incorporan protección CSRF.

## Arquitectura

Aplicación MVC en **Java 25 y Spring Boot 4.1.3**. Los controladores reciben las peticiones y preparan las vistas de Thymeleaf y Bootstrap. Los servicios aplican las reglas de negocio y gestionan las transacciones. Los repositorios de Spring Data JPA acceden a MySQL mediante Hibernate. El proyecto utiliza Maven Wrapper y pruebas con JUnit, MockMvc y Mockito.

- **Inscripción.** La entidad Asistente relaciona un usuario y un evento. Una restricción única impide duplicar la pareja. El servicio bloquea el evento mientras comprueba el aforo. Cada inscripción tiene como máximo un ticket.
- **Cancelación.** El ticket se conserva. Solo es válido cuando la inscripción está confirmada, el evento sigue publicado y todavía no ha empezado. La reactivación comprueba de nuevo las plazas.
- **Auditoría.** El historial distingue al actor de la operación del recurso que modifica. Para exportar se pueden combinar el nombre del actor, la acción y las fechas. El CSV conserva el orden y recorre todas las páginas hasta el ID de corte de la consulta.
- **Estadísticas.** Chart.js dibuja la actividad de 7 o 30 días y el reparto de cuentas activas y desactivadas a partir de consultas agregadas.

## Integraciones externas

| Servicio | Uso y motivo de elección |
|---|---|
| Google y GitHub mediante OAuth2 | Permiten acceder con una identidad existente. El alta o la vinculación requiere un correo verificado por el proveedor. |
| Mailjet mediante SMTP | Centraliza los correos de bienvenida, confirmación, recuperación, inscripción y resumen de actividad. |
| Google Maps Embed | Muestra la ubicación dentro de la ficha a partir de las coordenadas o la dirección del lugar. Requiere una clave configurada. |
| Open-Meteo | Ofrece la previsión para actividades al aire libre cuando la ubicación y la fecha permiten obtenerla. |
| Random User | Permite elegir un avatar sin tener que subir un archivo desde el dispositivo. |

## Instalación local

Se necesitan Git, un JDK 25 completo y un servidor MySQL 8. El primer arranque de Maven Wrapper necesita acceso a Internet. Los comandos siguientes usan PowerShell desde una carpeta de trabajo.

### 1. Descargar el proyecto

```powershell
git clone https://github.com/nicogar10/sistemagestioneventos.git
Set-Location .\sistemagestioneventos
git branch -r
```

Antes de la integración final, seleccionar la rama que contiene la aplicación completa con `git switch integration/tickets-perfil`. Si ya se ha integrado la entrega en la rama predeterminada, continuar directamente.

```powershell
Set-Location .\eventos
java -version
.\mvnw.cmd -version
if (-not (Test-Path .\.env)) { Copy-Item .\.env.example .\.env }
```

### 2. Preparar MySQL y el archivo local

Usar una base de desarrollo independiente. En MySQL Workbench, ejecutar lo siguiente para una instalación nueva.

```sql
CREATE DATABASE IF NOT EXISTS gestion_eventos CHARACTER SET utf8mb4;
USE gestion_eventos;
```

Completar `eventos/.env` junto a `mvnw.cmd`. Se puede partir de [.env.example](eventos/.env.example). La [configuración de Spring](eventos/src/main/resources/application.properties) admite también las dos variables de la última fila aunque la plantilla no las incluya.

| Variables | Valor esperado |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/gestion_eventos` para el servidor local de ejemplo |
| `DB_USERNAME`, `DB_PASSWORD` | Cuenta de desarrollo con permisos sobre el esquema local |
| `MAILJET_API_KEY`, `MAILJET_SECRET_KEY`, `MAILJET_SENDER` | Claves de la cuenta Mailjet y remitente autorizado |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Cliente OAuth de Google |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | Cliente OAuth de GitHub |
| `APP_BASE_URL`, `GOOGLE_MAPS_API_KEY` | URL base de los enlaces de correo, normalmente `http://localhost:8080`, y clave de Maps Embed |

Para OAuth2 local, configurar las direcciones de retorno `http://localhost:8080/login/oauth2/code/google` y `http://localhost:8080/login/oauth2/code/github` en los respectivos proveedores. Mantener fuera del repositorio el archivo .env, las copias privadas de MySQL y las fotografías locales de `eventos/uploads/perfiles/`.

## Datos de prueba

**Si ya se restauró una copia con datos**, saltar la carga inicial y pasar al arranque normal. La configuración de desarrollo utiliza `ddl-auto=update`. El perfil dev añade ejemplos de eventos.

**Para una base nueva**, ejecutar una vez desde `eventos` el siguiente comando.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Esperar a que aparezca «Datos de prueba de eventos preparados» y detener Spring Boot con Ctrl+C. El [inicializador](eventos/src/main/java/com/daw/eventos/config/EventosSeeder.java) crea lugares, organizadores y eventos. Abrir en Workbench los siguientes scripts completos, seleccionar el esquema `gestion_eventos` en cada pestaña y ejecutarlos en este orden.

1. [Cuentas y tokens](eventos/src/main/resources/resources/sql/datos_prueba_persona1.sql). Ejecutar una sola vez. Las cuentas son ficticias y los tokens de ejemplo carecen de validez.
2. [Asistentes y tickets](eventos/src/main/resources/resources/sql/datos_prueba_persona3.sql). Completa hasta 20 inscripciones y tickets. Necesita eventos de prueba futuros publicados y las tres primeras cuentas de usuario activas y confirmadas.
3. [Historial administrativo](eventos/src/main/resources/resources/sql/datos_prueba_persona4.sql). Incorpora 20 operaciones ficticias identificadas mediante la marca `DEMO P4`.

Comprobar el mínimo de 20 filas por tabla con la consulta siguiente.

```sql
SELECT 'usuarios' AS tabla, COUNT(*) AS filas FROM usuarios
UNION ALL SELECT 'tokens_seguridad', COUNT(*) FROM tokens_seguridad
UNION ALL SELECT 'lugares', COUNT(*) FROM lugares
UNION ALL SELECT 'organizadores', COUNT(*) FROM organizadores
UNION ALL SELECT 'eventos', COUNT(*) FROM eventos
UNION ALL SELECT 'asistentes', COUNT(*) FROM asistentes
UNION ALL SELECT 'tickets', COUNT(*) FROM tickets
UNION ALL SELECT 'auditorias', COUNT(*) FROM auditorias;
```

### Arranque normal

```powershell
.\mvnw.cmd spring-boot:run
```

Abrir [la aplicación](http://localhost:8080/). El visitante accede al catálogo y el usuario autenticado a su panel.

## Cuentas de demostración

Estas cuentas corresponden a la instalación local con los datos iniciales. La contraseña de prueba figura también en la cabecera del [script de usuarios](eventos/src/main/resources/resources/sql/datos_prueba_persona1.sql#L5).

| Perfil | Acceso | Contraseña de demostración |
|---|---|---|
| Invitado | [Catálogo](http://localhost:8080/eventos) | Sin credenciales |
| Usuario | `usuario01@eventos.test` | `Prueba123!` |
| Administrador | `admin@eventos.test` | `Prueba123!` |

Los buzones de ejemplo usan el dominio reservado .test. Para verificar la recepción de correos se necesita una cuenta de prueba real y la configuración de Mailjet.

## Capturas

Las imágenes de inicio de sesión y administración proceden de diferentes sesiones de desarrollo. Las vistas del catálogo y del área personal se han renderizado con una base temporal, un evento adicional y una cuenta ficticia. Los contadores y las fechas pueden variar entre ejemplos.

| Área | Vistas |
|---|---|
| Acceso | [Inicio de sesión](eventos/docs/img/01-login.png), [registro](eventos/docs/img/02-registro.png), [recuperación](eventos/docs/img/03-recuperar.png), [restablecimiento](eventos/docs/img/04-restablecer.png) y [acceso denegado](eventos/docs/img/07-admin-403.png) |
| Catálogo | [Búsqueda y paginación](eventos/docs/img/demo/eventos.png) y [ficha de evento](eventos/docs/img/demo/detalle.png) |
| Área personal | [Panel](eventos/docs/img/demo/dashboard.png), [perfil](eventos/docs/img/demo/perfil.png), [inscripciones](eventos/docs/img/demo/mis-inscripciones.png), [tickets](eventos/docs/img/demo/mis-tickets.png) y [entrada ficticia](eventos/docs/img/demo/entrada.png) |
| Gestión del catálogo | [Eventos](eventos/docs/img/demo/admin-eventos.png), [lugares](eventos/docs/img/demo/admin-lugares.png) y [organizadores](eventos/docs/img/demo/admin-organizadores.png) |
| Administración | [Usuarios](eventos/docs/img/admin/01-usuarios.webp), [asistentes y tickets](eventos/docs/img/admin/02-inscripciones.webp), [auditoría](eventos/docs/img/admin/03-auditoria.webp), [filtros](eventos/docs/img/admin/04-filtros.webp), [exportación](eventos/docs/img/admin/05-exportacion.webp) y [estadísticas](eventos/docs/img/admin/06-estadisticas.webp) |

## Pruebas

Con la base de desarrollo configurada, ejecutar desde `eventos` el siguiente comando.

```powershell
.\mvnw.cmd clean test
```

La ejecución de referencia del 21 de diciembre de 2026 terminó con **110 pruebas superadas**, sin fallos, errores ni omisiones. Los tests de auditoría de acceso simulan el correo y el evento de autenticación OAuth2. La recepción real de mensajes y el acceso completo a través de cada proveedor se comprueban por separado.

1. Como invitado, buscar un evento publicado y abrir su ficha.
2. Como usuario, comprobar que el acceso a `/admin/inscripciones` devuelve 403. Reservar un evento futuro con plazas y comprobar que el ticket aparece en el panel.
3. Como administrador, cancelar esa inscripción, comprobar que el ticket deja de ser válido y reactivarla si queda plaza. El código debe mantenerse.
4. Filtrar la auditoría por el administrador y la acción CANCELAR. Exportar el CSV y comparar el número de filas de datos con el contador de resultados.
5. Tras iniciar y cerrar sesión, pulsar **Buscar** para incluir los nuevos registros en el historial. Un acceso fallido debe aparecer como anónimo.

## Documentación por módulo

- [Autenticación y correo](eventos/docs/documentacion-auth-email.md)
- [Eventos, lugares y organizadores](eventos/modulo-eventos.md)
- [Lógica de inscripciones y tickets](eventos/src/main/java/com/daw/eventos/service/InscripcionService.java)
- [Administración, auditoría, exportación y estadísticas](eventos/docs/documentacion-admin-auditoria.md)
