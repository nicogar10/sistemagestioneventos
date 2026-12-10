# Módulo de gestión de eventos

**Proyecto:** Sistema de Gestión de Eventos con Spring Boot  
**Autor:** Diego Soto de la Flor  
**Curso:** 2.º DAW  
**Responsabilidad:** Persona 2  
**Rama:** `feature/eventos`

## 1. Introducción

Este módulo se encarga de gestionar los eventos, los lugares donde se celebran y sus organizadores. También permite a los usuarios consultar un catálogo público de eventos y acceder a su información detallada.

El objetivo es facilitar tanto la administración de los eventos como su consulta por parte de los usuarios.

## 2. Tecnologías utilizadas

- Java 25.
- Spring Boot 4.1.3.
- Spring MVC.
- Spring Data JPA.
- Hibernate.
- MySQL.
- Thymeleaf.
- Bootstrap.
- CSS3.
- Lombok.
- Jakarta Validation.
- JUnit y Mockito.
- Maven.
- Git y GitHub.

## 3. Arquitectura del módulo

El módulo sigue el patrón de arquitectura MVC, separando las diferentes responsabilidades de la aplicación.

| Capa | Responsabilidad |
|---|---|
| Model | Define las entidades y sus atributos. |
| Repository | Gestiona el acceso a la base de datos. |
| Service | Contiene la lógica de negocio y las validaciones. |
| Controller | Gestiona las peticiones HTTP. |
| Templates | Contiene las vistas HTML con Thymeleaf. |
| Config | Contiene la configuración y la generación de datos de prueba. |

Esta separación facilita el mantenimiento del código, la realización de pruebas y el trabajo en equipo.

## 4. Modelo de datos

### 4.1. Evento

Representa un evento disponible dentro del sistema.

Sus principales atributos son:

- Identificador.
- Nombre y descripción.
- Fecha de inicio y finalización.
- Categoría.
- Aforo máximo.
- Precio.
- Indicador de evento al aire libre.
- URL de la imagen.
- Estado.
- Fecha de creación.
- Lugar asociado.
- Organizador asociado.

Los estados posibles de un evento son BORRADOR, PUBLICADO, CANCELADO y FINALIZADO.

### 4.2. Lugar

Representa el espacio donde se celebra un evento.

Contiene el nombre, dirección, ciudad, provincia, código postal, latitud, longitud y capacidad máxima.

Las coordenadas se utilizarán para integrar los servicios externos de mapas y meteorología.

### 4.3. Organizador

Representa la persona o entidad responsable de organizar un evento.

Contiene el nombre, correo electrónico, teléfono, descripción y página web.

## 5. Relaciones entre entidades

Un lugar puede estar asociado a varios eventos, pero cada evento se celebra en un único lugar.

Un organizador puede organizar varios eventos, pero cada evento tiene un único organizador.

Ambas relaciones se han implementado mediante la anotación `@ManyToOne`, utilizando carga diferida mediante `FetchType.LAZY`.

## 6. Funcionalidades desarrolladas

### 6.1. Gestión de eventos

El administrador puede crear, consultar, modificar y eliminar eventos.

### 6.2. Gestión de lugares

El administrador puede gestionar los lugares disponibles y establecer su capacidad máxima.

### 6.3. Gestión de organizadores

El administrador puede gestionar los datos de contacto y la información de los organizadores.

### 6.4. Catálogo público

El catálogo permite consultar los eventos cuyo estado es PUBLICADO.

Los eventos se muestran mediante tarjetas que contienen su nombre, categoría, fecha, ubicación y precio.

### 6.5. Detalle del evento

Cada evento dispone de una página individual donde se muestra su información completa, incluyendo los datos del lugar y del organizador.

## 7. Búsqueda, filtros y paginación

Se ha implementado un sistema de búsqueda avanzada mediante consultas JPQL.

Los eventos pueden filtrarse simultáneamente por:

- Nombre.
- Categoría.
- Lugar.
- Organizador.
- Rango de fechas.
- Estado, desde la administración.

También se permite ordenar los resultados por nombre, fecha y precio.

Los lugares pueden filtrarse por nombre, ciudad y provincia, mientras que los organizadores pueden filtrarse por nombre y correo electrónico.

La paginación se realiza mediante las clases `Page`, `Pageable` y `PageRequest` de Spring Data.

El catálogo público muestra seis eventos por página y los listados administrativos muestran diez registros por página.

## 8. Validaciones

Se han implementado validaciones tanto en los formularios HTML como en el backend.

Entre las principales validaciones se encuentran:

- Comprobación de campos obligatorios.
- Formato del correo electrónico.
- Formato del teléfono y código postal.
- Capacidad y aforo superiores a cero.
- Precio no negativo.
- Fecha de finalización posterior a la de inicio.
- Aforo del evento no superior a la capacidad del lugar.
- Coordenadas geográficas válidas.
- Comprobación básica del formato de las URL.
- Protección frente a la reducción de capacidad de lugares con eventos asociados.

Los errores de validación se muestran mediante mensajes en los formularios.

## 9. Rutas principales

| Ruta | Funcionalidad |
|---|---|
| `/eventos` | Catálogo público |
| `/eventos/{id}` | Detalle de un evento |
| `/admin/eventos` | Administración de eventos |
| `/admin/lugares` | Administración de lugares |
| `/admin/organizadores` | Administración de organizadores |

Las operaciones de guardado y eliminación utilizan peticiones POST.

El acceso definitivo según los roles de usuario se comprobará durante la integración con el módulo de seguridad.

## 10. Datos de prueba

Se ha desarrollado una clase llamada `EventosSeeder`, que implementa la interfaz `CommandLineRunner`.

Esta clase genera automáticamente datos de prueba cuando se activa el perfil de desarrollo.

| Entidad | Cantidad objetivo |
|---|---:|
| Lugar | 20 |
| Organizador | 20 |
| Evento | 40 |

Los eventos tienen diferentes categorías, precios, fechas y estados, permitiendo comprobar los filtros y la paginación.

Los datos existentes se conservan y únicamente se añaden registros hasta alcanzar las cantidades establecidas.

## 11. Diseño de la interfaz

Las vistas se han desarrollado mediante HTML, Thymeleaf, Bootstrap y una hoja de estilos CSS propia.

Se ha buscado una apariencia uniforme, sencilla y adaptable a diferentes tamaños de pantalla.

También se han preparado páginas de error personalizadas para los códigos HTTP 404 y 500.

## 12. Integración de APIs externas

### 12.1. Google Maps Embed

Su objetivo es mostrar un mapa con la ubicación del lugar donde se celebra cada evento.

Estado: pendiente de completar y verificar.

### 12.2. Open-Meteo

Su objetivo es mostrar información meteorológica para los eventos al aire libre cuya fecha se encuentre dentro del periodo disponible de predicción.

Estado: pendiente de implementación y verificación.

## 13. Pruebas automáticas

Se han preparado pruebas unitarias mediante JUnit y Mockito.

| Clase | Número de pruebas |
|---|---:|
| EventoServiceTest | 8 |
| LugarServiceTest | 7 |
| OrganizadorServiceTest | 5 |
| Total | 20 |

Estas pruebas comprueban las principales operaciones y reglas de negocio de los servicios.

Estado: pendiente de ejecución y registro de resultados.

## 14. Control de versiones

El desarrollo del módulo se realiza en la rama `feature/eventos`.

Una vez finalizado y comprobado su funcionamiento, se integrará en la rama `develop` mediante una Pull Request.

## 15. Capturas de pantalla

Pendientes de incorporar tras las pruebas finales:

- Catálogo público.
- Detalle de un evento.
- Listado de eventos.
- Listado de lugares.
- Listado de organizadores.
- Formularios de creación y edición.
- Búsqueda avanzada y filtros.
- Paginación.
- Mensajes de validación.
- Google Maps Embed.
- Previsión meteorológica.
- Resultados de las pruebas automáticas.

## 16. Conclusión

El módulo permite gestionar de forma organizada los eventos, lugares y organizadores mediante una aplicación web desarrollada con Spring Boot.

La separación por capas facilita el mantenimiento y la integración con los módulos desarrollados por el resto del equipo.

La integración de las APIs externas, las pruebas finales y la comprobación conjunta de seguridad y auditoría completarán el desarrollo del módulo.