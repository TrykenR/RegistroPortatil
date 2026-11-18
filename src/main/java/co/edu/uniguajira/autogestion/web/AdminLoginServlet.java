package co.edu.uniguajira.autogestion.web;

import co.edu.uniguajira.autogestion.dao.AdministradorDAO;
import co.edu.uniguajira.autogestion.dao.IntentoLoginDAO;
import co.edu.uniguajira.autogestion.util.JsonUtil;
import co.edu.uniguajira.autogestion.util.UtilRed;
import org.mindrot.jbcrypt.BCrypt;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/api/admin/login")
public class AdminLoginServlet extends HttpServlet {

    private final AdministradorDAO administradorDAO = new AdministradorDAO();
    private final IntentoLoginDAO intentoLoginDAO = new IntentoLoginDAO();

    @Override
    protected void doPost(HttpServletRequest peticion, HttpServletResponse respuesta)
            throws IOException {

        respuesta.setContentType("application/json;charset=UTF-8");
        PrintWriter salida = respuesta.getWriter();

        String usuario = peticion.getParameter("usuario");
        String clave = peticion.getParameter("clave");
        String ip = UtilRed.obtenerIpCliente(peticion);

        if (usuario == null || usuario.isBlank() || clave == null || clave.isBlank()) {
            respuesta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            salida.print(JsonUtil.error("Escribe usuario y clave."));
            return;
        }

        try {
            String hashGuardado = administradorDAO.buscarHashPorUsuario(usuario);
            boolean exitoso = hashGuardado != null && BCrypt.checkpw(clave, hashGuardado);

            intentoLoginDAO.registrar(usuario, ip, exitoso);

            if (!exitoso) {
                respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                salida.print(JsonUtil.error("Usuario o clave incorrectos."));
                return;
            }

            HttpSession sesion = peticion.getSession(true);
            peticion.changeSessionId();
            sesion.setAttribute("administradorAutenticado", usuario);
            SesionAdmin.iniciar(sesion,System.currentTimeMillis());

            sesion.setMaxInactiveInterval(30 * 60);

            salida.print("{" + JsonUtil.campo("ok", true) + "," + JsonUtil.campo("venceEn",SesionAdmin.vence(sesion)) + "," + JsonUtil.campo("servidorAhora",System.currentTimeMillis()) + "}");

        } catch (Exception e) {
            getServletContext().log("Error en login de administrador", e);
            respuesta.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            salida.print(JsonUtil.error("No se pudo iniciar sesión. Inténtalo de nuevo."));
        }
    }
}
