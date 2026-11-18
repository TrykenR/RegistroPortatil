package co.edu.uniguajira.autogestion.web;
import jakarta.servlet.http.HttpSession;

public final class SesionAdmin {
 public static final long DURACION_MS=30*60*1000L, AVISO_MS=5*60*1000L, EXTENSION_MS=10*60*1000L;
 private static final String VENCE="administradorVenceEn";
 private SesionAdmin(){}
 public static void iniciar(HttpSession s,long ahora){s.setAttribute(VENCE,ahora+DURACION_MS);}
 public static long vence(HttpSession s){Object value=s.getAttribute(VENCE);return value instanceof Long?(Long)value:0;}
 public static boolean vigente(HttpSession s,long ahora){return s!=null && s.getAttribute("administradorAutenticado")!=null && vence(s)>ahora;}
 public static boolean extender(HttpSession s,long ahora){
  synchronized(s){
   if(!vigente(s,ahora))return false;
   long restante=vence(s)-ahora;
   if(restante>AVISO_MS)return false;
   s.setAttribute(VENCE,vence(s)+EXTENSION_MS);return true;
  }
 }
}
