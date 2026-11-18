package co.edu.uniguajira.autogestion.dao;

import co.edu.uniguajira.autogestion.modelo.Estudiante;
import co.edu.uniguajira.autogestion.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class EstudianteDAO {

    public static final int MAX_INTENTOS_PIN = 4;

    public static final int MINUTOS_BLOQUEO_PIN = 15;

    public Estudiante buscarPorIdentificador(String identificador) throws SQLException {
        String sql =
            "SELECT id_estudiante, numero_documento, codigo_estudiantil, " +
            "       CONCAT(COALESCE(nombres,''), ' ', COALESCE(apellidos,'')) AS nombre_completo, " +
            "       acepto_tratamiento_datos, pin_hash " +
            "  FROM Estudiantes " +
            " WHERE (numero_documento = ? OR codigo_estudiantil = ?) " +
            " LIMIT 1";

        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setString(1, identificador);
            ps.setString(2, identificador);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String pinHash = rs.getString("pin_hash");
                    boolean tienePin = (pinHash != null && !pinHash.isBlank());

                    return new Estudiante(
                            rs.getInt("id_estudiante"),
                            rs.getString("numero_documento"),
                            rs.getString("codigo_estudiantil"),
                            rs.getString("nombre_completo"),
                            rs.getBoolean("acepto_tratamiento_datos"),
                            tienePin
                    );
                }
            }
        }
        return null;
    }

    public int registrar(String numeroDocumento, String nombres,
                         String apellidos, boolean aceptoTratamiento) throws SQLException {
        return registrar(numeroDocumento, null, nombres, apellidos, aceptoTratamiento);
    }

    public int registrar(String numeroDocumento, String codigoEstudiantil, String nombres,
                         String apellidos, boolean aceptoTratamiento) throws SQLException {
        return registrar(numeroDocumento, codigoEstudiantil, nombres, apellidos, aceptoTratamiento, null);
    }

    public int registrar(String numeroDocumento, String codigoEstudiantil, String nombres,
                         String apellidos, boolean aceptoTratamiento, String pin) throws SQLException {
        String sql = "INSERT INTO Estudiantes " +
                     "(numero_documento, codigo_estudiantil, nombres, apellidos, acepto_tratamiento_datos, fecha_aceptacion_datos, pin_hash) " +
                     "VALUES (?,?,?,?,?,NOW(),?)";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            if (numeroDocumento != null && !numeroDocumento.isBlank()) {
                ps.setString(1, numeroDocumento.trim());
            } else {
                ps.setNull(1, java.sql.Types.VARCHAR);
            }

            if (codigoEstudiantil != null && !codigoEstudiantil.isBlank()) {
                ps.setString(2, codigoEstudiantil.trim());
            } else {
                ps.setNull(2, java.sql.Types.VARCHAR);
            }

            ps.setString(3, nombres);
            ps.setString(4, apellidos);
            ps.setBoolean(5, aceptoTratamiento);

            if (pin != null && !pin.isBlank() && pin.matches("\\d{4}")) {
                ps.setString(6, hashearPin(pin.trim()));
            } else {
                ps.setNull(6, java.sql.Types.VARCHAR);
            }

            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : -1;
            }
        }
    }

    public void registrarConsentimiento(int idEstudiante) throws SQLException {
        String sql = "UPDATE Estudiantes " +
                     "   SET acepto_tratamiento_datos = TRUE, fecha_aceptacion_datos = NOW() " +
                     " WHERE id_estudiante = ?";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            ps.executeUpdate();
        }
    }

    public enum ResultadoPin {
        CORRECTO,
        INCORRECTO,
        BLOQUEADO,
        NO_TIENE_PIN,
        ESTUDIANTE_NO_EXISTE
    }

    public ResultadoPin verificarPin(int idEstudiante, String pin) throws SQLException {
        try (Connection c=ConexionBD.obtenerConexion()) {
            c.setAutoCommit(false);
            try {
                String hash; int intentos; boolean expired;
                try (PreparedStatement p=c.prepareStatement("SELECT pin_hash,intentos_pin_fallidos,bloqueado_hasta,NOW() ahora FROM Estudiantes WHERE id_estudiante=? FOR UPDATE")) {
                    p.setInt(1,idEstudiante);
                    try(ResultSet rs=p.executeQuery()) {
                        if(!rs.next()) return ResultadoPin.ESTUDIANTE_NO_EXISTE;
                        Timestamp lock=rs.getTimestamp("bloqueado_hasta"),now=rs.getTimestamp("ahora");
                        if(lock!=null && lock.after(now))return ResultadoPin.BLOQUEADO;
                        hash=rs.getString("pin_hash"); expired=lock!=null;
                        intentos=expired?0:rs.getInt("intentos_pin_fallidos");
                    }
                }
                if(hash==null || hash.isBlank())return ResultadoPin.NO_TIENE_PIN;
                boolean correct=pin!=null && pin.matches("[0-9]{4}") &&
                    (hash.startsWith("$2") ? org.mindrot.jbcrypt.BCrypt.checkpw(pin,hash) : hash.equals(hashLegacy(pin)));
                if(correct) {
                    try(PreparedStatement p=c.prepareStatement("UPDATE Estudiantes SET pin_hash=?,intentos_pin_fallidos=0,bloqueado_hasta=NULL WHERE id_estudiante=?")) {
                        p.setString(1,hash.startsWith("$2")?hash:hashearPin(pin));p.setInt(2,idEstudiante);p.executeUpdate();
                    }
                }else {
                    intentos++;
                    try(PreparedStatement p=c.prepareStatement("UPDATE Estudiantes SET intentos_pin_fallidos=?,bloqueado_hasta=IF(? >= 4,DATE_ADD(NOW(),INTERVAL 15 MINUTE),NULL) WHERE id_estudiante=?")) {
                        p.setInt(1,intentos);p.setInt(2,intentos);p.setInt(3,idEstudiante);p.executeUpdate();
                    }
                }
                c.commit();
                return correct?ResultadoPin.CORRECTO:(intentos>=MAX_INTENTOS_PIN?ResultadoPin.BLOQUEADO:ResultadoPin.INCORRECTO);
            } finally {c.rollback();}
        }
    }

    public int intentosRestantesPin(int idEstudiante) throws SQLException {
        String sql = "SELECT intentos_pin_fallidos FROM Estudiantes WHERE id_estudiante = ?";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                int fallidos = rs.next() ? rs.getInt(1) : 0;
                return Math.max(0, MAX_INTENTOS_PIN - fallidos);
            }
        }
    }

    public int minutosBloqueoRestantes(int idEstudiante) throws SQLException {
        String sql = "SELECT CEIL(TIMESTAMPDIFF(SECOND, NOW(), bloqueado_hasta) / 60) " +
                     "  FROM Estudiantes " +
                     " WHERE id_estudiante = ? AND bloqueado_hasta > NOW()";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(1, rs.getInt(1)) : 0;
            }
        }
    }

    public boolean tienePin(int idEstudiante) throws SQLException {
        String sql = "SELECT pin_hash FROM Estudiantes WHERE id_estudiante = ?";
        try (Connection cn = ConexionBD.obtenerConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return false;
                String hash = rs.getString(1);
                return hash != null && !hash.isBlank();
            }
        }
    }

    public static String hashearPin(String pin) {
        return org.mindrot.jbcrypt.BCrypt.hashpw(pin, org.mindrot.jbcrypt.BCrypt.gensalt(10));
    }
    private static String hashLegacy(String pin) {
        try {
            String salt = "Uniguajira_PinSalt_2026_#";
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((salt + pin).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error al calcular hash de PIN", e);
        }
    }
}
