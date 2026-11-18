package co.edu.uniguajira.autogestion.web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import co.edu.uniguajira.autogestion.util.JsonUtil;
import java.io.IOException;
@WebServlet("/api/admin/sesion")
public class AdminSesionServlet extends HttpServlet {
 protected void doGet(HttpServletRequest r,HttpServletResponse s)throws IOException {datos(r,s);}
 protected void doPost(HttpServletRequest r,HttpServletResponse s)throws IOException {
  if(!SesionAdmin.extender(r.getSession(false),System.currentTimeMillis())) {
   s.setStatus(409);s.setContentType("application/json;charset=UTF-8");
   s.getWriter().print(JsonUtil.error("Solo puedes añadir 10 minutos cuando queden 5 minutos o menos."));return;
  }
  datos(r,s);
 }
 private void datos(HttpServletRequest r,HttpServletResponse s)throws IOException {
  long now=System.currentTimeMillis();HttpSession session=r.getSession(false);
  s.setContentType("application/json;charset=UTF-8");s.setHeader("Cache-Control","no-store");
  s.getWriter().print("{\"ok\":true,"+JsonUtil.campo("venceEn",SesionAdmin.vence(session))+","+JsonUtil.campo("servidorAhora",now)+"}");
 }
}
