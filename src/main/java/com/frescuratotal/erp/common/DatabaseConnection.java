/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.frescuratotal.erp.common;
/**
 *
 * @author LUISA CAICEDO
 */

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Conecta el programa con la base de datos
 * Usa Singleton para que solo exista un objeto de esta clase
 * Los datos de conexion vienen de db.properties para no dejar la clave en el codigo
 */
public class DatabaseConnection {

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
    // synchronized para que dos hilos no creen dos objetos
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    // abre una conexion nueva con la base de datos
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}