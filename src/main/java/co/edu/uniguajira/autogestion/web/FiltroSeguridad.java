package co.edu.uniguajira.autogestion.web;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import co.edu.uniguajira.autogestion.util.JsonUtil;
import java.io.IOException;
import java.net.URI;

@WebFilter("/api/*")
public class FiltroSeguridad implements Filter {
 public void doFilter(ServletRequest a,ServletResponse b,FilterChain chain) throws IOException,ServletException {
  HttpServletRequest r=(HttpServletRequest)a; HttpServletResponse s=(HttpServletResponse)b;
  s.setHeader("Cache-Control","no-store"); s.setHeader("X-Content-Type-Options","nosniff");
  String path=r.getServletPath();
  if("POST".equals(r.getMethod())) {
   String origin=r.getHeader("Origin");
   if(origin!=null) {
    try { if(!URI.create(origin).getRawAuthority().equalsIgnoreCase(r.getHeader("Host"))) { reject(s,403,"Origen no permitido.");return; } }
    catch(RuntimeException e){ reject(s,403,"Origen inválido.");return; }
   }
   if(path.startsWith("/api/dispositivo") || path.equals("/api/accesos") || path.equals("/api/acceso") || path.equals("/api/estudiante/consentimiento")) {
    try {
     String value=r.getParameter("idEstudiante"); if(value==null)value=r.getParameter("id_estudiante");

     if(value==null && path.equals("/api/dispositivo/reportar-hurto")) {
      HttpSession session=r.getSession(false);
      if(session!=null && session.getAttribute("estudianteAutenticado")!=null)value=session.getAttribute("estudianteAutenticado").toString();
     }
     String alias=r.getParameter("id_estudiante");
     if(alias!=null && value!=null && !alias.equals(value)){reject(s,400,"Identificadores contradictorios.");return;}
     int id=Integer.parseInt(value);
     boolean sync=(path.equals("/api/accesos") || path.equals("/api/acceso")) && r.getParameter("fechaEventoCliente")!=null;
     boolean ok=sync ? SeguridadEstudiante.tokenValido(r.getParameter("tokenOffline"),id) : SeguridadEstudiante.autorizado(r,id);
     if(!ok){reject(s,401,"Vuelve a identificarte con tu PIN. Los pendientes se conservan.");return;}
     if(path.equals("/api/dispositivo/reportar-hurto")) {
      String d=r.getParameter("idDispositivo");if(d==null)d=r.getParameter("id_dispositivo");
      if(!new co.edu.uniguajira.autogestion.dao.DispositivoDAO().perteneceAEstudiante(Integer.parseInt(d),id)) {reject(s,403,"El equipo no pertenece a tu sesión.");return;}
     }
    } catch(NumberFormatException e){reject(s,400,"Identificadores inválidos.");return;}
    catch(java.sql.SQLException e){r.getServletContext().log("Error de autorización",e);reject(s,503,"No se pudo verificar la autorización.");return;}
   }
  }
  chain.doFilter(a,b);
 }
 private static void reject(HttpServletResponse s,int status,String message)throws IOException {
  s.setStatus(status);s.setContentType("application/json;charset=UTF-8");s.getWriter().print(JsonUtil.error(message));
 }
}
