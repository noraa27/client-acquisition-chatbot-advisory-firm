-- Advisors are configured in application.yml; only appointments are stored here.
CREATE TABLE IF NOT EXISTS cita (
  id                 UUID PRIMARY KEY,
  gestora            VARCHAR(40)  NOT NULL,           -- advisor id in application.yml (ana, laura...)
  servicio           VARCHAR(20)  NOT NULL,
  inicio             TIMESTAMPTZ  NOT NULL,
  fin                TIMESTAMPTZ  NOT NULL,
  nombre             VARCHAR(120) NOT NULL,
  email              VARCHAR(160) NOT NULL,
  telefono           VARCHAR(30)  NOT NULL,
  tarifa             VARCHAR(200),
  extras             TEXT,
  respuestas_json    TEXT,
  urgente            BOOLEAN      NOT NULL DEFAULT FALSE,
  plazo_desconocido  BOOLEAN      NOT NULL DEFAULT FALSE,
  nota_urgencia      TEXT,
  consulta           TEXT,                            -- "Otra cosa" (other): the case described by the client
  dudas              TEXT,
  token_cancelacion  VARCHAR(64)  NOT NULL,           -- used in the "Cancel" link of the email to the agency
  creada_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
  -- Prevents two bookings at the same time with the same advisor, even if they arrive simultaneously
  CONSTRAINT uq_cita_gestora_inicio UNIQUE (gestora, inicio)
);

CREATE INDEX IF NOT EXISTS ix_cita_gestora_inicio ON cita (gestora, inicio);
