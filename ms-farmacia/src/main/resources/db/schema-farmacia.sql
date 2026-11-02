-- Esquema de bd_farmacia (referencia / fallback). Equivalente al cargado por docker/initdb.
CREATE TABLE IF NOT EXISTS medicamento (
  id BIGSERIAL PRIMARY KEY,
  codigo_catalogo VARCHAR(50) NOT NULL UNIQUE,
  nombre_comercial VARCHAR(120) NOT NULL,
  principio_activo VARCHAR(120) NOT NULL,
  termino_busqueda_fda VARCHAR(120) NOT NULL,
  ndc_referencia VARCHAR(50),
  presentacion VARCHAR(100) NOT NULL,
  estado_revision_fda VARCHAR(35) NOT NULL CHECK (estado_revision_fda IN
    ('SIN_ALERTAS','CON_ALERTA_ACTIVA','PENDIENTE_INICIAL','REVISION_EXTERNA_PENDIENTE')),
  fecha_ultima_consulta_fda TIMESTAMP
);
CREATE TABLE IF NOT EXISTS alerta_medicamento (
  id BIGSERIAL PRIMARY KEY,
  medicamento_id BIGINT NOT NULL REFERENCES medicamento(id),
  recall_number VARCHAR(60) NOT NULL,
  clasificacion VARCHAR(20) NOT NULL,
  estado_fda VARCHAR(30) NOT NULL,
  motivo_retiro TEXT NOT NULL,
  code_info_lotes TEXT,
  alcance VARCHAR(30) NOT NULL CHECK (alcance IN ('LOTE_ESPECIFICO','PREVENTIVO_MEDICAMENTO')),
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_deteccion TIMESTAMP NOT NULL,
  UNIQUE (medicamento_id, recall_number)
);
CREATE TABLE IF NOT EXISTS lote_stock (
  id BIGSERIAL PRIMARY KEY,
  medicamento_id BIGINT NOT NULL REFERENCES medicamento(id),
  numero_lote VARCHAR(50) NOT NULL UNIQUE,
  fecha_vencimiento DATE NOT NULL,
  cantidad_inicial INT NOT NULL CHECK (cantidad_inicial > 0),
  cantidad_disponible INT NOT NULL CHECK (cantidad_disponible >= 0),
  estado VARCHAR(20) NOT NULL CHECK (estado IN ('APTO','AGOTADO','VENCIDO','BLOQUEADO')),
  motivo_bloqueo VARCHAR(150),
  CHECK ((estado = 'BLOQUEADO' AND motivo_bloqueo IS NOT NULL) OR (estado <> 'BLOQUEADO'))
);
CREATE TABLE IF NOT EXISTS dispensacion (
  id BIGSERIAL PRIMARY KEY,
  solicitud_id UUID NOT NULL UNIQUE,
  prescripcion_id BIGINT NOT NULL,
  medicamento_id BIGINT NOT NULL REFERENCES medicamento(id),
  cantidad_total INT NOT NULL CHECK (cantidad_total >= 0),
  fecha_hora TIMESTAMP NOT NULL,
  usuario_farmacia VARCHAR(50) NOT NULL,
  estado VARCHAR(40) NOT NULL CHECK (estado IN ('ENTREGADO','ENTREGADO_PENDIENTE_NOTIFICACION','RECHAZADO')),
  motivo_rechazo VARCHAR(150)
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_dispensacion_prescripcion_exitosa
  ON dispensacion (prescripcion_id) WHERE estado IN ('ENTREGADO','ENTREGADO_PENDIENTE_NOTIFICACION');
CREATE TABLE IF NOT EXISTS detalle_dispensacion (
  id BIGSERIAL PRIMARY KEY,
  dispensacion_id BIGINT NOT NULL REFERENCES dispensacion(id),
  lote_stock_id BIGINT NOT NULL REFERENCES lote_stock(id),
  cantidad_descontada INT NOT NULL CHECK (cantidad_descontada > 0)
);
CREATE TABLE IF NOT EXISTS notificacion_pendiente (
  id BIGSERIAL PRIMARY KEY,
  dispensacion_id BIGINT NOT NULL UNIQUE REFERENCES dispensacion(id),
  prescripcion_id BIGINT NOT NULL,
  solicitud_id UUID NOT NULL,
  estado_objetivo VARCHAR(20) NOT NULL CHECK (estado_objetivo IN ('DISPENSADA','ANULADA')),
  estado_envio VARCHAR(30) NOT NULL CHECK (estado_envio IN ('PENDIENTE','COMPLETADA','DESCARTADA_CONFLICTO')),
  intentos INT NOT NULL DEFAULT 0,
  ultimo_error TEXT,
  fecha_creacion TIMESTAMP NOT NULL,
  fecha_actualizacion TIMESTAMP NOT NULL
);
CREATE TABLE IF NOT EXISTS auditoria_farmacia (
  id BIGSERIAL PRIMARY KEY,
  fecha_hora TIMESTAMP NOT NULL,
  tipo_operacion VARCHAR(40) NOT NULL,
  medicamento_id BIGINT REFERENCES medicamento(id),
  resultado VARCHAR(40) NOT NULL,
  detalle TEXT NOT NULL,
  correlation_id VARCHAR(64)
);
