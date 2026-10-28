-- =============================================================================
-- bd_farmacia: datos semilla (SOLO desarrollo / correccion del TPI)
-- Cada fila existe para habilitar un escenario de la demo o de la coleccion Postman.
-- Los vencimientos usan fechas lejanas (2028-2029) para que FEFO siga siendo
-- demostrable aunque pase el tiempo; el lote VENCIDO usa una fecha ya pasada.
-- ATENCION: el recall D-0456-2026 es FICTICIO (dato de prueba), no un retiro real de la FDA.
-- =============================================================================

INSERT INTO medicamento
    (id, codigo_catalogo, nombre_comercial, principio_activo, termino_busqueda_fda, ndc_referencia,
     presentacion, estado_revision_fda, fecha_ultima_consulta_fda) VALUES
    -- M1: caso feliz y demostracion de FEFO multi-lote y exclusion de lotes no elegibles
    (1, 'AMOX-500', 'Amoxicilina 500mg Comprimidos', 'Amoxicilina',  'amoxicillin',  NULL, 'Caja x 16 comprimidos',
        'SIN_ALERTAS',       TIMESTAMP '2026-10-20 07:00'),
    -- M2: stock insuficiente
    (2, 'IBU-400',  'Ibuprofeno 400mg Comprimidos',  'Ibuprofeno',   'ibuprofen',    NULL, 'Caja x 20 comprimidos',
        'SIN_ALERTAS',       TIMESTAMP '2026-10-20 07:00'),
    -- M3: alerta sanitaria activa -> aptitud apto=false (emision rechazada con 409)
    (3, 'CLOP-75',  'Clopidogrel 75mg Comprimidos',  'Clopidogrel',  'clopidogrel',  NULL, 'Caja x 28 comprimidos',
        'CON_ALERTA_ACTIVA', TIMESTAMP '2026-10-20 07:00'),
    -- M4: sin primera revision FDA -> aptitud 503 (emision con fallback PENDIENTE) y dispensacion no autorizada
    (4, 'PARA-500', 'Paracetamol 500mg Comprimidos', 'Paracetamol',  'acetaminophen', NULL, 'Caja x 30 comprimidos',
        'PENDIENTE_INICIAL', NULL);

INSERT INTO alerta_medicamento
    (id, medicamento_id, recall_number, clasificacion, estado_fda, motivo_retiro, code_info_lotes, alcance, activa, fecha_deteccion) VALUES
    (1, 3, 'D-0456-2026', 'Class II', 'Ongoing',
        'Dato de prueba (ficticio): posible desviacion de disolucion en el producto terminado.',
        NULL, 'PREVENTIVO_MEDICAMENTO', TRUE, TIMESTAMP '2026-10-20 07:00');

INSERT INTO lote_stock
    (id, medicamento_id, numero_lote, fecha_vencimiento, cantidad_inicial, cantidad_disponible, estado, motivo_bloqueo) VALUES
    -- AMOX-500: orden FEFO elegible esperado -> LOT-AMOX-A (14) y luego LOT-AMOX-B (50)
    (1, 1, 'LOT-AMOX-A', DATE '2029-01-31', 30, 14, 'APTO',      NULL),                    -- 16 u. ya dispensadas (dispensacion 1)
    (2, 1, 'LOT-AMOX-B', DATE '2029-06-30', 50, 50, 'APTO',      NULL),
    (3, 1, 'LOT-AMOX-C', DATE '2026-01-31', 20, 20, 'VENCIDO',   NULL),                    -- vencido: no elegible
    (4, 1, 'LOT-AMOX-D', DATE '2028-12-15', 40, 40, 'BLOQUEADO', 'DETERIORO_ENVASE'),      -- bloqueado y vence ANTES que A: debe ser salteado
    -- IBU-400: solo 5 unidades (pedido semilla: 20)
    (5, 2, 'LOT-IBU-A',  DATE '2029-03-31', 5, 5, 'APTO',      NULL),
    -- CLOP-75: lote bloqueado preventivamente por la alerta
    (6, 3, 'LOT-CLOP-A', DATE '2029-02-28', 100, 100, 'BLOQUEADO', 'ALERTA_PREVENTIVA_FDA: D-0456-2026'),
    -- PARA-500: stock sano, pero el medicamento no tiene primera revision FDA
    (7, 4, 'LOT-PARA-A', DATE '2029-05-31', 100, 100, 'APTO',      NULL);

-- Dispensacion previa (coincide con la prescripcion 1 de bd_atencion, ya DISPENSADA)
INSERT INTO dispensacion
    (id, solicitud_id, prescripcion_id, medicamento_id, cantidad_total, fecha_hora, usuario_farmacia, estado, motivo_rechazo) VALUES
    (1, '9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d', 1, 1, 16, TIMESTAMP '2026-10-20 10:05', 'F-88412', 'ENTREGADO', NULL);

INSERT INTO detalle_dispensacion (id, dispensacion_id, lote_stock_id, cantidad_descontada) VALUES
    (1, 1, 1, 16);

INSERT INTO notificacion_pendiente
    (id, dispensacion_id, prescripcion_id, solicitud_id, estado_objetivo, estado_envio, intentos, ultimo_error, fecha_creacion, fecha_actualizacion) VALUES
    (1, 1, 1, '9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d', 'DISPENSADA', 'COMPLETADA', 1, NULL,
        TIMESTAMP '2026-10-20 10:05:00', TIMESTAMP '2026-10-20 10:05:01');

INSERT INTO auditoria_farmacia (id, fecha_hora, tipo_operacion, medicamento_id, resultado, detalle, correlation_id) VALUES
    (1, TIMESTAMP '2026-10-20 07:00', 'CONSULTA_OPENFDA', 1, 'SIN_ALERTAS',       'Carga inicial de datos de prueba.', 'seed-0001'),
    (2, TIMESTAMP '2026-10-20 07:00', 'CONSULTA_OPENFDA', 3, 'ALERTA_ACTIVA',     'Alerta ficticia D-0456-2026 (dato de prueba).', 'seed-0002');

-- Los ids se cargaron explicitamente: el generador continua a partir de 1000.
ALTER TABLE medicamento           ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE alerta_medicamento    ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE lote_stock            ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE dispensacion          ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE detalle_dispensacion  ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE notificacion_pendiente ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE auditoria_farmacia    ALTER COLUMN id RESTART WITH 1000;
