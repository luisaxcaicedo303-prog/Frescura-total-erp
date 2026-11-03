
package com.frescuratotal.erp.common;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PROCESO: Abre la conexion con la base de datos MySQL. Lee el usuario y
 * la clave del archivo db.properties para no dejarlos escritos dentro del
 * codigo.
 *
 * @author LUISA CAICEDO
 */
public class DatabaseConnection {

    private static final Logger LOG = AppLogger.get(DatabaseConnection.class);

    // el unico objeto de esta clase
    private static DatabaseConnection instance;

    // datos de conexion leidos de db.properties
    private final String url;
    private final String user;
    private final String password;

    // privado para que nadie pueda hacer new DatabaseConnection()
    private DatabaseConnection() {
        Properties properties = new Properties();

        // busca db.properties en src/main/resources
        try (InputStream input = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "db.properties not found. Copy db.properties.example to "
                        + "db.properties and write your login data.");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read db.properties", e);
        }

        // revisa que esten los tres datos
        if (properties.getProperty("db.url") == null
                || properties.getProperty("db.user") == null
                || properties.getProperty("db.password") == null) {
            throw new IllegalStateException(
                    "db.properties needs db.url, db.user and db.password");
        }

        this.url = properties.getProperty("db.url");
        this.user = properties.getProperty("db.user");
        this.password = properties.getProperty("db.password");
    }

    // devuelve el unico objeto y lo crea la primera vez
    // protegido para que dos procesos no creen dos objetos a la vez
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    // abre una conexion nueva con la base de datos
    public Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo conectar a la base de datos", e);
            throw e;
        }
    }
}
