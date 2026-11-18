package co.edu.uniguajira.autogestion.util;

import jakarta.servlet.http.HttpServletRequest;

public final class UtilRed {

    private UtilRed() { }

    public static String obtenerIpCliente(HttpServletRequest peticion) {
        String ipConexion = peticion.getRemoteAddr();

        if (esLocal(ipConexion)) {
            String reenviada = peticion.getHeader("X-Forwarded-For");
            if (reenviada != null && !reenviada.isBlank()) {
                String[] partes = reenviada.split(",");
                return partes[partes.length - 1].trim();
            }
        }
        return ipConexion;
    }

    private static boolean esLocal(String ip) {
        return "127.0.0.1".equals(ip) || "::1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip);
    }
}
