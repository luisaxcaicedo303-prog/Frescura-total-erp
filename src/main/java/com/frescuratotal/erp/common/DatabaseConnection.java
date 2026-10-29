/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Clase encargada de conectar el programa con la base de datos.
 *
 * Usa el patrón SINGLETON: en toda la aplicación existe un solo objeto
 * de esta clase. Los datos de conexión NO están escritos en el código:
 * se leen del archivo db.properties, que Git ignora, para no exponer
 * la contraseña en el repositorio.
 *
 * @author Luisa Fernanda Caicedo Florez
 */
public class DatabaseConnection {

    // Única instancia de la clase (empieza en null hasta que se pide la primera vez)
    private static DatabaseConnection instance;

    // Datos de conexión leídos del archivo de configuración
    private final String url;
    private final String user;
    private final String password;

    // Constructor PRIVADO: nadie desde afuera puede hacer "new DatabaseConnection()"
    private DatabaseConnection() {
        Properties properties = new Properties();

        // Busca db.properties dentro de src/main/resources
        // (Maven lo copia automáticamente al compilar)
        try (InputStream input = DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "db.properties not found. Copy db.properties.example to "
                        + "db.properties and write your credentials.");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read db.properties", e);
        }

        // Guarda cada dato leído del archivo
        this.url = properties.getProperty("db.url");
        this.user = properties.getProperty("db.user");
        this.password = properties.getProperty("db.password");
    }

    // Devuelve la única instancia; si todavía no existe, la crea
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    // Abre y devuelve una conexión nueva con la base de datos.
    // "throws SQLException" avisa que puede fallar (MySQL apagado, clave incorrecta...)
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}