package co.edu.uniguajira.autogestion.web;
import co.edu.uniguajira.autogestion.util.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.sql.*;
import java.time.*;
import java.io.IOException;
import java.util.*;
@WebServlet("/api/admin/hurtos")
public class AdminHistorialHurtosServlet extends HttpServlet {
 protected void doGet(HttpServletRequest r,HttpServletResponse s)throws IOException {
  s.setContentType("application/json;charset=UTF-8");
  try {
   int page=r.getParameter("pagina")==null?1:Integer.parseInt(r.getParameter("pagina"));
   if(page<1 || page>1000000)throw new IllegalArgumentException();
   String action=r.getParameter("accion"),query=r.getParameter("buscar"),from=r.getParameter("desde"),to=r.getParameter("hasta");
   StringBuilder where=new StringBuilder(" WHERE 1=1");List<Object> params=new ArrayList<>();
   if(action!=null && !action.isBlank()) {if(!Set.of("REPORTADO","LEVANTADO","CANCELADO").contains(action))throw new IllegalArgumentException();where.append(" AND accion=?");params.add(action);}
   if(query!=null && !query.isBlank()){if(query.length()>100)throw new IllegalArgumentException();where.append(" AND (estudiante LIKE ? OR documento LIKE ? OR codigo LIKE ? OR serial LIKE ? OR motivo LIKE ?)");for(int i=0;i<5;i++)params.add("%"+query.trim()+"%");}
   LocalDate start=from==null || from.isBlank()?null:LocalDate.parse(from),end=to==null || to.isBlank()?null:LocalDate.parse(to);
   if(start!=null && end!=null && start.isAfter(end))throw new IllegalArgumentException();
   if(start!=null){where.append(" AND fecha>=?");params.add(Timestamp.valueOf(start.atStartOfDay()));}
   if(end!=null){where.append(" AND fecha<?");params.add(Timestamp.valueOf(end.plusDays(1).atStartOfDay()));}
   try(Connection c=ConexionBD.obtenerConexion()) {
    long total;
    try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM Historial_Hurtos"+where)){bind(p,params);try(ResultSet rs=p.executeQuery()){rs.next();total=rs.getLong(1);}}
    StringJoiner rows=new StringJoiner(",","[","]");
    try(PreparedStatement p=c.prepareStatement("SELECT * FROM Historial_Hurtos"+where+" ORDER BY fecha DESC,id DESC LIMIT 25 OFFSET ?")) {
     bind(p,params);p.setInt(params.size()+1,(page-1)*25);
     try(ResultSet rs=p.executeQuery()) {while(rs.next()) {
      StringJoiner fields=new StringJoiner(",","{","}");
      fields.add(JsonUtil.campo("id",rs.getLong("id")));fields.add(JsonUtil.campo("idDispositivo",rs.getInt("id_dispositivo")));
      for(String key:List.of("accion","responsable","motivo","fecha","estudiante","documento","codigo","marca","color","serial","fuente"))fields.add(JsonUtil.campo(key,rs.getString(key)));
      rows.add(fields.toString());
     }}
    }
    s.getWriter().print("{\"ok\":true,"+JsonUtil.campo("total",total)+","+JsonUtil.campo("pagina",page)+","+JsonUtil.campo("totalPaginas",Math.max(1,(total+24)/25))+",\"registros\":"+rows+"}");
   }
  }catch(IllegalArgumentException | java.time.DateTimeException e){s.setStatus(400);s.getWriter().print(JsonUtil.error("Filtros de historial inválidos."));}
  catch(SQLException e){getServletContext().log("Error consultando historial de hurtos",e);s.setStatus(503);s.getWriter().print(JsonUtil.error("No se pudo consultar el historial de hurtos."));}
 }
 private static void bind(PreparedStatement p,List<Object> values)throws SQLException{for(int i=0;i<values.size();i++)p.setObject(i+1,values.get(i));}
}
