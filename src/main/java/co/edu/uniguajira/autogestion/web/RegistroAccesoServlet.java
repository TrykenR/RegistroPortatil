package co.edu.uniguajira.autogestion.web;
import co.edu.uniguajira.autogestion.util.*;
import co.edu.uniguajira.autogestion.dao.EstudianteDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.time.*;

@WebServlet({"/api/accesos","/api/acceso"})
public class RegistroAccesoServlet extends HttpServlet {
 protected void doPost(HttpServletRequest r,HttpServletResponse s)throws IOException {
  s.setContentType("application/json;charset=UTF-8");
  try {
   int student=Integer.parseInt(param(r,"idEstudiante","id_estudiante"));
   int device=Integer.parseInt(param(r,"idDispositivo","id_dispositivo"));
   String event=r.getParameter("eventoId"), movimiento=r.getParameter("movimiento");
   if(event==null || !event.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}") || !("ENTRADA".equals(movimiento)||"SALIDA".equals(movimiento))) {
    reply(s,400,"Falta el identificador único o el movimiento del evento.");return;
   }
   int mov="ENTRADA".equals(movimiento)?1:2;
   boolean offline=r.getParameter("fechaEventoCliente")!=null;
   LocalDateTime now=LocalDateTime.now(ZoneId.of("America/Bogota")).withNano(0);
   LocalDateTime date=offline?LocalDateTime.parse(r.getParameter("fechaEventoCliente")).withNano(0):now;
   if(date.isAfter(now.plusMinutes(5)) || date.isBefore(now.minusDays(7))){reply(s,409,"Fecha fuera del rango permitido; requiere revisión de portería.");return;}
   try(Connection c=ConexionBD.obtenerConexion()) {
    c.setAutoCommit(false);
    try {
     String marca,color;
     boolean hurtado;
     try(PreparedStatement p=c.prepareStatement("SELECT d.id_estudiante,d.activo,d.reportado_hurto,m.nombre marca,c.nombre color FROM Dispositivos_Estudiante d JOIN Marcas m ON m.id_marca=d.id_marca JOIN Colores c ON c.id_color=d.id_color WHERE d.id_dispositivo=? FOR UPDATE")) {
      p.setInt(1,device);
      try(ResultSet rs=p.executeQuery()) {
       if(!rs.next() || rs.getInt("id_estudiante")!=student){reply(s,403,"El equipo no pertenece al estudiante.");return;}
       marca=rs.getString("marca");color=rs.getString("color");hurtado=rs.getBoolean("reportado_hurto");

       try(PreparedStatement q=c.prepareStatement("SELECT id_dispositivo,id_tipo_movimiento,fecha_hora_evento,id_origen FROM Historial_Accesos WHERE evento_id=?")) {
        q.setString(1,event);
        try(ResultSet prior=q.executeQuery()) {
         if(prior.next()) {
          if(prior.getInt(1)!=device || prior.getInt(2)!=mov || (offline && prior.getInt(4)==2 && !prior.getTimestamp(3).toLocalDateTime().equals(date))) {reply(s,409,"El identificador del evento ya tiene otros datos.");return;}
          success(s,event,movimiento,marca,color,true);return;
         }
        }
       }
       if(!rs.getBoolean("activo")){reply(s,409,"Equipo inactivo; requiere revisión.");return;}
      }
     }
     if(hurtado){reply(s,409,"Equipo reportado por hurto; requiere revisión de portería.");return;}
     LocalDateTime last=null;int lastMov=0;
     try(PreparedStatement p=c.prepareStatement("SELECT id_tipo_movimiento,fecha_hora_evento FROM Historial_Accesos WHERE id_dispositivo=? ORDER BY fecha_hora_evento DESC,id_registro DESC LIMIT 1")) {
      p.setInt(1,device);try(ResultSet rs=p.executeQuery()){if(rs.next()){lastMov=rs.getInt(1);last=rs.getTimestamp(2).toLocalDateTime();}}
     }
     if(last!=null && !date.isAfter(last)){reply(s,409,"Llegó un movimiento anterior al último confirmado; requiere revisión.");return;}
     boolean sameDay=last!=null && last.toLocalDate().equals(date.toLocalDate());
     int expected=sameDay && lastMov==1?2:1;
     if(mov!=expected || (sameDay && Duration.between(last,date).getSeconds()<5)) {reply(s,409,"El estado del equipo cambió o el movimiento es demasiado reciente. Actualiza tus equipos o solicita revisión.");return;}
     if(mov==2 && sameDay && Duration.between(last,date).toMinutes()<45) {
      if(offline){reply(s,409,"Salida rápida sin validación en línea; requiere revisión de portería.");return;}
      String pin=r.getParameter("pin");
      if(pin==null || pin.isBlank()) {
       s.getWriter().print("{\"ok\":false,\"requierePin\":true,\"mensaje\":\"Confirma tu PIN para salir antes de 45 minutos.\"}");return;
      }
      EstudianteDAO d=new EstudianteDAO();
      EstudianteDAO.ResultadoPin check=d.verificarPin(student,pin);
      if(check!=EstudianteDAO.ResultadoPin.CORRECTO) {
       s.setStatus(check==EstudianteDAO.ResultadoPin.BLOQUEADO?403:401);
       s.getWriter().print(check==EstudianteDAO.ResultadoPin.BLOQUEADO?RespuestaPin.bloqueado(d.minutosBloqueoRestantes(student)):RespuestaPin.incorrecto(d.intentosRestantesPin(student)));return;
      }
     }
     try(PreparedStatement p=c.prepareStatement("INSERT INTO Historial_Accesos(id_dispositivo,id_tipo_movimiento,id_origen,fecha_hora_evento,fecha_hora_sincronizado,evento_id) VALUES(?,?,?,?,?,?)")) {
      p.setInt(1,device);p.setInt(2,mov);p.setInt(3,offline?2:1);p.setTimestamp(4,Timestamp.valueOf(date));p.setTimestamp(5,Timestamp.valueOf(now));p.setString(6,event);p.executeUpdate();
     }
     c.commit();success(s,event,movimiento,marca,color,false);
    } finally { c.rollback(); }
   }
  } catch(IllegalArgumentException | java.time.format.DateTimeParseException e) {reply(s,400,"Datos de movimiento inválidos.");}
  catch(SQLException e){getServletContext().log("Error registrando movimiento",e);reply(s,503,"No se pudo confirmar el movimiento. Conserva el pendiente y reintenta.");}
 }
 private static String param(HttpServletRequest r,String a,String b){String v=r.getParameter(a);return v==null?r.getParameter(b):v;}
 private static void reply(HttpServletResponse s,int code,String message)throws IOException{s.setStatus(code);s.getWriter().print(JsonUtil.error(message));}
 private static void success(HttpServletResponse s,String id,String mov,String marca,String color,boolean duplicate)throws IOException {
  s.getWriter().print("{\"ok\":true,"+JsonUtil.campo("eventoId",id)+","+JsonUtil.campo("movimiento",mov)+","+JsonUtil.campo("marca",marca)+","+JsonUtil.campo("color",color)+","+JsonUtil.campo("duplicado",duplicate)+"}");
 }
}
