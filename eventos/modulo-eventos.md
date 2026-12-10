# Módulo de gestión de eventos, lugares y organizadores

## Sistema de Gestión de Eventos con Spring Boot

| Información | Descripción |
|---|---|
| Autor | Diego Soto de la Flor |
| Curso | 2.º DAW |
| Proyecto | Sistema de Gestión de Eventos |
| Responsabilidad | Persona 2 |
| Rama de desarrollo | `feature/eventos` |
| Estado | Desarrollo individual completado, pendiente de integración |

---

## 1. Introducción

Este documento recoge el desarrollo del módulo de gestión de eventos, lugares y organizadores perteneciente al proyecto grupal Sistema de Gestión de Eventos con Spring Boot.

El objetivo principal del módulo es permitir la administración de eventos, gestionar los lugares donde se celebran y almacenar la información de sus organizadores.

Además, proporciona un catálogo público desde el que los usuarios pueden consultar los eventos publicados, realizar búsquedas, aplicar filtros y acceder a información detallada de cada evento.

Se han integrado dos APIs externas para complementar la información de los eventos: Google Maps Embed y Open-Meteo.

## 2. Objetivos del módulo

- Implementar las entidades Evento, Lugar y Organizador.
- Establecer las relaciones entre las entidades.
- Desarrollar las operaciones CRUD de las tres entidades.
- Crear un catálogo público de eventos.
- Mostrar una página de detalle de cada evento.
- Implementar búsquedas avanzadas y filtros simultáneos.
- Incorporar ordenación y paginación.
- Integrar Google Maps Embed para mostrar la ubicación.
- Integrar Open-Meteo para consultar la previsión meteorológica.
- Validar los datos introducidos en los formularios.
- Gestionar los errores de la aplicación.
- Generar datos de prueba.
- Realizar pruebas manuales y unitarias.
- Preparar el módulo para su integración con el resto del proyecto.

## 3. Tecnologías utilizadas

| Tecnología | Utilidad |
|---|---|
| Java 25 | Lenguaje de programación principal. |
| Spring Boot 4.1.3 | Desarrollo de la aplicación web. |
| Spring MVC | Organización de controladores y vistas. |
| Spring Data JPA | Acceso y gestión de los datos. |
| Hibernate | Mapeo entre entidades Java y tablas. |
| MySQL | Base de datos relacional. |
| Thymeleaf | Generación de vistas dinámicas. |
| HTML5 | Estructura de las páginas web. |
| CSS3 | Personalización del diseño. |
| Bootstrap 5 | Diseño responsive y componentes visuales. |
| Lombok | Reducción de código repetitivo. |
| Jakarta Validation | Validación de datos. |
| Google Maps Embed API | Visualización de mapas. |
| Open-Meteo API | Consulta de previsiones meteorológicas. |
| JUnit | Ejecución de pruebas unitarias. |
| Mockito | Simulación de dependencias en las pruebas. |
| Maven | Gestión de dependencias y compilación. |
| Git y GitHub | Control de versiones y trabajo colaborativo. |
| Visual Studio Code | Entorno de desarrollo. |

## 4. Arquitectura del módulo

El módulo sigue una arquitectura MVC organizada en diferentes capas para separar las responsabilidades y facilitar el mantenimiento del código.

### 4.1. Modelo

Contiene las entidades que representan las tablas de la base de datos, sus atributos, relaciones y validaciones.

### 4.2. Repositorios

Se encargan del acceso a la base de datos mediante Spring Data JPA.

Permiten realizar operaciones CRUD, consultas personalizadas, búsquedas, filtros y paginación.

### 4.3. Servicios

Contienen la lógica de negocio de la aplicación.

En esta capa se comprueban las reglas relacionadas con las fechas, los aforos, las capacidades y las relaciones entre entidades.

También se encuentran los servicios encargados de las APIs externas.

### 4.4. Controladores

Reciben las peticiones HTTP, utilizan los servicios correspondientes y envían los datos necesarios a las vistas.

Se han separado los controladores administrativos del controlador público de eventos.

### 4.5. Vistas

Se han desarrollado mediante HTML y Thymeleaf, utilizando Bootstrap y CSS personalizado para conseguir una interfaz clara y adaptable a diferentes dispositivos.

## 5. Estructura de archivos

```text
src/
├── main/
│   ├── java/com/daw/eventos/
│   │   ├── config/
│   │   │   └── EventosSeeder.java
│   │   ├── controller/
│   │   │   ├── EventoController.java
│   │   │   ├── EventoCrudController.java
│   │   │   ├── LugarCrudController.java
│   │   │   └── OrganizadorCrudController.java
│   │   ├── dto/
│   │   │   └── MeteorologiaDTO.java
│   │   ├── model/
│   │   │   ├── Evento.java
│   │   │   ├── Lugar.java
│   │   │   ├── Organizador.java
│   │   │   └── EstadoEvento.java
│   │   ├── repository/
│   │   │   ├── EventoRepository.java
│   │   │   ├── LugarRepository.java
│   │   │   └── OrganizadorRepository.java
│   │   └── service/
│   │       ├── EventoService.java
│   │       ├── LugarService.java
│   │       ├── OrganizadorService.java
│   │       ├── GoogleMapsService.java
│   │       └── OpenMeteoService.java
│   └── resources/
│       ├── static/
│       │   └── css/
│       │       └── styles.css
│       ├── templates/
│       │   ├── eventos/
│       │   │   ├── listado.html
│       │   │   ├── formulario.html
│       │   │   ├── catalogo.html
│       │   │   └── detalle.html
│       │   ├── lugares/
│       │   │   ├── listado.html
│       │   │   └── formulario.html
│       │   ├── organizadores/
│       │   │   ├── listado.html
│       │   │   └── formulario.html
│       │   └── error/
│       │       ├── 404.html
│       │       └── 500.html
│       └── application.properties
└── test/
    └── java/com/daw/eventos/service/
        ├── EventoServiceTest.java
        ├── LugarServiceTest.java
        └── OrganizadorServiceTest.java
```

Esta estructura recoge los archivos correspondientes al módulo desarrollado, sin incluir los archivos pertenecientes a los demás integrantes del proyecto.

## 6. Modelo de datos

### 6.1. Entidad Evento

Representa los eventos registrados en la aplicación.

Nombre de la tabla: `eventos`.

| Atributo | Tipo | Descripción |
|---|---|---|
| id | Long | Identificador único. |
| nombre | String | Nombre del evento. |
| descripcion | String | Descripción del evento. |
| fechaInicio | LocalDateTime | Fecha y hora de inicio. |
| fechaFin | LocalDateTime | Fecha y hora de finalización. |
| categoria | String | Categoría del evento. |
| aforoMaximo | Integer | Número máximo de asistentes. |
| precio | BigDecimal | Precio informativo del evento. |
| aireLibre | boolean | Indica si se celebra al aire libre. |
| imagenUrl | String | URL de la imagen del evento. |
| estado | EstadoEvento | Estado actual del evento. |
| fechaCreacion | LocalDateTime | Fecha de creación del registro. |
| lugar | Lugar | Lugar de celebración. |
| organizador | Organizador | Organizador responsable. |

### 6.2. Entidad Lugar

Representa los espacios donde se celebran los eventos.

Nombre de la tabla: `lugares`.

| Atributo | Tipo | Descripción |
|---|---|---|
| id | Long | Identificador único. |
| nombre | String | Nombre del lugar. |
| direccion | String | Dirección postal. |
| ciudad | String | Ciudad donde se encuentra. |
| provincia | String | Provincia correspondiente. |
| codigoPostal | String | Código postal. |
| latitud | Double | Coordenada geográfica de latitud. |
| longitud | Double | Coordenada geográfica de longitud. |
| capacidad | Integer | Capacidad máxima del recinto. |

### 6.3. Entidad Organizador

Representa las personas o empresas responsables de organizar los eventos.

Nombre de la tabla: `organizadores`.

| Atributo | Tipo | Descripción |
|---|---|---|
| id | Long | Identificador único. |
| nombre | String | Nombre del organizador. |
| email | String | Correo electrónico. |
| telefono | String | Teléfono de contacto. |
| descripcion | String | Información adicional. |
| web | String | Página web del organizador. |

### 6.4. Enumeración EstadoEvento

Se ha creado una enumeración para controlar los posibles estados de un evento.

| Estado | Descripción |
|---|---|
| BORRADOR | Evento que todavía no está publicado. |
| PUBLICADO | Evento visible en el catálogo público. |
| CANCELADO | Evento que ha sido cancelado. |
| FINALIZADO | Evento que ha terminado. |

Los estados se almacenan como cadenas de texto mediante `EnumType.STRING`.

Los eventos nuevos tienen por defecto el estado BORRADOR.

## 7. Relaciones entre entidades

Las relaciones implementadas son las siguientes:

- Un lugar puede estar asociado a varios eventos.
- Cada evento debe celebrarse en un único lugar.
- Un organizador puede organizar varios eventos.
- Cada evento debe tener un único organizador.

```text
LUGAR (1) -------- (N) EVENTO (N) -------- (1) ORGANIZADOR
```

Las relaciones se han implementado mediante la anotación `@ManyToOne` utilizando carga diferida `FetchType.LAZY`.

Tanto el lugar como el organizador son obligatorios para crear un evento.

No se ha utilizado eliminación en cascada para evitar que la eliminación de un lugar u organizador provoque la pérdida de los eventos asociados.

La relación con los asistentes y los tickets se incorporará durante la integración con el módulo correspondiente.

## 8. Operaciones CRUD

Se han desarrollado las cuatro operaciones básicas de gestión para las tres entidades.

### 8.1. CRUD de eventos

Permite:

- Crear nuevos eventos.
- Consultar los eventos registrados.
- Modificar sus datos.
- Eliminar eventos cuando las relaciones existentes lo permiten.
- Cambiar su estado.
- Asignar un lugar y un organizador.
- Establecer fechas, aforo y precio.
- Indicar si se celebra al aire libre.

### 8.2. CRUD de lugares

Permite:

- Registrar nuevos lugares.
- Consultar los lugares existentes.
- Modificar su información.
- Eliminar lugares sin eventos asociados.
- Configurar su capacidad.
- Introducir sus coordenadas geográficas.

### 8.3. CRUD de organizadores

Permite:

- Registrar nuevos organizadores.
- Consultar sus datos.
- Modificar su información.
- Eliminar organizadores sin eventos asociados.
- Gestionar sus datos de contacto.

Las operaciones de eliminación se realizan mediante peticiones POST y solicitan confirmación al usuario.

También se muestran mensajes de éxito o error después de realizar las operaciones.

## 9. Catálogo público de eventos

Se ha desarrollado un catálogo público que permite consultar los eventos disponibles sin acceder al panel de administración.

El catálogo muestra únicamente los eventos cuyo estado es PUBLICADO.

Cada evento se presenta mediante una tarjeta que contiene:

- Imagen, cuando está disponible.
- Nombre.
- Categoría.
- Fecha de inicio.
- Lugar de celebración.
- Precio.
- Enlace a la página de detalle.

Los eventos cuyo precio es cero se muestran como gratuitos.

El catálogo está preparado para ser accesible tanto por visitantes como por usuarios registrados, una vez realizada la integración definitiva con Spring Security.

## 10. Detalle público de eventos

Cada evento dispone de una página individual donde se muestra su información completa.

La página incluye:

- Nombre e imagen.
- Descripción.
- Categoría.
- Fecha y hora de inicio.
- Fecha y hora de finalización.
- Aforo máximo.
- Precio.
- Tipo de evento: interior o al aire libre.
- Información del lugar.
- Mapa de ubicación.
- Información del organizador.
- Previsión meteorológica cuando corresponde.

Si se intenta acceder a un evento inexistente o que no está publicado, la aplicación devuelve un error 404.

La inscripción a eventos se incorporará durante la integración con el módulo de asistentes y tickets.

## 11. Búsqueda avanzada y filtros

Se han implementado consultas personalizadas mediante JPQL para permitir la búsqueda de registros utilizando diferentes criterios.

Los filtros pueden utilizarse de forma independiente o simultánea.

### 11.1. Filtros de eventos

- Nombre completo o parcial.
- Categoría.
- Lugar.
- Organizador.
- Fecha inicial.
- Fecha final.
- Estado, disponible en la administración.

En el catálogo público se aplica automáticamente el estado PUBLICADO.

### 11.2. Filtros de lugares

- Nombre.
- Ciudad.
- Provincia.

### 11.3. Filtros de organizadores

- Nombre.
- Correo electrónico.

Las búsquedas textuales parciales se realizan sin distinguir entre mayúsculas y minúsculas.

Cuando no existen resultados, se muestra un mensaje informativo.

También se ha incorporado una opción para limpiar los filtros aplicados.

## 12. Ordenación

Los usuarios pueden modificar el orden en el que aparecen los registros.

| Entidad | Opciones de ordenación |
|---|---|
| Eventos | Fecha ascendente, fecha descendente, precio ascendente, precio descendente y nombre. |
| Lugares | Nombre, ciudad, capacidad ascendente y capacidad descendente. |
| Organizadores | Nombre ascendente, nombre descendente y correo electrónico. |

Se utiliza la clase `Sort` de Spring Data para establecer los criterios de ordenación.

También se utiliza el identificador como criterio adicional para mantener un orden estable entre registros con valores iguales.

## 13. Paginación

La paginación se ha implementado mediante las clases `Page`, `Pageable` y `PageRequest` de Spring Data.

| Listado | Registros por página |
|---|---:|
| Catálogo público de eventos | 6 |
| Administración de eventos | 10 |
| Administración de lugares | 10 |
| Administración de organizadores | 10 |

La paginación permite:

- Consultar el número total de resultados.
- Acceder a la página anterior.
- Acceder a la página siguiente.
- Seleccionar una página concreta.
- Mantener los filtros y la ordenación al cambiar de página.

Esta funcionalidad evita mostrar todos los registros simultáneamente y mejora la navegación.

## 14. Validaciones

Las validaciones se han implementado tanto en los formularios HTML como en las entidades y los servicios Java.

### 14.1. Validaciones de eventos

- El nombre es obligatorio.
- La categoría es obligatoria.
- Las fechas de inicio y finalización son obligatorias.
- La fecha de finalización debe ser posterior a la de inicio.
- El aforo máximo debe ser positivo.
- El aforo máximo no puede superar la capacidad del lugar.
- El precio no puede ser negativo.
- El precio admite hasta dos decimales.
- El lugar es obligatorio.
- El organizador es obligatorio.
- El estado es obligatorio.
- La descripción tiene una longitud máxima de 2000 caracteres.
- La URL de la imagen debe tener un formato válido cuando se introduce.

La fecha de creación se genera automáticamente y se conserva cuando se modifica el evento.

### 14.2. Validaciones de lugares

- El nombre es obligatorio.
- La dirección es obligatoria.
- La ciudad es obligatoria.
- La provincia es obligatoria.
- El código postal debe contener cinco dígitos.
- La capacidad debe ser superior a cero.
- La latitud debe encontrarse entre -90 y 90.
- La longitud debe encontrarse entre -180 y 180.
- Las coordenadas deben introducirse conjuntamente o dejarse ambas vacías.
- No se puede reducir la capacidad de un lugar por debajo del aforo máximo de sus eventos asociados.

### 14.3. Validaciones de organizadores

- El nombre es obligatorio.
- El correo electrónico es obligatorio.
- El correo electrónico debe tener un formato válido.
- El teléfono debe tener un formato válido si se introduce.
- La página web debe utilizar una URL válida si se introduce.
- La descripción tiene una longitud máxima de 1000 caracteres.

### 14.4. Validaciones utilizadas

Entre las anotaciones de Jakarta Validation utilizadas se encuentran:

- `@NotBlank`
- `@NotNull`
- `@Min`
- `@DecimalMin`
- `@DecimalMax`
- `@Digits`
- `@Email`
- `@Pattern`
- `@Size`

Las reglas que requieren comparar diferentes atributos o consultar otras entidades se han implementado en la capa de servicios.

## 15. Integración de Google Maps Embed API

### 15.1. Objetivo

Google Maps Embed se utiliza para mostrar la ubicación del lugar donde se celebra un evento.

Su incorporación permite que los usuarios puedan localizar el recinto directamente desde la página de detalle.

### 15.2. Justificación de la API

Se ha elegido Google Maps Embed porque permite integrar mapas interactivos mediante un iframe sin necesidad de desarrollar un sistema cartográfico propio.

Además, facilita la visualización de direcciones y coordenadas geográficas.

### 15.3. Implementación

Se ha creado la clase `GoogleMapsService`, encargada de generar la URL del mapa.

El funcionamiento es el siguiente:

1. Se obtiene el lugar asociado al evento.
2. Se comprueba que existe una clave de API configurada.
3. Si el lugar tiene coordenadas, se utilizan para generar la consulta.
4. Si no tiene coordenadas, se utiliza su dirección postal.
5. Se genera la URL de Google Maps Embed.
6. El controlador envía la URL a la vista.
7. Thymeleaf muestra el mapa mediante un iframe.

### 15.4. Configuración

La clave se configura mediante el archivo local `.env`.

```properties
GOOGLE_MAPS_API_KEY=TU_CLAVE
```

En `application.properties` se utiliza:

```properties
google.maps.api.key=${GOOGLE_MAPS_API_KEY:}
```

La clave real no debe almacenarse directamente en el código fuente ni subirse al repositorio.

Como la clave utilizada por Maps Embed puede verse desde el navegador, debe restringirse a los sitios web autorizados y a Maps Embed API.

### 15.5. Gestión de errores

Si no existe una clave configurada o no se dispone del lugar, se muestra un mensaje indicando que el mapa no está disponible.

Los errores de autorización o conexión que se produzcan dentro del iframe dependen del servicio de Google Maps y no se detectan directamente desde el servicio Java.

### 15.6. Resultado

La integración básica de Google Maps Embed ha sido comprobada correctamente durante las pruebas manuales.

Documentación oficial:

https://developers.google.com/maps/documentation/embed/get-started

## 16. Integración de Open-Meteo API

### 16.1. Objetivo

Open-Meteo permite consultar la previsión meteorológica del lugar y la fecha de celebración de un evento.

Esta funcionalidad resulta especialmente útil para los eventos que se celebran al aire libre.

### 16.2. Justificación de la API

Se ha elegido Open-Meteo porque proporciona información meteorológica mediante peticiones HTTP y respuestas JSON.

Su API pública permite realizar consultas para usos no comerciales sin necesidad de utilizar una clave de API, respetando sus condiciones de uso.

### 16.3. Implementación

Se ha creado la clase `OpenMeteoService`, encargada de realizar las peticiones HTTP mediante `RestClient`.

También se ha creado la clase `MeteorologiaDTO` para almacenar la información meteorológica necesaria.

El funcionamiento es el siguiente:

1. Se comprueba que el evento se celebra al aire libre.
2. Se obtienen las coordenadas del lugar.
3. Se obtiene la fecha de inicio del evento.
4. Se comprueba que la fecha está dentro del intervalo de previsión utilizado.
5. Se realiza una petición HTTP a Open-Meteo.
6. Se procesa la respuesta JSON.
7. Se almacenan los resultados en el DTO.
8. Se envían los datos al controlador.
9. Se muestra la información en la página de detalle.

### 16.4. Información meteorológica

La información mostrada incluye:

| Dato | Descripción |
|---|---|
| Temperatura máxima | Temperatura máxima diaria en grados Celsius. |
| Temperatura mínima | Temperatura mínima diaria en grados Celsius. |
| Probabilidad de lluvia | Probabilidad máxima diaria de precipitación. |
| Estado del tiempo | Descripción obtenida a partir del código meteorológico. |

Los códigos meteorológicos se convierten en descripciones comprensibles como despejado, nublado, lluvia, nieve o tormenta.

### 16.5. Configuración

En `application.properties` se establece la dirección de la API:

```properties
openmeteo.api.url=https://api.open-meteo.com/v1/forecast
```

Las consultas utilizan la zona horaria `Europe/Madrid`.

### 16.6. Limitaciones

La previsión se muestra únicamente cuando:

- El evento se celebra al aire libre.
- El lugar dispone de coordenadas.
- La fecha no pertenece al pasado.
- La fecha está dentro de los próximos 16 días, incluyendo el día actual.
- La API devuelve los datos necesarios.

La previsión corresponde al día de inicio del evento y no a una hora concreta ni a todos los días de un evento de varias jornadas.

### 16.7. Gestión de errores

Se han establecido tiempos máximos de conexión y lectura para evitar que una petición externa bloquee la aplicación durante demasiado tiempo.

- Tiempo máximo de conexión: 3 segundos.
- Tiempo máximo de lectura: 5 segundos.

Si se produce un error de conexión, una respuesta incorrecta o no existen datos disponibles, el servicio devuelve un resultado vacío y la aplicación muestra un mensaje informativo.

De esta manera, el resto de la información del evento continúa disponible.

### 16.8. Resultado

La integración básica de Open-Meteo ha sido comprobada correctamente durante las pruebas manuales.

Documentación oficial:

https://open-meteo.com/en/docs

## 17. Gestión de errores

Se han implementado diferentes mecanismos para controlar los errores de la aplicación.

### 17.1. Errores de formularios

Los errores de validación se muestran junto a los campos correspondientes.

Los errores relacionados con las reglas de negocio se muestran mediante mensajes informativos en el formulario.

### 17.2. Errores de integridad

Se controla la eliminación de lugares y organizadores que tienen eventos asociados.

Cuando se intenta realizar una eliminación no permitida, se muestra un mensaje de error.

### 17.3. Error 404

Se ha desarrollado una página personalizada para los recursos que no existen.

También se devuelve este error cuando se intenta consultar públicamente un evento que no está publicado.

Archivo:

`templates/error/404.html`

### 17.4. Error 500

Se ha desarrollado una página personalizada para los errores internos del servidor.

Archivo:

`templates/error/500.html`

El objetivo es evitar mostrar información técnica innecesaria al usuario.

La comprobación específica mediante un error interno controlado queda pendiente de confirmación.

## 18. Diseño de la interfaz

La interfaz se ha desarrollado utilizando HTML, Thymeleaf, Bootstrap y CSS personalizado.

Se ha buscado mantener un diseño sencillo, profesional y coherente entre las diferentes páginas.

Las principales características son:

- Diseño adaptable a diferentes tamaños de pantalla.
- Formularios organizados.
- Tablas responsive.
- Tarjetas para los eventos.
- Botones diferenciados según su función.
- Mensajes de éxito y error.
- Confirmaciones de eliminación.
- Paginación visual.
- Mapas adaptables al ancho disponible.
- Información meteorológica organizada.

Los estilos personalizados se encuentran en:

`src/main/resources/static/css/styles.css`

La barra de navegación definitiva se incorporará cuando se unifiquen las interfaces de los diferentes módulos.

## 19. Datos de prueba

Se ha desarrollado la clase `EventosSeeder`, que implementa la interfaz `CommandLineRunner`.

Su función es generar automáticamente datos de ejemplo al iniciar la aplicación con el perfil de desarrollo activo.

Los datos generados son:

| Entidad | Cantidad prevista |
|---|---:|
| Lugares | 20 |
| Organizadores | 20 |
| Eventos | 40 |
| Total | 80 |

Los lugares incluyen direcciones y coordenadas de diferentes ciudades.

Los organizadores contienen datos de contacto ficticios.

Los eventos incluyen diferentes categorías, precios, fechas, estados y tipos de celebración.

Esto permite comprobar las funcionalidades de búsqueda, filtros, ordenación, paginación y APIs.

El seeder comprueba la cantidad de registros existentes antes de generar nuevos datos, evitando superar innecesariamente las cantidades previstas en cada arranque.

Para activar el perfil de desarrollo se puede utilizar:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

## 20. Configuración y ejecución

### 20.1. Requisitos

- Java 25.
- MySQL.
- Maven Wrapper.
- Conexión a Internet para las APIs externas.
- Clave de Google Maps Embed API.

### 20.2. Base de datos

Crear la base de datos:

```sql
CREATE DATABASE IF NOT EXISTS gestion_eventos;
```

### 20.3. Variables de configuración

Crear un archivo `.env` en la raíz del proyecto.

```properties
DB_URL=jdbc:mysql://localhost:3306/gestion_eventos
DB_USERNAME=TU_USUARIO
DB_PASSWORD=TU_CONTRASEÑA
GOOGLE_MAPS_API_KEY=TU_CLAVE
```

Los valores deben sustituirse por los correspondientes al entorno local.

El archivo `.env` debe estar incluido en `.gitignore`.

### 20.4. Configuración de Spring Boot

La configuración correspondiente al módulo utiliza las siguientes propiedades:

```properties
spring.application.name=eventos

spring.config.import=optional:file:./.env[.properties]

server.port=8080

spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/gestion_eventos}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

spring.thymeleaf.cache=false

google.maps.api.key=${GOOGLE_MAPS_API_KEY:}
openmeteo.api.url=https://api.open-meteo.com/v1/forecast
```

Esta configuración está orientada al entorno de desarrollo y deberá combinarse con las propiedades del resto de los módulos.

### 20.5. Ejecución en Windows

```powershell
.\mvnw.cmd spring-boot:run
```

### 20.6. Ejecución en Linux

```bash
./mvnw spring-boot:run
```

La aplicación estará disponible en:

http://localhost:8080

## 21. Rutas de la aplicación

### 21.1. Rutas públicas

| Método | Ruta | Funcionalidad |
|---|---|---|
| GET | `/eventos` | Catálogo público. |
| GET | `/eventos/{id}` | Detalle de un evento. |

### 21.2. Administración de eventos

| Método | Ruta | Funcionalidad |
|---|---|---|
| GET | `/admin/eventos` | Listado de eventos. |
| GET | `/admin/eventos/nuevo` | Formulario de creación. |
| GET | `/admin/eventos/editar/{id}` | Formulario de edición. |
| POST | `/admin/eventos/guardar` | Guardar un evento. |
| POST | `/admin/eventos/eliminar/{id}` | Eliminar un evento. |

### 21.3. Administración de lugares

| Método | Ruta | Funcionalidad |
|---|---|---|
| GET | `/admin/lugares` | Listado de lugares. |
| GET | `/admin/lugares/nuevo` | Formulario de creación. |
| GET | `/admin/lugares/editar/{id}` | Formulario de edición. |
| POST | `/admin/lugares/guardar` | Guardar un lugar. |
| POST | `/admin/lugares/eliminar/{id}` | Eliminar un lugar. |

### 21.4. Administración de organizadores

| Método | Ruta | Funcionalidad |
|---|---|---|
| GET | `/admin/organizadores` | Listado de organizadores. |
| GET | `/admin/organizadores/nuevo` | Formulario de creación. |
| GET | `/admin/organizadores/editar/{id}` | Formulario de edición. |
| POST | `/admin/organizadores/guardar` | Guardar un organizador. |
| POST | `/admin/organizadores/eliminar/{id}` | Eliminar un organizador. |

Las rutas administrativas están preparadas para quedar protegidas mediante los permisos correspondientes al rol ADMIN durante la integración con Spring Security.

## 22. Pruebas manuales

Durante el desarrollo se han realizado pruebas manuales desde el navegador para comprobar el funcionamiento del módulo.

| Funcionalidad | Resultado |
|---|---|
| CRUD de eventos | Correcto |
| CRUD de lugares | Correcto |
| CRUD de organizadores | Correcto |
| Validaciones de eventos | Correcto |
| Validaciones de lugares | Correcto |
| Validaciones de organizadores | Correcto |
| Búsqueda avanzada | Correcto |
| Filtros simultáneos | Correcto |
| Ordenación | Correcto |
| Paginación | Correcto |
| Catálogo público | Correcto |
| Detalle público | Correcto |
| Restricciones de eliminación | Correcto |
| Google Maps Embed | Correcto |
| Open-Meteo | Correcto |
| Diseño responsive | Correcto |
| Persistencia de datos | Correcto |
| Generación de datos de prueba | Correcto |
| Página 404 | Correcto |
| Página 500 mediante error controlado | Pendiente de confirmación |
| Casos de fallo de las APIs | Pendiente de confirmación |
| Permisos definitivos de usuarios | Pendiente de integración |

Las pruebas realizadas han permitido comprobar las principales funcionalidades del módulo antes de su integración con el resto del proyecto.

## 23. Pruebas unitarias

Se han desarrollado 20 pruebas unitarias utilizando JUnit y Mockito.

Las pruebas se centran en comprobar la lógica de negocio de los servicios sin necesidad de realizar operaciones reales sobre la base de datos.

### 23.1. EventoServiceTest

Contiene ocho pruebas:

1. Guardar un evento correctamente.
2. Rechazar fechas incorrectas.
3. Rechazar un aforo superior a la capacidad del lugar.
4. Rechazar un aforo negativo.
5. Rechazar un precio negativo.
6. Permitir un evento gratuito.
7. Rechazar un evento sin lugar.
8. Rechazar un evento sin organizador.

### 23.2. LugarServiceTest

Contiene siete pruebas:

1. Guardar un lugar correctamente.
2. Rechazar una capacidad negativa.
3. Rechazar coordenadas incompletas.
4. Rechazar una capacidad insuficiente para los eventos asociados.
5. Buscar un lugar existente.
6. Buscar un lugar inexistente.
7. Eliminar un lugar.

### 23.3. OrganizadorServiceTest

Contiene cinco pruebas:

1. Guardar un organizador correctamente.
2. Listar los organizadores.
3. Buscar un organizador existente.
4. Buscar un organizador inexistente.
5. Eliminar un organizador.

### 23.4. Ejecución

Para ejecutar únicamente las pruebas correspondientes al módulo:

```powershell
.\mvnw.cmd "-Dtest=EventoServiceTest,LugarServiceTest,OrganizadorServiceTest" test
```

### 23.5. Resultados

| Clase | Número de pruebas | Resultado |
|---|---:|---|
| EventoServiceTest | 8 | Superadas |
| LugarServiceTest | 7 | Superadas |
| OrganizadorServiceTest | 5 | Superadas |
| Total | 20 | Superadas |

La ejecución de las pruebas unitarias del módulo ha sido superada durante el desarrollo.

Estas pruebas comprueban la lógica de los servicios, pero no sustituyen las pruebas de integración de la base de datos, la seguridad, los controladores o las APIs externas.

## 24. Seguridad

El módulo se ha desarrollado teniendo en cuenta la estructura de seguridad acordada para el proyecto.

Las operaciones administrativas se encuentran bajo la ruta `/admin/**`, mientras que el catálogo y el detalle de los eventos se encuentran bajo `/eventos`.

Las operaciones que modifican o eliminan información se realizan mediante peticiones POST.

La configuración definitiva de autenticación, autorización, roles y protección CSRF se comprobará durante la integración con el módulo de seguridad.

También se evita almacenar contraseñas y claves de APIs directamente en el repositorio.

## 25. Control de versiones

El desarrollo se ha realizado en la rama:

```text
feature/eventos
```

La organización de ramas del proyecto permite que cada integrante desarrolle su módulo de forma independiente.

La rama `develop` se utiliza para integrar los diferentes módulos y la rama `main` para mantener la versión estable del proyecto.

Para guardar los cambios:

```bash
git status
git add .
git commit -m "Modulo de eventos completo con APIs y pruebas"
git push origin feature/eventos
```

Antes de realizar el commit, se debe comprobar que no se incluyen archivos con información sensible.

La integración definitiva se realizará mediante una Pull Request hacia la rama `develop`.

## 26. Integración con otros módulos

El módulo de eventos está preparado para integrarse con las funcionalidades desarrolladas por los demás integrantes del proyecto.

### 26.1. Integración con autenticación y seguridad

Responsabilidad compartida con la Persona 1.

Se deberá comprobar:

- Acceso público al catálogo y al detalle.
- Acceso exclusivo de administradores a los CRUD.
- Protección de las operaciones de creación, modificación y eliminación.
- Integración de la barra de navegación según los roles.
- Funcionamiento de la protección CSRF.

### 26.2. Integración con asistentes y tickets

Responsabilidad compartida con la Persona 3.

Se deberá incorporar:

- Inscripción de usuarios a eventos.
- Consulta de plazas disponibles.
- Control de aforo.
- Generación de tickets.
- Restricciones de inscripción según el estado y la fecha del evento.
- Control de eliminación de eventos con asistentes asociados.

### 26.3. Integración con auditoría

Responsabilidad compartida con la Persona 4.

Se deberán registrar las operaciones de creación, modificación y eliminación realizadas sobre las tres entidades.

| Entidad | Creación | Modificación | Eliminación |
|---|---|---|---|
| Evento | Pendiente | Pendiente | Pendiente |
| Lugar | Pendiente | Pendiente | Pendiente |
| Organizador | Pendiente | Pendiente | Pendiente |

La auditoría se incorporará desde la capa de servicios utilizando la implementación común desarrollada por el responsable de dicho módulo.

## 27. Capturas de pantalla

Las siguientes capturas deberán incorporarse a la documentación como evidencia del funcionamiento de la aplicación.

### 27.1. Listado administrativo de eventos

*Insertar captura del listado de eventos.*

### 27.2. Formulario de creación de eventos

*Insertar captura del formulario de eventos.*

### 27.3. Listado administrativo de lugares

*Insertar captura del listado de lugares.*

### 27.4. Listado administrativo de organizadores

*Insertar captura del listado de organizadores.*

### 27.5. Catálogo público

*Insertar captura del catálogo público de eventos.*

### 27.6. Búsqueda avanzada y filtros

*Insertar captura de una búsqueda con varios filtros aplicados.*

### 27.7. Paginación

*Insertar captura de un listado con paginación.*

### 27.8. Google Maps Embed

*Insertar captura del mapa integrado en el detalle de un evento.*

### 27.9. Open-Meteo

*Insertar captura de la previsión meteorológica de un evento al aire libre.*

### 27.10. Validaciones

*Insertar captura de un formulario mostrando un error de validación.*

### 27.11. Diseño responsive

*Insertar captura del catálogo desde la simulación de un dispositivo móvil.*

### 27.12. Pruebas unitarias

*Insertar captura de la terminal mostrando el resultado de las pruebas unitarias.*

## 28. Estado final del módulo

### Funcionalidades completadas

- [x] Entidades y relaciones.
- [x] Repositorios JPA.
- [x] Servicios y lógica de negocio.
- [x] Controladores administrativos.
- [x] Controlador público.
- [x] CRUD de eventos.
- [x] CRUD de lugares.
- [x] CRUD de organizadores.
- [x] Catálogo público.
- [x] Detalle público.
- [x] Búsqueda avanzada.
- [x] Filtros simultáneos.
- [x] Ordenación.
- [x] Paginación.
- [x] Validaciones.
- [x] Google Maps Embed.
- [x] Open-Meteo.
- [x] Datos de prueba.
- [x] Páginas de error implementadas.
- [x] Diseño responsive.
- [x] Pruebas manuales principales.
- [x] Pruebas unitarias.
- [x] Documentación individual.

### Tareas pendientes

- [ ] Confirmar los casos de fallo de las APIs.
- [ ] Comprobar la página 500 mediante un error controlado.
- [ ] Integración definitiva con Spring Security.
- [ ] Integración con asistentes y tickets.
- [ ] Integración con auditoría.
- [ ] Incorporación de la barra de navegación común.
- [ ] Incorporación de capturas de pantalla.
- [ ] Pruebas de integración del proyecto completo.
- [ ] Pull Request a `develop`.
- [ ] Preparación de la defensa individual.

## 29. Conclusión

Durante el desarrollo de este módulo se ha implementado un sistema de gestión de eventos, lugares y organizadores utilizando Spring Boot y una arquitectura MVC.

Se han desarrollado las operaciones CRUD, las relaciones entre entidades, las validaciones y las funcionalidades de búsqueda, filtrado, ordenación y paginación.

También se ha creado un catálogo público que permite consultar los eventos publicados y acceder a su información detallada.

La integración de Google Maps Embed y Open-Meteo aporta información adicional de utilidad para los usuarios, permitiendo consultar tanto la ubicación como las condiciones meteorológicas previstas.

Las funcionalidades principales han sido comprobadas mediante pruebas manuales y se han superado las 20 pruebas unitarias desarrolladas para los servicios.

El desarrollo individual del módulo se encuentra completado en sus funcionalidades principales y preparado para su integración con el resto del proyecto.

Este trabajo me ha permitido aplicar los conocimientos adquiridos durante el ciclo de Desarrollo de Aplicaciones Web, especialmente en el desarrollo backend, la gestión de bases de datos, la integración de APIs externas y el trabajo colaborativo mediante Git.

## 30. Referencias

- Spring Boot: https://spring.io/projects/spring-boot
- Spring Data JPA: https://spring.io/projects/spring-data-jpa
- Spring Security: https://spring.io/projects/spring-security
- Thymeleaf: https://www.thymeleaf.org/
- Bootstrap: https://getbootstrap.com/
- MySQL: https://dev.mysql.com/doc/
- Google Maps Embed API: https://developers.google.com/maps/documentation/embed
- Open-Meteo: https://open-meteo.com/en/docs
- JUnit: https://junit.org/
- Mockito: https://site.mockito.org/
- Git: https://git-scm.com/

---

**Autor:** Diego Soto de la Flor  
**Curso:** 2.º Desarrollo de Aplicaciones Web  
**Módulo del proyecto:** Gestión de eventos, lugares y organizadores  
**Rama:** `feature/eventos`