-- Persona 3. Datos ficticios de asistentes y tickets para MySQL 8.
-- Ejecutar el archivo completo en una pestaña nueva de Workbench, con Spring detenido.
-- Seleccionar antes el esquema local de la demo. Se requieren los usuarios de
-- datos_prueba_persona1.sql y los eventos creados por EventosSeeder (perfil dev).
-- La carga no usa la aplicación, no envía correos y no inventa auditorías.
-- Si Workbench informa de un error antes del COMMIT, ejecutar ROLLBACK en esa pestaña.

SELECT DATABASE() AS esquema;
DROP TEMPORARY TABLE IF EXISTS demo_p3_altas;
CREATE TEMPORARY TABLE demo_p3_altas (
    numero INT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    evento_id BIGINT NOT NULL UNIQUE
) ENGINE=InnoDB;

START TRANSACTION;
SET @antes_a = (SELECT COUNT(*) FROM asistentes);
SET @antes_t = (SELECT COUNT(*) FROM tickets);
SET @faltan = 20 - LEAST(20, @antes_a, @antes_t);
SET @ahora = NOW(6);

-- Se reserva como máximo una plaza por evento. Se excluyen todos los eventos
-- que ya tienen asistentes, incluso si su inscripción fue cancelada.
INSERT INTO demo_p3_altas (numero, usuario_id, evento_id)
SELECT disponibles.numero, u.id, disponibles.id
FROM (
    SELECT e.id, ROW_NUMBER() OVER (ORDER BY e.fecha_inicio, e.id) AS numero
    FROM eventos e
    WHERE e.estado = 'PUBLICADO'
      AND e.fecha_inicio > @ahora
      AND e.aforo_maximo >= 1
      AND e.descripcion LIKE 'Evento de prueba organizado por %'
      AND NOT EXISTS (SELECT 1 FROM asistentes a WHERE a.evento_id = e.id)
) AS disponibles
JOIN usuarios u
  ON u.email = ELT(1 + MOD(disponibles.numero - 1, 3),
                   'usuario01@eventos.test', 'usuario02@eventos.test', 'usuario03@eventos.test')
WHERE disponibles.numero <= @faltan
  AND u.rol = 'USER' AND u.activo = 1 AND u.email_confirmado = 1;

-- Si faltan cuentas o eventos aptos, no se hace una carga parcial.
SET @preparadas = (SELECT COUNT(*) FROM demo_p3_altas);
INSERT INTO asistentes (usuario_id, evento_id, fecha_inscripcion, estado, fecha_cancelacion)
SELECT usuario_id, evento_id,
       TIMESTAMPADD(MINUTE, -10 * numero, @ahora),
       IF(MOD(numero, 4) = 0, 'CANCELADA', 'CONFIRMADA'),
       IF(MOD(numero, 4) = 0, TIMESTAMPADD(MINUTE, 5 - 10 * numero, @ahora), NULL)
FROM demo_p3_altas
WHERE @preparadas = @faltan
ORDER BY numero;
SET @altas = ROW_COUNT();

-- El modelo conserva el ticket de las inscripciones canceladas.
-- La aplicación calcula su validez a partir del estado y la fecha del evento.
INSERT INTO tickets (codigo, fecha_emision, asistente_id)
SELECT UUID(), a.fecha_inscripcion, a.id
FROM demo_p3_altas d
JOIN asistentes a ON a.usuario_id = d.usuario_id AND a.evento_id = d.evento_id
WHERE @altas = @faltan AND @altas > 0
ORDER BY d.numero;
SET @emitidos = ROW_COUNT();
COMMIT;

SELECT CASE
           WHEN @faltan = 0 THEN 'El mínimo ya estaba cubierto. Sin cambios.'
           WHEN @preparadas <> @faltan THEN 'Sin cambios. Revisa las tres cuentas y los eventos futuros de prueba.'
           ELSE 'Carga completada.'
       END AS resultado,
       @altas AS asistentes_nuevos, @emitidos AS tickets_nuevos,
       (SELECT COUNT(*) FROM asistentes) AS asistentes_total,
       (SELECT COUNT(*) FROM tickets) AS tickets_total;

DROP TEMPORARY TABLE demo_p3_altas;
