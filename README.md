# Autogestión de portátiles

Java 17, Tomcat 10.1, MySQL 8 y frontend PWA. El Dockerfile publica la aplicación
en la raíz del dominio de Railway, con frontend y API en el mismo origen.

## Base de datos

Configurar MYSQL_URL, MYSQL_PRIVATE_URL o DATABASE_URL con una URI mysql://.
También se admiten MYSQLHOST, MYSQLPORT, MYSQLDATABASE, MYSQLUSER y MYSQLPASSWORD.
No guardar credenciales en el repositorio. Una URL configurada pero inválida
produce un error; no se cambia silenciosamente a otra base de datos.

## Actualizar un despliegue existente

Respaldar la base y ejecutar estos archivos, en este orden, sobre la base de datos
seleccionada de Railway, antes de desplegar esta versión:

1. bd/07_catalogo_marcas_colores.sql
2. bd/09_seguridad_sincronizacion.sql
3. bd/10_historial_hurtos.sql

Son repetibles y no eliminan registros. Agregan los catálogos pendientes, roles,
descripción, UUID de movimientos, autorizaciones offline, auditoría e historial de hurtos.
La importación del historial anterior solo se hace una vez.

Las cuentas existentes reciben PORTERIA. Asignar explícitamente ADMIN a la cuenta
administradora elegida para habilitar recuperación de PIN y desactivación de equipos:

```sql
UPDATE Administradores SET rol='ADMIN' WHERE usuario='cuenta_elegida';
```

Para una base nueva, usar únicamente bd/00_esquema_completo_railway.sql, que incluye
el esquema y las migraciones actuales. Sustituir las credenciales de la cuenta inicial
antes de exponer el servicio. No importar volcados de la copia local.

## Despliegue

Compilar con mvn clean package o con el Dockerfile. Railway debe dirigir el tráfico
al puerto 8080. El resultado se instala como ROOT.war: la aplicación abre en /,
el panel en /admin.html y la API en /api/.

Tras actualizar, el personal debe volver a iniciar sesión. La sesión del panel dura
30 minutos; en los últimos cinco permite añadir diez. Las sesiones son de Tomcat:
un reinicio cierra las sesiones y el despliegue actual está previsto para una réplica.

Los movimientos offline necesitan una autorización previa y se conservan si falla
la sincronización. Los registros antiguos sin UUID o autorización requieren revisión.
El historial importa la evidencia anterior disponible; no reconstruye reportes borrados
sin auditoría. Se conserva la regla de primera entrada de cada día.

## Material de desarrollo

Los respaldos y pruebas están en .debug, excluida de Git, Docker y el WAR.
No se incluyen configuraciones locales de Tomcat, túneles ngrok ni volcados de datos.
