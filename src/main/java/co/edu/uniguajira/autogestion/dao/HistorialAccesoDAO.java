package co.edu.uniguajira.autogestion.dao;

import co.edu.uniguajira.autogestion.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class HistorialAccesoDAO {
    public static final int ENTRADA = 1;

    public int obtenerUltimoMovimientoHoy(int idDispositivo) throws SQLException {
        String sql = "SELECT id_tipo_movimiento FROM Historial_Accesos " +
                     " WHERE id_dispositivo = ? AND DATE(fecha_hora_evento) = DATE(NOW()) " +
                     " ORDER BY fecha_hora_evento DESC, id_registro DESC LIMIT 1";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idDispositivo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id_tipo_movimiento") : 0;
            }
        }
    }
}
