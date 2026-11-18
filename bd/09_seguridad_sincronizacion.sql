CREATE TABLE IF NOT EXISTS Autorizaciones_Offline (
 token_hash CHAR(64) PRIMARY KEY, id_estudiante INT UNSIGNED NOT NULL,
 creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, vence_en DATETIME NOT NULL,
 KEY idx_autorizacion_estudiante (id_estudiante)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS Auditoria_Administrativa (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, usuario VARCHAR(40) NOT NULL,
 accion VARCHAR(40) NOT NULL, entidad_id INT UNSIGNED NOT NULL,
 motivo VARCHAR(500) NOT NULL, fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
SET @migration_sql = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='Administradores' AND COLUMN_NAME='rol'), 'SELECT 1', 'ALTER TABLE Administradores ADD COLUMN rol ENUM(''ADMIN'',''PORTERIA'') NOT NULL DEFAULT ''PORTERIA''');
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;
SET @migration_sql = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='Dispositivos_Estudiante' AND COLUMN_NAME='descripcion'), 'SELECT 1', 'ALTER TABLE Dispositivos_Estudiante ADD COLUMN descripcion VARCHAR(500) NULL');
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;
SET @migration_sql = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='Historial_Accesos' AND COLUMN_NAME='evento_id'), 'SELECT 1', 'ALTER TABLE Historial_Accesos ADD COLUMN evento_id CHAR(36) NULL UNIQUE');
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;
ALTER TABLE Estudiantes MODIFY pin_hash VARCHAR(128) NULL;
ALTER TABLE Alertas_Seguridad MODIFY descripcion VARCHAR(500) NOT NULL;
ALTER TABLE Dispositivos_Estudiante MODIFY numero_serie VARCHAR(100) NULL;
ALTER TABLE Dispositivos_Estudiante MODIFY motivo_reporte VARCHAR(500) NULL;

