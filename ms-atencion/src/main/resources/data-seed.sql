INSERT INTO paciente (id, dni, nombre_completo, fecha_nacimiento) VALUES
    (1, '30111222', 'Juan Perez',    DATE '1985-03-14'),
    (2, '28999888', 'Maria Lopez',   DATE '1990-07-02'),
    (3, '35444333', 'Carlos Gomez',  DATE '2001-11-20');

INSERT INTO profesional (id, matricula, nombre_completo, especialidad, habilitado) VALUES
    (1, 'MP-1001', 'Dra. Ana Gomez',     'Clinica Medica', TRUE),
    (2, 'MP-1002', 'Dr. Luis Fernandez', 'Pediatria',      TRUE),
    (3, 'MP-1003', 'Dr. Pablo Rossi',    'Cardiologia',    FALSE);

INSERT INTO turno (id, paciente_id, profesional_id, fecha_hora_inicio, duracion_minutos, fecha_hora_fin, estado) VALUES
    (1, 1, 1, TIMESTAMP '2030-03-04 09:00:00', 30, TIMESTAMP '2030-03-04 09:30:00', 'PROGRAMADO'),
    (2, 2, 1, TIMESTAMP '2030-03-04 10:00:00', 30, TIMESTAMP '2030-03-04 10:30:00', 'PROGRAMADO'),
    (3, 3, 1, TIMESTAMP '2030-03-04 11:00:00', 30, TIMESTAMP '2030-03-04 11:30:00', 'PROGRAMADO'),
    (4, 1, 2, TIMESTAMP '2030-03-04 09:00:00', 30, TIMESTAMP '2030-03-04 09:30:00', 'PROGRAMADO'),
    (5, 2, 1, TIMESTAMP '2030-03-04 12:00:00', 30, TIMESTAMP '2030-03-04 12:30:00', 'CANCELADO'),
    (6, 1, 1, TIMESTAMP '2026-10-20 08:00:00', 30, TIMESTAMP '2026-10-20 08:30:00', 'ATENDIDO'),
    (7, 3, 1, TIMESTAMP '2026-10-20 08:30:00', 30, TIMESTAMP '2026-10-20 09:00:00', 'ATENDIDO');

INSERT INTO consulta (id, turno_id, fecha_hora, diagnostico_observaciones) VALUES
    (1, 6, TIMESTAMP '2026-10-20 08:10:00', 'Faringoamigdalitis aguda bacteriana.'),
    (2, 7, TIMESTAMP '2026-10-20 08:40:00', 'Cuadro febril con dolor osteomuscular.');

INSERT INTO prescripcion
    (id, consulta_id, medicamento_codigo, cantidad_indicada, duracion_dias, posologia,
     fecha_emision, estado, validacion_farmacia, dispensacion_id_remota, ultima_solicitud_id, fecha_actualizacion) VALUES
    (1, 1, 'AMOX-500', 16, 8,  '1 comprimido cada 12 horas',
        TIMESTAMP '2026-10-20 08:50:00', 'DISPENSADA', 'VERIFICADA', 1, '9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d', TIMESTAMP '2026-10-20 10:05:01'),
    (2, 2, 'IBU-400', 20, 10, '1 comprimido cada 8 horas',
        TIMESTAMP '2026-10-20 08:55:00', 'EMITIDA', 'VERIFICADA', NULL, NULL, NULL),
    (3, 2, 'PARA-500', 30, 10, '1 comprimido cada 8 horas si hay dolor',
        TIMESTAMP '2026-10-20 08:58:00', 'EMITIDA', 'PENDIENTE', NULL, NULL, NULL);

ALTER TABLE paciente     ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE profesional  ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE turno        ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE consulta     ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE prescripcion ALTER COLUMN id RESTART WITH 1000;
