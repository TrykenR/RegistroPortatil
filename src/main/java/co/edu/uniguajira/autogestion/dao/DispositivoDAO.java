package co.edu.uniguajira.autogestion.dao;

import co.edu.uniguajira.autogestion.modelo.Dispositivo;
import co.edu.uniguajira.autogestion.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DispositivoDAO {

    public List<Dispositivo> buscarPorEstudiante(int idEstudiante) throws SQLException {
        List<Dispositivo> lista = new ArrayList<>();
        String sql = "SELECT d.id_dispositivo, d.id_estudiante, d.id_marca, d.id_color, d.alias, d.numero_serie, d.descripcion, " +
                     "       d.reportado_hurto, d.fecha_reporte_hurto, d.motivo_reporte, " +
                     "       m.nombre AS marca_nombre, c.nombre AS color_nombre " +
                     "  FROM Dispositivos_Estudiante d " +
                     "  JOIN Marcas m ON d.id_marca = m.id_marca " +
                     "  JOIN Colores c ON d.id_color = c.id_color " +
                     " WHERE d.id_estudiante = ? AND d.activo = TRUE";

        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearDispositivo(rs));
                }
            }
        }
        return lista;
    }

    public Dispositivo buscarPorId(int idDispositivo) throws SQLException {
        String sql = "SELECT d.id_dispositivo, d.id_estudiante, d.id_marca, d.id_color, d.alias, d.numero_serie, d.descripcion, " +
                     "       d.reportado_hurto, d.fecha_reporte_hurto, d.motivo_reporte, " +
                     "       m.nombre AS marca_nombre, c.nombre AS color_nombre " +
                     "  FROM Dispositivos_Estudiante d " +
                     "  JOIN Marcas m ON d.id_marca = m.id_marca " +
                     "  JOIN Colores c ON d.id_color = c.id_color " +
                     " WHERE d.id_dispositivo = ? AND d.activo = TRUE";

        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idDispositivo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearDispositivo(rs);
                }
            }
        }
        return null;
    }

    public boolean perteneceAEstudiante(int idDispositivo, int idEstudiante) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Dispositivos_Estudiante WHERE id_dispositivo = ? AND id_estudiante = ? AND activo = TRUE";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idDispositivo);
            ps.setInt(2, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int registrar(int idEstudiante, int idMarca, int idColor, String alias, String numeroSerie, String descripcion) throws SQLException {
        String sql = "INSERT INTO Dispositivos_Estudiante (id_estudiante, id_marca, id_color, alias, numero_serie, descripcion) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idEstudiante);
            ps.setInt(2, idMarca);
            ps.setInt(3, idColor);

            if (alias != null && !alias.isBlank()) {
                ps.setString(4, alias.trim());
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }

            if (numeroSerie != null && !numeroSerie.isBlank()) {
                ps.setString(5, numeroSerie.trim());
            } else {
                ps.setNull(5, java.sql.Types.VARCHAR);
            }

            ps.setString(6, descripcion);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    public boolean registrarAlertaSeguridad(int idDispositivo, String tipoAlerta, String descripcion) throws SQLException {
        if("HURTO".equalsIgnoreCase(tipoAlerta)) return reportarHurto(idDispositivo,descripcion,"Sistema");
        try(Connection c=ConexionBD.obtenerConexion();PreparedStatement p=c.prepareStatement("INSERT INTO Alertas_Seguridad(id_dispositivo,tipo_alerta,descripcion) VALUES(?,?,?)")) {
            p.setInt(1,idDispositivo);p.setString(2,tipoAlerta);p.setString(3,descripcion);return p.executeUpdate()>0;
        }
    }

    public boolean reportarHurto(int id,String motivo,String responsable)throws SQLException {
        try(Connection c=ConexionBD.obtenerConexion()) {
            c.setAutoCommit(false);
            try {
                try(PreparedStatement p=c.prepareStatement("SELECT reportado_hurto FROM Dispositivos_Estudiante WHERE id_dispositivo=? AND activo=TRUE FOR UPDATE")) {
                    p.setInt(1,id);try(ResultSet rs=p.executeQuery()){if(!rs.next())return false;if(rs.getBoolean(1))return true;}
                }
                try(PreparedStatement p=c.prepareStatement("UPDATE Dispositivos_Estudiante SET reportado_hurto=TRUE,fecha_reporte_hurto=NOW(),motivo_reporte=? WHERE id_dispositivo=?")){p.setString(1,motivo);p.setInt(2,id);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("INSERT INTO Alertas_Seguridad(id_dispositivo,tipo_alerta,descripcion) VALUES(?,'HURTO',?)")){p.setInt(1,id);p.setString(2,motivo);p.executeUpdate();}
                HistorialHurtoDAO.registrar(c,id,"REPORTADO",responsable,motivo);
                c.commit();return true;
            }finally{c.rollback();}
        }
    }

    public boolean actualizar(int idDispositivo, int idMarca, int idColor, String alias, String numeroSerie, String descripcion) throws SQLException {
        String sql = "UPDATE Dispositivos_Estudiante " +
                     "   SET id_marca = ?, id_color = ?, alias = ?, numero_serie = ?, descripcion = ? " +
                     " WHERE id_dispositivo = ? AND activo = TRUE";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMarca);
            ps.setInt(2, idColor);
            if (alias != null && !alias.isBlank()) {
                ps.setString(3, alias.trim());
            } else {
                ps.setNull(3, java.sql.Types.VARCHAR);
            }
            ps.setString(4,numeroSerie);
            ps.setString(5,descripcion);
            ps.setInt(6, idDispositivo);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean desactivar(int idDispositivo) throws SQLException {
        String sql = "UPDATE Dispositivos_Estudiante SET activo = FALSE WHERE id_dispositivo = ?";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idDispositivo);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean levantarReporteHurto(int idDispositivo) throws SQLException {
        return levantarReporteHurto(idDispositivo,"Reporte cancelado","Sistema");
    }
    public boolean levantarReporteHurto(int id,String motivo,String responsable)throws SQLException {
        try(Connection c=ConexionBD.obtenerConexion()) {
            c.setAutoCommit(false);
            try {
                try(PreparedStatement p=c.prepareStatement("SELECT reportado_hurto FROM Dispositivos_Estudiante WHERE id_dispositivo=? FOR UPDATE")) {
                    p.setInt(1,id);try(ResultSet rs=p.executeQuery()){if(!rs.next())return false;if(!rs.getBoolean(1))return true;}
                }
                try(PreparedStatement p=c.prepareStatement("UPDATE Dispositivos_Estudiante SET reportado_hurto=FALSE,fecha_reporte_hurto=NULL,motivo_reporte=NULL WHERE id_dispositivo=?")){p.setInt(1,id);p.executeUpdate();}
                HistorialHurtoDAO.registrar(c,id,"CANCELADO",responsable,motivo);

                try(PreparedStatement p=c.prepareStatement("DELETE FROM Alertas_Seguridad WHERE id_dispositivo=? AND tipo_alerta='HURTO'")){p.setInt(1,id);p.executeUpdate();}
                c.commit();return true;
            }finally{c.rollback();}
        }
    }

    private Dispositivo mapearDispositivo(ResultSet rs) throws SQLException {
        Dispositivo d = new Dispositivo();
        d.setIdDispositivo(rs.getInt("id_dispositivo"));
        d.setIdEstudiante(rs.getInt("id_estudiante"));
        d.setIdMarca(rs.getInt("id_marca"));
        d.setIdColor(rs.getInt("id_color"));
        d.setAlias(rs.getString("alias"));
        d.setDescripcion(rs.getString("descripcion"));
        d.setNumeroSerie(rs.getString("numero_serie"));
        d.setReportadoHurto(rs.getBoolean("reportado_hurto"));
        d.setFechaReporteHurto(rs.getTimestamp("fecha_reporte_hurto"));
        d.setMotivoReporte(rs.getString("motivo_reporte"));
        d.setMarca(rs.getString("marca_nombre"));
        d.setColor(rs.getString("color_nombre"));
        return d;
    }
}
