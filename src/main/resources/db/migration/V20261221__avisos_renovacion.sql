-- Ejecutar una vez en la base de datos MariaDB de la aplicación.
-- Se conserva el histórico anterior; las nuevas comunicaciones usan estas tablas.
CREATE TABLE IF NOT EXISTS avisos_renovacion (
  id INT NOT NULL AUTO_INCREMENT,
  cliente_id INT NOT NULL,
  email_destino VARCHAR(320) NOT NULL,
  token_hash CHAR(64) NOT NULL,
  fecha_creacion DATETIME NOT NULL,
  fecha_envio DATETIME NULL,
  fecha_expiracion_token DATETIME NOT NULL,
  fecha_respuesta DATETIME NULL,
  umbral INT NULL,
  tipo VARCHAR(30) NOT NULL,
  estado VARCHAR(30) NOT NULL,
  mensaje_error VARCHAR(2000) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_aviso_token_hash (token_hash),
  KEY idx_aviso_cliente_fecha (cliente_id, fecha_creacion),
  CONSTRAINT fk_aviso_cliente FOREIGN KEY (cliente_id) REFERENCES cliente(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS avisos_renovacion_dominios (
  id INT NOT NULL AUTO_INCREMENT,
  aviso_id INT NOT NULL,
  dominio_id INT NOT NULL,
  respuesta VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
  umbral INT NULL,
  fecha_respuesta DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_aviso_dominio (aviso_id, dominio_id),
  KEY idx_aviso_dominio_dominio (dominio_id),
  CONSTRAINT fk_aviso_dominio_aviso FOREIGN KEY (aviso_id) REFERENCES avisos_renovacion(id),
  CONSTRAINT fk_aviso_dominio_dominio FOREIGN KEY (dominio_id) REFERENCES dominio(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
