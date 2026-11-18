-- Historial permanente independiente de las alertas activas. Base local seleccionada.
CREATE TABLE IF NOT EXISTS Migraciones_Locales (
 version VARCHAR(64) PRIMARY KEY, aplicado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS Historial_Hurtos (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 id_dispositivo INT UNSIGNED NOT NULL,
 accion VARCHAR(20) NOT NULL,
 responsable VARCHAR(80) NOT NULL,
 motivo VARCHAR(500) NOT NULL,
 fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 estudiante VARCHAR(255), documento VARCHAR(20), codigo VARCHAR(20),
 marca VARCHAR(40), color VARCHAR(30), serial VARCHAR(100),
 fuente VARCHAR(20) NOT NULL DEFAULT 'APLICACION', referencia BIGINT UNSIGNED NULL,
 UNIQUE KEY uk_historial_origen(fuente,referencia),
 KEY idx_hurto_fecha(fecha,id), KEY idx_hurto_equipo(id_dispositivo,fecha)
) ENGINE=InnoDB;
INSERT IGNORE INTO Historial_Hurtos
 (id_dispositivo,accion,responsable,motivo,fecha,estudiante,documento,codigo,marca,color,serial,fuente,referencia)
SELECT a.entidad_id,CASE a.accion WHEN 'reportar_hurto' THEN 'REPORTADO' WHEN 'cancelar_hurto' THEN 'CANCELADO' ELSE 'LEVANTADO' END,
 a.usuario,a.motivo,a.fecha,CONCAT(e.nombres,' ',e.apellidos),e.numero_documento,e.codigo_estudiantil,m.nombre,c.nombre,d.numero_serie,'AUDITORIA',a.id
FROM Auditoria_Administrativa a JOIN Dispositivos_Estudiante d ON d.id_dispositivo=a.entidad_id
JOIN Estudiantes e ON e.id_estudiante=d.id_estudiante JOIN Marcas m ON m.id_marca=d.id_marca JOIN Colores c ON c.id_color=d.id_color
WHERE a.accion IN ('reportar_hurto','levantar_hurto','cancelar_hurto')
AND NOT EXISTS (SELECT 1 FROM Migraciones_Locales WHERE version='10_historial_hurtos');
INSERT IGNORE INTO Historial_Hurtos
 (id_dispositivo,accion,responsable,motivo,fecha,estudiante,documento,codigo,marca,color,serial,fuente,referencia)
SELECT a.id_dispositivo,'REPORTADO','Registro anterior',COALESCE(a.descripcion,'Reporte anterior'),a.fecha_hora,
 CONCAT(e.nombres,' ',e.apellidos),e.numero_documento,e.codigo_estudiantil,m.nombre,c.nombre,d.numero_serie,'ALERTA',a.id_alerta
FROM Alertas_Seguridad a JOIN Dispositivos_Estudiante d ON d.id_dispositivo=a.id_dispositivo
JOIN Estudiantes e ON e.id_estudiante=d.id_estudiante JOIN Marcas m ON m.id_marca=d.id_marca JOIN Colores c ON c.id_color=d.id_color
WHERE a.tipo_alerta='HURTO'
AND NOT EXISTS (SELECT 1 FROM Migraciones_Locales WHERE version='10_historial_hurtos')
AND NOT EXISTS (
 SELECT 1 FROM Historial_Hurtos h WHERE h.id_dispositivo=a.id_dispositivo AND h.accion='REPORTADO' AND h.fecha=a.fecha_hora AND h.motivo=a.descripcion
);

INSERT IGNORE INTO Migraciones_Locales(version) VALUES('10_historial_hurtos');
