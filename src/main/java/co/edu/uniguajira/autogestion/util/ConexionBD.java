package co.edu.uniguajira.autogestion.util;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

public final class ConexionBD {
    static {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { throw new ExceptionInInitializerError(e); }
    }

    public static Connection obtenerConexion() throws SQLException {
        Config config = configurar(System.getenv());
        return DriverManager.getConnection(config.url(), config.usuario(), config.clave());
    }

    record Config(String url, String usuario, String clave) {}

    static Config configurar(Map<String,String> env) throws SQLException {
        String full = valor(env,"MYSQL_URL",valor(env,"MYSQL_PRIVATE_URL",valor(env,"DATABASE_URL","")));
        String host, port, database, user, password;
        if (!full.isBlank()) {
            try {
                URI uri = URI.create(full);
                if (!"mysql".equalsIgnoreCase(uri.getScheme()) || uri.getHost()==null || uri.getRawUserInfo()==null) throw new IllegalArgumentException();
                host=uri.getHost(); port=String.valueOf(uri.getPort()==-1?3306:uri.getPort());
                database=uri.getPath()==null || uri.getPath().length()<2?"railway":uri.getPath().substring(1);
                String[] credentials=uri.getRawUserInfo().split(":",2);
                user=decode(credentials[0]); password=credentials.length>1?decode(credentials[1]):"";
            } catch (IllegalArgumentException e) { throw new SQLException("La URL configurada de MySQL no es válida."); }
        } else {
            host=valor(env,"MYSQLHOST","localhost");port=valor(env,"MYSQLPORT","3306");
            database=valor(env,"MYSQLDATABASE","autogestion_portatiles");
            user=valor(env,"MYSQLUSER","root");password=env.getOrDefault("MYSQLPASSWORD","");
        }
        if(!port.matches("[0-9]{1,5}") || Integer.parseInt(port)<1 || Integer.parseInt(port)>65535 || !database.matches("[A-Za-z0-9_-]+")) throw new SQLException("Configuración de MySQL inválida.");
        if(host.contains(":" ) && !host.startsWith("["))host="["+host+"]";
        String url="jdbc:mysql://"+host+":"+port+"/"+database+"?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota&sessionVariables=time_zone='-05:00'&connectTimeout=10000&socketTimeout=15000";
        return new Config(url,user,password);
    }

    private static String valor(Map<String,String> env,String name,String fallback) {
        String value=env.get(name);return value==null || value.isBlank()?fallback:value;
    }
    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+","%2B"),StandardCharsets.UTF_8);
    }
}
