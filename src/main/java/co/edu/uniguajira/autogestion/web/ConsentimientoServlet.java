package co.edu.uniguajira.autogestion.web;

import co.edu.uniguajira.autogestion.dao.EstudianteDAO;
import co.edu.uniguajira.autogestion.util.JsonUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/api/estudiante/consentimiento")
public class ConsentimientoServlet extends HttpServlet {

    private final EstudianteDAO estudianteDAO = new EstudianteDAO();

    @Override
    protected void doPost(HttpServletRequest peticion, HttpServletResponse respuesta)
            throws IOException {

        respuesta.setContentType("application/json;charset=UTF-8");
        PrintWriter salida = respuesta.getWriter();

        try {
            int idEstudiante = Integer.parseInt(peticion.getParameter("idEstudiante"));
            estudianteDAO.registrarConsentimiento(idEstudiante);
            salida.print("{" + JsonUtil.campo("ok", true) + "}");

        } catch (NumberFormatException e) {
            respuesta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            salida.print(JsonUtil.error("Falta el identificador del estudiante."));
        } catch (Exception e) {
            getServletContext().log("Error registrando consentimiento", e);
            respuesta.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            salida.print(JsonUtil.error("No se pudo guardar tu aceptación. Inténtalo de nuevo."));
        }
    }
}
