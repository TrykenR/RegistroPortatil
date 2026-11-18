package co.edu.uniguajira.autogestion.web;

import co.edu.uniguajira.autogestion.dao.EstudianteDAO;
import co.edu.uniguajira.autogestion.dao.EstudianteDAO.ResultadoPin;
import co.edu.uniguajira.autogestion.util.JsonUtil;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet("/api/estudiante/pin")
public class PinEstudianteServlet extends HttpServlet {

    private final EstudianteDAO estudianteDAO = new EstudianteDAO();

    @Override
    protected void doPost(HttpServletRequest peticion, HttpServletResponse respuesta)
            throws IOException {

        respuesta.setContentType("application/json;charset=UTF-8");
        PrintWriter salida = respuesta.getWriter();

        String accion = peticion.getParameter("accion");
        String idEstudianteStr = peticion.getParameter("idEstudiante");
        String pin = peticion.getParameter("pin");

        if (idEstudianteStr == null || !idEstudianteStr.matches("\\d+")) {
            respuesta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            salida.print(JsonUtil.error("Identificador de estudiante inválido."));
            return;
        }

        int idEstudiante = Integer.parseInt(idEstudianteStr);

        if (pin == null || !pin.matches("\\d{4}")) {
            respuesta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            salida.print(JsonUtil.error("El PIN debe tener exactamente 4 dígitos numéricos."));
            return;
        }

        try {
            if ("configurar".equalsIgnoreCase(accion)) {

                respuesta.setStatus(HttpServletResponse.SC_FORBIDDEN);
                salida.print(JsonUtil.error("Solicita en portería la recuperación o activación del PIN."));

                return;
            }

            if ("verificar".equalsIgnoreCase(accion)) {
                ResultadoPin resultado = estudianteDAO.verificarPin(idEstudiante, pin.trim());

                switch (resultado) {
                    case CORRECTO:
                        String token = SeguridadEstudiante.iniciar(peticion, idEstudiante);
                        salida.print("{" + JsonUtil.campo("ok", true) + ","
                                + JsonUtil.campo("valido", true) + "," + JsonUtil.campo("tokenOffline", token) + "}");
                        break;
                    case INCORRECTO:
                        respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        salida.print(RespuestaPin.incorrecto(estudianteDAO.intentosRestantesPin(idEstudiante)));
                        break;
                    case BLOQUEADO:
                        respuesta.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        salida.print(RespuestaPin.bloqueado(estudianteDAO.minutosBloqueoRestantes(idEstudiante)));
                        break;
                    case NO_TIENE_PIN:
                        salida.print("{" + JsonUtil.campo("ok", true) + ","
                                + JsonUtil.campo("requiereConfigurar", true) + "}");
                        break;
                    case ESTUDIANTE_NO_EXISTE:
                    default:
                        respuesta.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        salida.print(JsonUtil.error("Estudiante no encontrado."));
                        break;
                }
                return;
            }

            respuesta.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            salida.print(JsonUtil.error("Acción no válida."));

        } catch (Exception e) {
            getServletContext().log("Error en PinEstudianteServlet", e);
            respuesta.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            salida.print(JsonUtil.error("Error al procesar la solicitud de PIN."));
        }
    }
}
