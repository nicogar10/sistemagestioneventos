# Administración, auditoría y exportación

**Sistema de Gestión de Eventos · 2.º DAW · Persona 4 · Nico**

Cuando una administradora cancela la inscripción de otro usuario, el sistema debe poder responder a tres preguntas. ¿Quién ordenó la cancelación? ¿A qué inscripción afectó? ¿Sigue siendo válido el ticket? Este módulo permite resolver el caso desde el panel, comprobar su historial y exportarlo.

[Usuarios](#usuarios) · [Asistentes y tickets](#asistentes-y-tickets) · [Auditoría](#auditoría) · [Exportación CSV](#exportación-csv) · [Estadísticas](#estadísticas) · [Pruebas](#pruebas)

## Acceso y arquitectura

Spring Security restringe `/admin/**` al rol `ADMIN`. El menú se adapta a la sesión. Si un usuario registrado sin permisos escribe la ruta directamente, recibe un 403. El invitado pasa por el inicio de sesión. Los cambios de estado usan formularios POST con protección CSRF y confirmación en la interfaz.

| Método y ruta | Controlador | Servicio principal |
|---|---|---|
| GET `/admin` | `AdminController` | `AdminService` |
| POST `/admin/usuarios/{id}/{accion}` | `AdminController` | `AdminService` |
| GET `/admin/inscripciones` | `GestionInscripcionesController` | `GestionInscripcionesService` |
| POST `/admin/inscripciones/{id}/{accion}` | `GestionInscripcionesController` | `GestionInscripcionesService` |
| GET `/admin/auditoria` | `AuditoriaController` | `AuditoriaService` |
| POST `/admin/auditoria/exportar` | `ExportacionController` | `ExportacionService` |
| GET `/admin/estadisticas` | `EstadisticasController` | `EstadisticasService` |

Los controladores reciben las peticiones y devuelven vistas Thymeleaf o el archivo CSV. Los servicios aplican las reglas de negocio y delimitan las transacciones. Los repositorios consultan MySQL mediante Spring Data JPA. Las [plantillas de administración](../src/main/resources/templates/admin) usan Bootstrap y hojas de estilo específicas.

## Usuarios

El panel muestra diez cuentas por página, ordenadas por apellidos, nombre e identificador. Se distingue entre una cuenta activa y un correo confirmado. Al reactivar una cuenta pendiente, el propietario aún debe confirmar el correo.

[AdminService](../src/main/java/com/daw/eventos/service/AdminService.java) impide cambiar el estado de la cuenta propia. Para activar o desactivar otra cuenta, bloquea ambas filas en orden de ID y vuelve a comprobar los permisos del administrador. Así dos administradores que actúan a la vez solicitan los bloqueos en el mismo orden. El cambio y el registro de auditoría se guardan en la misma transacción.

![Listado de usuarios con rol, estado, confirmación y acciones](img/admin/01-usuarios.webp)

*Esta captura corresponde al panel anterior a la incorporación del botón «Asistentes y tickets». Las capturas proceden de distintas sesiones con datos de prueba.*

## Asistentes y tickets

Cada fila de la pantalla corresponde a una inscripción. Se puede combinar el nombre del asistente, su correo o el nombre del evento con el estado de la inscripción. La vista muestra los primeros ocho caracteres del ticket. El identificador de la inscripción es el que viaja en la ruta de modificación.

![Inscripciones con estados confirmado y cancelado, tickets y acciones disponibles](img/admin/02-inscripciones.webp)

[GestionInscripcionesService](../src/main/java/com/daw/eventos/service/GestionInscripcionesService.java) recupera el titular y el evento desde la base de datos. Consulta los tickets de toda la página en una sola operación adicional. Los eventos que ya han empezado o que no están publicados se conservan para consulta.

| Operación | Resultado | Auditoría |
|---|---|---|
| Cancelar | Se registra la fecha de cancelación, se libera una plaza y el ticket deja de ser válido. | `CANCELAR` sobre `Asistente` |
| Reactivar | Se comprueban cuenta, confirmación de correo, fecha, publicación y aforo. Se reutiliza el ticket existente. | `INSCRIBIR` sobre `Asistente` |
| Reactivar sin plazas | Se muestra un aviso y la inscripción sigue cancelada. | No se registra una reactivación exitosa. |

La aplicación reutiliza [InscripcionService](../src/main/java/com/daw/eventos/service/InscripcionService.java), que bloquea el evento para comprobar las plazas y registra el cambio. El administrador figura como actor de la operación. El usuario inscrito sigue siendo el titular. La validez del ticket se calcula a partir de la inscripción, el estado del evento y su fecha de inicio.

## Auditoría

La entidad [Auditoria](../src/main/java/com/daw/eventos/model/Auditoria.java) almacena ocho campos. El nombre se copia al producirse la acción para conservar el dato histórico si el usuario edita su perfil más tarde.

| Campos | Qué permiten averiguar |
|---|---|
| `id`, `fecha_hora` | Qué registro se consulta y cuándo se produjo |
| `usuario_id`, `nombre_usuario` | Qué cuenta realizó la operación o si el actor era anónimo |
| `accion`, `descripcion` | Qué ocurrió y en qué contexto |
| `entidad`, `entidad_id` | Qué recurso resultó afectado. Una consulta de listado puede carecer de ID concreto. |

En la captura, el registro 914 muestra que el usuario 37 canceló la inscripción 19 del evento 5. Los tres números identifican objetos distintos. Para localizar una cancelación realizada desde Administración, se busca el nombre del administrador que la ejecutó.

![Historial filtrado por Iván con una cancelación y las consultas posteriores](img/admin/03-auditoria.webp)

[AuditoriaService](../src/main/java/com/daw/eventos/service/AuditoriaService.java) obtiene el actor de la sesión. En las operaciones de cuenta aún sin sesión, el ID de la cuenta afectada se guarda como recurso. [AuditoriaAcceso](../src/main/java/com/daw/eventos/security/AuditoriaAcceso.java) escucha los eventos de Spring Security. Durante el cierre de sesión utiliza la identidad que contiene el evento. Ante un fallo de autenticación registra un actor anónimo y una descripción genérica, sin almacenar las credenciales introducidas.

### Filtros y orden

El historial combina nombre o apellidos, tipo de acción, fecha inicial y fecha final. Las dos fechas son inclusivas. La consulta termina justo antes de la medianoche del día siguiente. Un rango invertido genera un mensaje de validación. La fecha y el ID determinan el orden incluso cuando dos operaciones se producen a la vez.

Al abrir el listado se conserva el mayor ID disponible como `corte`. Las páginas siguientes y la exportación mantienen ese límite. Así, las consultas del propio historial que generan nuevos registros con ID superior quedan fuera de esa búsqueda.

## Exportación CSV

1. Abrir **Administración → Ver auditoría**.
2. Elegir un actor y una acción, por ejemplo una administradora de prueba y `ACTIVAR`. Pulsar **Buscar**.
3. Revisar la cantidad que muestra **Exportar CSV** y pulsar el botón.
4. Abrir el archivo como UTF-8, con punto y coma como separador. Comparar el total de filas de datos con el contador, sin contar la cabecera.
5. Hacer una nueva búsqueda con la acción `EXPORTAR` para comprobar quién generó el archivo y cuántos registros contenía.

![Formulario del historial filtrado por la acción CONSULTAR y botón de exportación](img/admin/04-filtros.webp)

[ExportacionService](../src/main/java/com/daw/eventos/service/ExportacionService.java) recorre todas las páginas del resultado filtrado, conserva los ocho campos y el orden elegido. Escribe una marca BOM de UTF-8, duplica las comillas internas y añade un apóstrofo a textos que podrían interpretarse como fórmulas. Tras generar el contenido registra la exportación, que queda fuera de su propio CSV.

![Ejemplo independiente de una exportación de tres registros reflejada en MySQL](img/admin/05-exportacion.webp)

## Estadísticas

El servicio calcula el total de usuarios, cuentas activas y desactivadas, porcentaje activo y operaciones registradas. El selector de **7 o 30 días** cambia la serie diaria e incluye el día actual. El desglose por tipo de acción corresponde a todo el historial hasta el corte. Los días sin registros aparecen con valor cero.

[EstadisticasRepository](../src/main/java/com/daw/eventos/repository/EstadisticasRepository.java) devuelve recuentos agrupados. [Chart.js](../src/main/resources/static/js/estadisticas.js) presenta una línea para la actividad diaria y un gráfico de anillo para las cuentas. Si la biblioteca no se carga, se puede consultar el desglose diario en texto.

![Panel de estadísticas con 25 usuarios, actividad diaria y estado de las cuentas](img/admin/06-estadisticas.webp)

## Pruebas

Desde la carpeta `eventos`, con una base de desarrollo configurada, ejecutar en PowerShell lo siguiente.

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Para una base nueva, [datos_prueba_persona4.sql](../src/main/resources/resources/sql/datos_prueba_persona4.sql) contiene 20 operaciones ficticias identificadas como `DEMO P4`. Requiere las tablas y las cuentas de prueba. Estos registros sirven para probar filtros y gráficos. Para verificar una operación real hay que ejecutarla en la interfaz y consultar su fecha e ID.

| Comprobación | Resultado esperado |
|---|---|
| Entrar en la gestión de asistentes con rol USER | HTTP 403 |
| Cancelar y reactivar una inscripción futura con plaza | Mismo ticket, cambio de validez y dos acciones a nombre de quien las realizó |
| Exportar una búsqueda con más de diez registros | Todas las páginas en un CSV con una sola cabecera |
| Iniciar y cerrar sesión con una cuenta ficticia | Un `LOGIN` y un `LOGOUT` asociados a la cuenta |
| Intentar iniciar sesión con una contraseña incorrecta | Un `LOGIN_FALLIDO` anónimo, sin correo ni contraseña |
| Cambiar el periodo de estadísticas | Serie de 7 o 30 fechas, incluidas las que carecen de actividad |

Las pruebas del módulo se encuentran en [controller](../src/test/java/com/daw/eventos/controller), [service](../src/test/java/com/daw/eventos/service) y [security](../src/test/java/com/daw/eventos/security). En las pruebas de auditoría de acceso se simulan el correo y el evento de acceso OAuth2. La entrega efectiva de correos y el recorrido completo por los proveedores externos requieren verificación independiente.
