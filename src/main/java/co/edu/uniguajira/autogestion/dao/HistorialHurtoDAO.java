package co.edu.uniguajira.autogestion.dao;
import java.sql.*;

public final class HistorialHurtoDAO {
 private HistorialHurtoDAO(){}
 public static void registrar(Connection c,int id,String accion,String responsable,String motivo)throws SQLException {
  registrar(c,id,accion,responsable,motivo,"APLICACION",null);
 }
 public static void registrar(Connection c,int id,String accion,String responsable,String motivo,String fuente,Long referencia)throws SQLException {
  try(PreparedStatement p=c.prepareStatement("INSERT INTO Historial_Hurtos(id_dispositivo,accion,responsable,motivo,estudiante,documento,codigo,marca,color,serial,fuente,referencia) SELECT d.id_dispositivo,?,?,?,CONCAT(e.nombres,' ',e.apellidos),e.numero_documento,e.codigo_estudiantil,m.nombre,c.nombre,d.numero_serie,?,? FROM Dispositivos_Estudiante d JOIN Estudiantes e ON e.id_estudiante=d.id_estudiante JOIN Marcas m ON m.id_marca=d.id_marca JOIN Colores c ON c.id_color=d.id_color WHERE d.id_dispositivo=?")) {
   p.setString(1,accion);p.setString(2,responsable);p.setString(3,motivo);p.setString(4,fuente);if(referencia==null)p.setNull(5,Types.BIGINT);else p.setLong(5,referencia);p.setInt(6,id);
   if(p.executeUpdate()!=1)throw new SQLException("Equipo inexistente para registrar historial");
  }
 }
}
