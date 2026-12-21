-- Persona 4. Historial ficticio para una base local de desarrollo.
-- En Workbench selecciona gestion_eventos y usa UTF-8.
-- Requiere las tablas creadas por Spring y los usuarios de datos_prueba_persona1.sql.
-- Estas filas ilustran la auditoría. No ejecutan las acciones ni modifican las cuentas.
-- Cada descripción contiene una marca única para poder repetir la carga sin duplicados.

INSERT INTO auditorias
    (fecha_hora, usuario_id, nombre_usuario, accion, entidad, entidad_id, descripcion)
SELECT
    datos.fecha,
    actor.id,
    CASE WHEN datos.correo IS NULL THEN 'Anónimo'
         ELSE CONCAT(actor.nombre, ' ', actor.apellidos) END,
    datos.accion,
    datos.entidad,
    destino.id,
    datos.descripcion
FROM (
    -- Cada fila indica fecha, responsable, acción, recurso, cuenta afectada y descripción.
    SELECT '2026-12-10 09:00:00' AS fecha, 'admin@eventos.test' AS correo,
           'LOGIN' AS accion, 'Usuario' AS entidad, 'admin@eventos.test' AS cuenta,
           '[DEMO P4 01] Inicio de sesión en el panel.' AS descripcion
    UNION ALL SELECT '2026-12-10 09:02:00', 'admin@eventos.test', 'CONSULTAR', 'Usuario', NULL,
           '[DEMO P4 02] Consulta del listado de usuarios. Página 1.'
    UNION ALL SELECT '2026-12-10 09:03:00', 'admin@eventos.test', 'CONSULTAR', 'Usuario', NULL,
           '[DEMO P4 03] Consulta del listado de usuarios. Página 2.'
    UNION ALL SELECT '2026-12-10 09:04:00', 'admin@eventos.test', 'DESACTIVAR', 'Usuario', 'usuario20@eventos.test',
           '[DEMO P4 04] Cuenta desactivada.'
    UNION ALL SELECT '2026-12-10 09:06:00', 'admin@eventos.test', 'CONSULTAR', 'Auditoria', NULL,
           '[DEMO P4 05] Revisión de los cambios en las cuentas.'
    UNION ALL SELECT '2026-12-10 09:07:00', 'admin@eventos.test', 'EXPORTAR', 'Auditoria', NULL,
           '[DEMO P4 06] Generación del informe de actividad en CSV.'
    UNION ALL SELECT '2026-12-10 09:10:00', 'admin@eventos.test', 'LOGOUT', 'Usuario', 'admin@eventos.test',
           '[DEMO P4 07] Cierre de sesión del administrador.'
    UNION ALL SELECT '2026-12-11 12:00:00', NULL, 'CONSULTAR', 'Evento', NULL,
           '[DEMO P4 08] Consulta pública del catálogo.'
    UNION ALL SELECT '2026-12-11 12:01:00', 'usuario01@eventos.test', 'LOGIN', 'Usuario', 'usuario01@eventos.test',
           '[DEMO P4 09] Inicio de sesión de usuario.'
    UNION ALL SELECT '2026-12-11 12:03:00', 'usuario01@eventos.test', 'CONSULTAR', 'Evento', NULL,
           '[DEMO P4 10] Búsqueda de eventos por fecha.'
    UNION ALL SELECT '2026-12-11 12:04:00', 'usuario01@eventos.test', 'MODIFICAR', 'Usuario', 'usuario01@eventos.test',
           '[DEMO P4 11] Actualización de la foto de perfil.'
    UNION ALL SELECT '2026-12-11 12:05:00', 'usuario01@eventos.test', 'CONSULTAR', 'Ticket', NULL,
           '[DEMO P4 12] Consulta de los tickets propios.'
    UNION ALL SELECT '2026-12-11 12:07:00', 'usuario01@eventos.test', 'LOGOUT', 'Usuario', 'usuario01@eventos.test',
           '[DEMO P4 13] Cierre de sesión de usuario.'
    UNION ALL SELECT '2026-12-12 10:00:00', 'admin2@eventos.test', 'LOGIN', 'Usuario', 'admin2@eventos.test',
           '[DEMO P4 14] Inicio de sesión en el panel.'
    UNION ALL SELECT '2026-12-12 10:02:00', 'admin2@eventos.test', 'CONSULTAR', 'Usuario', NULL,
           '[DEMO P4 15] Consulta del listado de usuarios. Página 1.'
    UNION ALL SELECT '2026-12-12 10:03:00', 'admin2@eventos.test', 'ACTIVAR', 'Usuario', 'usuario20@eventos.test',
           '[DEMO P4 16] Cuenta reactivada.'
    UNION ALL SELECT '2026-12-12 10:08:00', 'admin2@eventos.test', 'DESACTIVAR', 'Usuario', 'usuario20@eventos.test',
           '[DEMO P4 17] Cuenta desactivada de nuevo.'
    UNION ALL SELECT '2026-12-12 10:09:00', 'admin2@eventos.test', 'CONSULTAR', 'Auditoria', NULL,
           '[DEMO P4 18] Consulta del historial de auditoría. Página 1.'
    UNION ALL SELECT '2026-12-12 10:12:00', 'admin2@eventos.test', 'EXPORTAR', 'Auditoria', NULL,
           '[DEMO P4 19] Exportación de las operaciones filtradas.'
    UNION ALL SELECT '2026-12-12 10:15:00', 'admin2@eventos.test', 'LOGOUT', 'Usuario', 'admin2@eventos.test',
           '[DEMO P4 20] Cierre de sesión del administrador.'
) AS datos
LEFT JOIN usuarios AS actor ON actor.email = datos.correo
LEFT JOIN usuarios AS destino ON destino.email = datos.cuenta
LEFT JOIN auditorias AS previa ON previa.descripcion = datos.descripcion
WHERE previa.id IS NULL
  AND (datos.correo IS NULL OR actor.id IS NOT NULL)
  AND (datos.cuenta IS NULL OR destino.id IS NOT NULL)
ORDER BY datos.fecha;

-- Resultado esperado con los usuarios de prueba cargados, incluso tras repetir el script.
-- registros_demo = 20 y descripciones_distintas = 20.
SELECT COUNT(*) AS registros_demo, COUNT(DISTINCT descripcion) AS descripciones_distintas
FROM auditorias
WHERE descripcion LIKE '[DEMO P4 %';
