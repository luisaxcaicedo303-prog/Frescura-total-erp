/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

// Clases de Java que necesitamos para trabajar con bases de datos (JDBC)
import java.sql.Connection;      // Representa la conexión abierta con la base de datos
import java.sql.DriverManager;   // Es el "gestor" que crea conexiones usando el driver de MySQL
import java.sql.SQLException;    // Error que ocurre cuando algo falla con la base de datos


public class DatabaseConnection {

    // ----- DATOS DE CONEXIÓN -----
    // "static" = pertenecen a la clase, no a un objeto.
    // "final" = son constantes, no cambian mientras el programa corre.

    // URL de la base de datos. Cada parte significa:
    //  jdbc:mysql://   -> usamos el driver de MySQL
    //  127.0.0.1       -> la base de datos está en este mismo computador
    //  3306            -> puerto por donde MySQL recibe conexiones
    //  erp_frescura_total -> nombre de la base de datos que creó el script
    //  useSSL=false    -> sin cifrado, porque es una conexión local de pruebas
    //  serverTimezone  -> zona horaria, para que las fechas se guarden bien
    
    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/erp_frescura_total?useSSL=false&serverTimezone=America/Bogota";

    // Usuario de la base de datos (XAMPP trae "root" por defecto)
    private static final String USER = "root";

    // Contraseña (XAMPP trae la contraseña vacía por defecto)
    private static final String PASSWORD = "";

    // ----- PATRÓN SINGLETON -----

    // Aquí se guarda la única instancia de la clase.
    // Empieza en null porque todavía no se ha creado.
    private static DatabaseConnection instance;

    // El constructor es PRIVADO: nadie desde afuera puede escribir
    // "new DatabaseConnection()". Esto obliga a usar getInstance().
    private DatabaseConnection() {
    }

    /**
     * Devuelve la única instancia de la clase.
     * Si todavía no existe, la crea. Si ya existe, devuelve la misma.
     */
    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }

    /**
     * Abre una conexión nueva con la base de datos y la devuelve.
     *
     * "throws SQLException" avisa que este método puede fallar
     * (por ejemplo, si MySQL está apagado o la clave es incorrecta),
     * y quien lo llame debe manejar ese error.
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
