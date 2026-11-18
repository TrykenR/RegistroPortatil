package co.edu.uniguajira.autogestion.web;
import co.edu.uniguajira.autogestion.util.*;
import co.edu.uniguajira.autogestion.dao.EstudianteDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.StringJoiner;

@WebServlet({"/api/admin/gestion","/api/admin/auditoria"})
public class AdminGestionServlet extends HttpServlet {
 protected void doGet(HttpServletRequest r,HttpServletResponse s)throws IOException {
  s.setContentType("application/json;charset=UTF-8");
  try(Connection c=ConexionBD.obtenerConexion();PreparedStatement p=c.prepareStatement("SELECT id,usuario,accion,entidad_id,motivo,fecha FROM Auditoria_Administrativa ORDER BY id DESC LIMIT 100");ResultSet rs=p.executeQuery()) {
   StringJoiner rows=new StringJoiner(",","[","]");
   while(rs.next())rows.add("{"+JsonUtil.campo("usuario",rs.getString("usuario"))+","+JsonUtil.campo("accion",rs.getString("accion"))+","+JsonUtil.campo("entidad",rs.getInt("entidad_id"))+","+JsonUtil.campo("motivo",rs.getString("motivo"))+","+JsonUtil.campo("fecha",rs.getString("fecha"))+"}");
   s.getWriter().print("{\"ok\":true,\"registros\":"+rows+"}");
  }catch(SQLException e){getServletContext().log("Error consultando auditoría",e);s.setStatus(503);s.getWriter().print(JsonUtil.error("No se pudo consultar la auditoría."));}
 }
 protected void doPost(HttpServletRequest r,HttpServletResponse s)throws IOException {
  s.setContentType("application/json;charset=UTF-8");
  HttpSession session=r.getSession(false);
  String user=(String)session.getAttribute("administradorAutenticado");
  String action=r.getParameter("accion"), reason=r.getParameter("motivo");
  if(reason==null || reason.trim().length()<5 || reason.length()>500){fail(s,400,"Escribe un motivo de 5 a 500 caracteres.");return;}
  try(Connection c=ConexionBD.obtenerConexion()) {
   boolean admin;
   try(PreparedStatement p=c.prepareStatement("SELECT rol FROM Administradores WHERE usuario=? AND activo=TRUE")){p.setString(1,user);try(ResultSet rs=p.executeQuery()){if(!rs.next()){fail(s,403,"Usuario inactivo.");return;}admin="ADMIN".equals(rs.getString(1));}}
   if(("recuperar_pin".equals(action)||"desactivar_equipo".equals(action)) && !admin){fail(s,403,"Esta acción requiere el rol ADMIN.");return;}
   c.setAutoCommit(false);
   try {
    int id;
    if("recuperar_pin".equals(action)) {
     String document=r.getParameter("identificador"),pin=r.getParameter("pin");
     if(pin==null || !pin.matches("[0-9]{4}") || !"true".equals(r.getParameter("identidadVerificada"))){fail(s,400,"Verifica presencialmente la identidad y escribe un PIN de cuatro dígitos.");return;}
     try(PreparedStatement p=c.prepareStatement("SELECT id_estudiante FROM Estudiantes WHERE numero_documento=? OR codigo_estudiantil=? FOR UPDATE")){p.setString(1,document);p.setString(2,document);try(ResultSet rs=p.executeQuery()){if(!rs.next()){fail(s,404,"Estudiante no encontrado.");return;}id=rs.getInt(1);}}
     try(PreparedStatement p=c.prepareStatement("UPDATE Estudiantes SET pin_hash=?,intentos_pin_fallidos=0,bloqueado_hasta=NULL WHERE id_estudiante=?")){p.setString(1,EstudianteDAO.hashearPin(pin));p.setInt(2,id);p.executeUpdate();}
     try(PreparedStatement p=c.prepareStatement("DELETE FROM Autorizaciones_Offline WHERE id_estudiante=?")){p.setInt(1,id);p.executeUpdate();}
    } else {
     id=Integer.parseInt(r.getParameter("idDispositivo"));
     try(PreparedStatement p=c.prepareStatement("SELECT id_dispositivo,reportado_hurto FROM Dispositivos_Estudiante WHERE id_dispositivo=? FOR UPDATE")){p.setInt(1,id);try(ResultSet rs=p.executeQuery()){if(!rs.next()){fail(s,404,"Equipo no encontrado.");return;}
      if(("reportar_hurto".equals(action) && rs.getBoolean("reportado_hurto")) || (("levantar_hurto".equals(action)||"cancelar_hurto".equals(action)) && !rs.getBoolean("reportado_hurto"))){fail(s,409,"El estado del reporte ya cambió. Actualiza las alertas.");return;}}}
     String sql;
     if("reportar_hurto".equals(action))sql="UPDATE Dispositivos_Estudiante SET reportado_hurto=TRUE,fecha_reporte_hurto=NOW(),motivo_reporte=? WHERE id_dispositivo=?";
     else if("levantar_hurto".equals(action)||"cancelar_hurto".equals(action))sql="UPDATE Dispositivos_Estudiante SET reportado_hurto=FALSE,fecha_reporte_hurto=NULL,motivo_reporte=NULL WHERE id_dispositivo=?";
     else if("desactivar_equipo".equals(action))sql="UPDATE Dispositivos_Estudiante SET activo=FALSE WHERE id_dispositivo=?";
     else {fail(s,400,"Acción inválida.");return;}
     try(PreparedStatement p=c.prepareStatement(sql)){if("reportar_hurto".equals(action)){p.setString(1,reason);p.setInt(2,id);}else p.setInt(1,id);p.executeUpdate();}
     if("reportar_hurto".equals(action))try(PreparedStatement p=c.prepareStatement("INSERT INTO Alertas_Seguridad(id_dispositivo,tipo_alerta,descripcion) VALUES(?,'HURTO',?)")){p.setInt(1,id);p.setString(2,reason);p.executeUpdate();}
     if("levantar_hurto".equals(action)||"cancelar_hurto".equals(action))try(PreparedStatement p=c.prepareStatement("DELETE FROM Alertas_Seguridad WHERE id_dispositivo=? AND tipo_alerta='HURTO'")){p.setInt(1,id);p.executeUpdate();}
    }
    long auditId;
    try(PreparedStatement p=c.prepareStatement("INSERT INTO Auditoria_Administrativa(usuario,accion,entidad_id,motivo) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
     p.setString(1,user);p.setString(2,action);p.setInt(3,id);p.setString(4,reason.trim());p.executeUpdate();
     try(ResultSet keys=p.getGeneratedKeys()){if(!keys.next())throw new SQLException("No se generó auditoría");auditId=keys.getLong(1);}
    }
    if("reportar_hurto".equals(action)||"levantar_hurto".equals(action)||"cancelar_hurto".equals(action))
     co.edu.uniguajira.autogestion.dao.HistorialHurtoDAO.registrar(c,id,"reportar_hurto".equals(action)?"REPORTADO":("cancelar_hurto".equals(action)?"CANCELADO":"LEVANTADO"),user,reason.trim(),"AUDITORIA",auditId);

    c.commit();s.getWriter().print("{\"ok\":true,\"mensaje\":\"Cambio guardado y auditado.\"}");
   }finally{c.rollback();}
  }catch(IllegalArgumentException e){fail(s,400,"Identificador inválido.");}
  catch(SQLException e){getServletContext().log("Error en gestión administrativa",e);fail(s,503,"No se pudo guardar el cambio; no se confirmó la operación.");}
 }
 private static void fail(HttpServletResponse s,int status,String text)throws IOException{s.setStatus(status);s.getWriter().print(JsonUtil.error(text));}
}
