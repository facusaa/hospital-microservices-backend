-- =============================================================================
-- bd_atencion: datos semilla (SOLO desarrollo / correccion del TPI)
-- Cada fila existe para habilitar un escenario de la demo o de la coleccion Postman.
-- Fechas: los turnos PROGRAMADO usan fechas fijas en 2030 para que los escenarios
-- sean reproducibles sin depender del dia de arranque.
-- =============================================================================

INSERT INTO paciente (id, dni, nombre_completo, fecha_nacimiento) VALUES
    (1, '30111222', 'Juan Perez',    DATE '1985-03-14'),
    (2, '28999888', 'Maria Lopez',   DATE '1990-07-02'),
    (3, '35444333', 'Carlos Gomez',  DATE '2001-11-20');

INSERT INTO profesional (id, matricula, nombre_completo, especialidad, habilitado) VALUES
    (1, 'MP-1001', 'Dra. Ana Gomez',     'Clinica Medica', TRUE),
    (2, 'MP-1002', 'Dr. Luis Fernandez', 'Pediatria',      TRUE),
    (3, 'MP-1003', 'Dr. Pablo Rossi',    'Cardiologia',    FALSE);  -- no habilitado: caso de rechazo

INSERT INTO turno (id, paciente_id, profesional_id, fecha_hora_inicio, duracion_minutos, fecha_hora_fin, estado) VALUES
    -- Escenarios abiertos (PROGRAMADO): fechas fijas en 2030
    (1, 1, 1, TIMESTAMP '2030-03-04 09:00', 30, TIMESTAMP '2030-03-04 09:30', 'PROGRAMADO'),  -- base para probar superposicion
    (2, 2, 1, TIMESTAMP '2030-03-04 10:00', 30, TIMESTAMP '2030-03-04 10:30', 'PROGRAMADO'),
    (3, 3, 1, TIMESTAMP '2030-03-04 11:00', 30, TIMESTAMP '2030-03-04 11:30', 'PROGRAMADO'),
    (4, 1, 2, TIMESTAMP '2030-03-04 09:00', 30, TIMESTAMP '2030-03-04 09:30', 'PROGRAMADO'),  -- otro profesional, mismo horario: NO es superposicion
    -- Casos de rechazo
    (5, 2, 1, TIMESTAMP '2030-03-04 12:00', 30, TIMESTAMP '2030-03-04 12:30', 'CANCELADO'),   -- consulta sobre turno cancelado -> 409
    -- Historia clinica previa (ATENDIDO)
    (6, 1, 1, TIMESTAMP '2026-10-20 08:00', 30, TIMESTAMP '2026-10-20 08:30', 'ATENDIDO'),    -- consulta 1 (prescripcion ya DISPENSADA)
    (7, 3, 1, TIMESTAMP '2026-10-20 08:30', 30, TIMESTAMP '2026-10-20 09:00', 'ATENDIDO');    -- consulta 2 (prescripciones abiertas)

INSERT INTO consulta (id, turno_id, fecha_hora, diagnostico_observaciones) VALUES
    (1, 6, TIMESTAMP '2026-10-20 08:10', 'Faringoamigdalitis aguda bacteriana.'),
    (2, 7, TIMESTAMP '2026-10-20 08:40', 'Cuadro febril con dolor osteomuscular.');

INSERT INTO prescripcion
    (id, consulta_id, medicamento_codigo, cantidad_indicada, duracion_dias, posologia,
     fecha_emision, estado, validacion_farmacia, dispensacion_id_remota, ultima_solicitud_id, fecha_actualizacion) VALUES
    -- P1: ya DISPENSADA (coincide con la dispensacion 1 de bd_farmacia). Casos: anular -> 409, redispensar -> 409, PATCH repetido -> 200
    (1, 1, 'AMOX-500', 16, 8,  '1 comprimido cada 12 horas',
        TIMESTAMP '2026-10-20 08:50', 'DISPENSADA', 'VERIFICADA', 1, '9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d', TIMESTAMP '2026-10-20 10:05:01'),
    -- P2: EMITIDA y VERIFICADA, pero el stock de IBU-400 es insuficiente (5 < 20). Caso: dispensar -> 409 sin descontar
    (2, 2, 'IBU-400', 20, 10, '1 comprimido cada 8 horas',
        TIMESTAMP '2026-10-20 08:55', 'EMITIDA', 'VERIFICADA', NULL, NULL, NULL),
    -- P3: EMITIDA con validacion PENDIENTE (PARA-500 sin primera revision FDA). Caso: dispensar -> 503
    (3, 2, 'PARA-500', 30, 10, '1 comprimido cada 8 horas si hay dolor',
        TIMESTAMP '2026-10-20 08:58', 'EMITIDA', 'PENDIENTE', NULL, NULL, NULL);

-- Los ids se cargaron explicitamente: el generador continua a partir de 1000.
ALTER TABLE paciente     ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE profesional  ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE turno        ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE consulta     ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE prescripcion ALTER COLUMN id RESTART WITH 1000;
