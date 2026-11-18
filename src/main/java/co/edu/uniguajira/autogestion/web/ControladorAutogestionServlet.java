package co.edu.uniguajira.autogestion.web;

import co.edu.uniguajira.autogestion.dao.DispositivoDAO;
import co.edu.uniguajira.autogestion.dao.EstudianteDAO;
import co.edu.uniguajira.autogestion.dao.HistorialAccesoDAO;
import co.edu.uniguajira.autogestion.modelo.Dispositivo;
import co.edu.uniguajira.autogestion.modelo.Estudiante;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/api/estudiante")
public class ControladorAutogestionServlet extends HttpServlet {

    private final EstudianteDAO estudianteDAO = new EstudianteDAO();
    private final DispositivoDAO dispositivoDAO = new DispositivoDAO();
    private final HistorialAccesoDAO historialAccesoDAO = new HistorialAccesoDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String identificador = request.getParameter("identificador");
        if (identificador == null || identificador.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"error\":\"Identificador no proporcionado\"}");
            return;
        }

        try {
            Estudiante estudiante = estudianteDAO.buscarPorIdentificador(identificador.trim());

            if (estudiante == null) {

                response.setStatus(HttpServletResponse.SC_OK);
                out.print("{\"encontrado\":false,\"estado\":\"NUEVO\"}");
            } else {
                if (!"true".equals(request.getParameter("detalle")) || !SeguridadEstudiante.autorizado(request, estudiante.getIdEstudiante())) {
                    out.print("{" + co.edu.uniguajira.autogestion.util.JsonUtil.campo("encontrado", true) + ","
                        + co.edu.uniguajira.autogestion.util.JsonUtil.campo("estado", "IDENTIFICADO") + ","
                        + co.edu.uniguajira.autogestion.util.JsonUtil.campo("idEstudiante", estudiante.getIdEstudiante()) + ","
                        + co.edu.uniguajira.autogestion.util.JsonUtil.campo("tienePin", estudiante.isTienePin()) + ","
                        + co.edu.uniguajira.autogestion.util.JsonUtil.campo("requierePin", true) + "}");
                    return;
                }

                List<Dispositivo> dispositivos = dispositivoDAO.buscarPorEstudiante(estudiante.getIdEstudiante());
                String estadoFlujo = dispositivos.isEmpty() ? "SIN_EQUIPOS" : "FRECUENTE";

                StringBuilder dispJson = new StringBuilder("[");
                for (int i = 0; i < dispositivos.size(); i++) {
                    Dispositivo d = dispositivos.get(i);
                    int ultimoMov = historialAccesoDAO.obtenerUltimoMovimientoHoy(d.getIdDispositivo());
                    String proximoMov = (ultimoMov == HistorialAccesoDAO.ENTRADA) ? "SALIDA" : "ENTRADA";

                    dispJson.append("{")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("id",d.getIdDispositivo())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("id_dispositivo",d.getIdDispositivo())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("marca",d.getMarca())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("color",d.getColor())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("alias",d.getAlias())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("numeroSerie",d.getNumeroSerie())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("descripcion",d.getDescripcion())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("reportadoHurto",d.isReportadoHurto())).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("ultimoMovimiento",ultimoMov)).append(",")
                      .append(co.edu.uniguajira.autogestion.util.JsonUtil.campo("siguienteMovimiento",proximoMov)).append("}");
                    if (i < dispositivos.size() - 1) dispJson.append(",");
                }
                dispJson.append("]");

                response.setStatus(HttpServletResponse.SC_OK);
                out.print("{" + co.edu.uniguajira.autogestion.util.JsonUtil.campo("encontrado",true) + ","
                    + co.edu.uniguajira.autogestion.util.JsonUtil.campo("estado",estadoFlujo) + ","
                    + co.edu.uniguajira.autogestion.util.JsonUtil.campo("idEstudiante",estudiante.getIdEstudiante()) + ","
                    + co.edu.uniguajira.autogestion.util.JsonUtil.campo("nombre",estudiante.getNombreCompleto()) + ","
                    + co.edu.uniguajira.autogestion.util.JsonUtil.campo("consentimiento",estudiante.isAceptoTratamientoDatos()) + ","
                    + co.edu.uniguajira.autogestion.util.JsonUtil.campo("tienePin",estudiante.isTienePin()) + ",\"autorizado\":true,\"dispositivos\":" + dispJson + "}");

            }
        } catch (SQLException e) {
            getServletContext().log("No se pudo consultar el estudiante.", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print(co.edu.uniguajira.autogestion.util.JsonUtil.error("No se pudo consultar el estudiante."));
        } catch (Exception e) {
            getServletContext().log("No se pudo consultar el estudiante.", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print(co.edu.uniguajira.autogestion.util.JsonUtil.error("No se pudo consultar el estudiante."));
        }
    }
}
