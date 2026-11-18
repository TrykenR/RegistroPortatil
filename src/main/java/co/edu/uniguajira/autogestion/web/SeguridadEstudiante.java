package co.edu.uniguajira.autogestion.web;
import co.edu.uniguajira.autogestion.util.ConexionBD;
import jakarta.servlet.http.*;
import java.sql.*;
import java.security.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

public final class SeguridadEstudiante {
 private SeguridadEstudiante() {}
 public static String hash(String token) {
  try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
  catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
 }
 public static boolean autorizado(HttpServletRequest r, int id) {
  HttpSession s=r.getSession(false);
  if(s==null || !Integer.valueOf(id).equals(s.getAttribute("estudianteAutenticado"))) return false;
  Long hasta=(Long)s.getAttribute("estudianteHasta");
  if(hasta==null || hasta<=System.currentTimeMillis())return false;
  try{return tokenValido((String)s.getAttribute("estudianteToken"),id);}
  catch(SQLException e){return false;}
 }
 public static String iniciar(HttpServletRequest r,int id) throws SQLException {
  byte[] bytes=new byte[32]; new SecureRandom().nextBytes(bytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  try(Connection c=ConexionBD.obtenerConexion(); PreparedStatement p=c.prepareStatement(
   "INSERT INTO Autorizaciones_Offline(token_hash,id_estudiante,vence_en) VALUES(?,?,DATE_ADD(NOW(),INTERVAL 7 DAY))")) {
   p.setString(1,hash(token)); p.setInt(2,id); p.executeUpdate();
  }
  HttpSession s=r.getSession(true); r.changeSessionId();
  s.setAttribute("estudianteToken",token);
  s.setAttribute("estudianteAutenticado",id); s.setAttribute("estudianteHasta",System.currentTimeMillis()+10*60*1000L);
  return token;
 }
 public static boolean tokenValido(String token,int id) throws SQLException {
  if(token==null || !token.matches("[A-Za-z0-9_-]{43}")) return false;
  try(Connection c=ConexionBD.obtenerConexion(); PreparedStatement p=c.prepareStatement(
   "SELECT 1 FROM Autorizaciones_Offline WHERE token_hash=? AND id_estudiante=? AND vence_en>NOW()")) {
   p.setString(1,hash(token)); p.setInt(2,id);
   try(ResultSet rs=p.executeQuery()){return rs.next();}
  }
 }
}
