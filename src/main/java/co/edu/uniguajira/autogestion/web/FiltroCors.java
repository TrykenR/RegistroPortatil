package co.edu.uniguajira.autogestion.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebFilter("/api/*")
public class FiltroCors implements jakarta.servlet.Filter {

    @Override
    public void doFilter(ServletRequest peticion, ServletResponse respuesta, FilterChain cadena)
            throws IOException, ServletException {

        HttpServletRequest solicitudHttp = (HttpServletRequest) peticion;
        HttpServletResponse respuestaHttp = (HttpServletResponse) respuesta;

        if ("OPTIONS".equalsIgnoreCase(solicitudHttp.getMethod())) {
            respuestaHttp.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        cadena.doFilter(peticion, respuesta);
    }
}
