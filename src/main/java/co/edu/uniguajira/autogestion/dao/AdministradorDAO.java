package co.edu.uniguajira.autogestion.dao;

import co.edu.uniguajira.autogestion.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdministradorDAO {

    public String buscarHashPorUsuario(String usuario) throws SQLException {
        String sql = "SELECT clave_hash FROM Administradores WHERE usuario = ? AND activo = TRUE";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("clave_hash") : null;
            }
        }
    }
}
