-- Same table as schema.sql, written for H2 (used only by the "dev" profile).
CREATE TABLE IF NOT EXISTS cita (
  id                 UUID PRIMARY KEY,
  gestora            VARCHAR(40)   NOT NULL,
  servicio           VARCHAR(20)   NOT NULL,
  inicio             TIMESTAMP WITH TIME ZONE NOT NULL,
  fin                TIMESTAMP WITH TIME ZONE NOT NULL,
  nombre             VARCHAR(120)  NOT NULL,
  email              VARCHAR(160)  NOT NULL,
  telefono           VARCHAR(30)   NOT NULL,
  tarifa             VARCHAR(200),
  extras             VARCHAR(2000),
  respuestas_json    VARCHAR(4000),
  urgente            BOOLEAN       NOT NULL DEFAULT FALSE,
  plazo_desconocido  BOOLEAN       NOT NULL DEFAULT FALSE,
  nota_urgencia      VARCHAR(1000),
  consulta           VARCHAR(2000),
  dudas              VARCHAR(10000),
  token_cancelacion  VARCHAR(64)   NOT NULL,
  creada_en          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_cita_gestora_inicio UNIQUE (gestora, inicio)
);

CREATE INDEX IF NOT EXISTS ix_cita_gestora_inicio ON cita (gestora, inicio);
