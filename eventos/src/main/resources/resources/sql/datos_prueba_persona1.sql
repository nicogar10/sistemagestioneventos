-- Datos de prueba de Persona 1 (Josué): usuarios y tokens_seguridad
-- EJECUTAR UNA SOLA VEZ sobre la base de datos gestion_eventos (MySQL Workbench).
-- No lo llames data.sql ni lo pongas donde Spring lo ejecute solo.
--
-- Contraseña de todos los usuarios con contraseña: Prueba123!
--   Administradores:     admin@eventos.test, admin2@eventos.test
--   Usuarios normales:   usuario01@eventos.test ... usuario23@eventos.test
--   Desactivados (activo = 0):           usuario20@eventos.test, usuario21@eventos.test
--   Email sin confirmar:                 usuario14, usuario15, usuario16, usuario22
--   Solo Google (sin contraseña):        usuario10@eventos.test
--   Solo GitHub (sin contraseña):        usuario11@eventos.test
-- Los emails usan el dominio reservado .test, no existen de verdad.

INSERT INTO usuarios
 (nombre, apellidos, email, password, rol, activo, email_confirmado, foto_url, google_id, github_id, fecha_registro)
VALUES
('Laura', 'Gómez Ruiz', 'admin@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'ADMIN', 1, 1, NULL, NULL, NULL, '2026-12-08 10:07:00'),
('Carlos', 'Medina Ortega', 'admin2@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'ADMIN', 1, 1, NULL, NULL, NULL, '2026-12-05 11:14:00'),
('Marta', 'Sánchez Díaz', 'usuario01@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-12-02 12:21:00'),
('Javier', 'López Navarro', 'usuario02@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-29 13:28:00'),
('Lucía', 'Fernández Castro', 'usuario03@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-26 14:35:00'),
('Pablo', 'Ramírez Vega', 'usuario04@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-23 15:42:00'),
('Elena', 'Torres Molina', 'usuario05@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-20 16:49:00'),
('David', 'Jiménez Ortiz', 'usuario06@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-17 17:56:00'),
('Sara', 'Moreno Gil', 'usuario07@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-14 18:03:00'),
('Álvaro', 'Romero Blanco', 'usuario08@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-11 09:10:00'),
('Paula', 'Alonso Marín', 'usuario09@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-08 10:17:00'),
('Daniel', 'Gutiérrez Pérez', 'usuario10@eventos.test', NULL, 'USER', 1, 1, 'https://example.com/fotos/usuario10.png', '108234567890123456701', NULL, '2026-11-05 11:24:00'),
('Irene', 'Serrano Cano', 'usuario11@eventos.test', NULL, 'USER', 1, 1, 'https://example.com/fotos/usuario11.png', NULL, '48201934', '2026-11-02 12:31:00'),
('Adrián', 'Ruiz Herrera', 'usuario12@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-12-09 13:38:00'),
('Carmen', 'Delgado Soto', 'usuario13@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-12-06 14:45:00'),
('Sergio', 'Vázquez Prieto', 'usuario14@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 0, NULL, NULL, NULL, '2026-12-03 15:52:00'),
('Nuria', 'Castillo Ramos', 'usuario15@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 0, NULL, NULL, NULL, '2026-11-30 16:59:00'),
('Hugo', 'Iglesias León', 'usuario16@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 0, NULL, NULL, NULL, '2026-11-27 17:06:00'),
('Andrea', 'Ortega Cruz', 'usuario17@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-24 18:13:00'),
('Rubén', 'Santos Peña', 'usuario18@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-21 09:20:00'),
('Claudia', 'Márquez Rey', 'usuario19@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-18 10:27:00'),
('Iván', 'Cabrera Lara', 'usuario20@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 0, 1, NULL, NULL, NULL, '2026-11-15 11:34:00'),
('Noelia', 'Flores Campos', 'usuario21@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 0, 1, NULL, NULL, NULL, '2026-11-12 12:41:00'),
('Raúl', 'Garrido Núñez', 'usuario22@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 0, NULL, NULL, NULL, '2026-11-09 13:48:00'),
('Beatriz', 'Acosta Vidal', 'usuario23@eventos.test', '$2a$10$wBrpzAI/KZEKnkUs4B9zeeFQm7rTumef/lm77Vzpip76q/ZzcwkOW', 'USER', 1, 1, NULL, NULL, NULL, '2026-11-06 14:55:00');

-- Tokens ficticios: unos ya utilizados y otros caducados, ninguno es válido.
INSERT INTO tokens_seguridad
 (token_hash, tipo, fecha_expiracion, utilizado, usuario_id)
VALUES
('ce90bcd9d69c99b5579de2ce9244fa7637ab7f6df7327bae78cdd8cd2f8a4ee4', 'CONFIRMACION_EMAIL', '2026-11-06 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario01@eventos.test')),
('9e8d2cc270478c949f5a55097c4d50b60f15cf7e732d4df366432adb15805bf6', 'RESET_PASSWORD', '2026-11-07 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario02@eventos.test')),
('a666deeff2b6478c72c85b5f16c97c9fb5e72eee9dae99ae3298260ec11d235e', 'CONFIRMACION_EMAIL', '2026-11-08 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario03@eventos.test')),
('e191d7f70d6a8a190fae349c27dfb8c239ce456768bf5e946d5bd2e84e91d17a', 'RESET_PASSWORD', '2026-11-09 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario04@eventos.test')),
('22bbd8ec259837106158f23152a5d60fdce58297afb746e22e9214aeb4ed7fa9', 'CONFIRMACION_EMAIL', '2026-11-10 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario05@eventos.test')),
('57bd0b62ef3039a6d13584e0a6f43226ccdef3dec6450e34fb3ef983e3ac56f6', 'RESET_PASSWORD', '2026-11-11 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario06@eventos.test')),
('70a1ccc9f581cd1edbaba8b737093bb976a2ca4ee798e4ecb33feef9ed25b306', 'CONFIRMACION_EMAIL', '2026-11-12 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario07@eventos.test')),
('d3ac5ef7a29c59504dcdea736d33ecc4e468a48ff977e32baae57ffacd8a33de', 'RESET_PASSWORD', '2026-11-13 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario08@eventos.test')),
('e93935fb700db6606db2ac662956aba76ddb82f4d3226c13a4a4736a70d3fc80', 'CONFIRMACION_EMAIL', '2026-11-14 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario09@eventos.test')),
('ddb61cc19b84bb286ecf1b30482cf958098f8c4ad73810af916c5e0106f59653', 'RESET_PASSWORD', '2026-11-15 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario10@eventos.test')),
('5398bf71c305fee2553f89b9ef70c796f76994747f063529c7b76bb1d4b93981', 'CONFIRMACION_EMAIL', '2026-11-16 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario11@eventos.test')),
('1e9266fc164d18878683545415bc21b34409a4cac7b5948f52616bbd62434868', 'RESET_PASSWORD', '2026-11-17 12:00:00', 1, (SELECT id FROM usuarios WHERE email = 'usuario12@eventos.test')),
('da0fdb3ebf1d682510dd393560d5f092cc3d676bd2a1f11f698d13ca880e025a', 'CONFIRMACION_EMAIL', '2026-11-18 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario13@eventos.test')),
('d58a449ca25decf06617896254bb695a804af2dfabfbf004639101d08d9172eb', 'RESET_PASSWORD', '2026-11-19 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario14@eventos.test')),
('5c61def0ea70fb7e76126d7c5a8236996f1723fca846374111175fbb5a9fd90b', 'CONFIRMACION_EMAIL', '2026-11-20 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario15@eventos.test')),
('fe0b849c08f4ba2a819c15fbf41681e40c5af02d0618acf2a14d8d9d41e074b3', 'RESET_PASSWORD', '2026-11-21 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario16@eventos.test')),
('20e4a2580aa11195beb9c95f2a4ef171abd61507fb6c43d4ec08af0d71138f97', 'CONFIRMACION_EMAIL', '2026-11-22 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario17@eventos.test')),
('3d722e8bc85b70459e6e52956c422b501231091bcd48d597ecdfed981f17c300', 'RESET_PASSWORD', '2026-11-23 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario18@eventos.test')),
('98179e31bd29afe56272a0c71eb3a5200390e0845bc401b01a16a20f98394b8f', 'CONFIRMACION_EMAIL', '2026-11-24 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario19@eventos.test')),
('9d0625d54e76bf22baed6fc732159743732686598ebbcc8e72a92dc8ebde5ca0', 'RESET_PASSWORD', '2026-11-25 12:00:00', 0, (SELECT id FROM usuarios WHERE email = 'usuario20@eventos.test'));

-- Comprobación
SELECT COUNT(*) AS usuarios FROM usuarios WHERE email LIKE '%@eventos.test';
SELECT COUNT(*) AS tokens FROM tokens_seguridad;
