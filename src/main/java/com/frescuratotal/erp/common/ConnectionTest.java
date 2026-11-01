/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.common;

/**
 *
 * @author LUISA CAICEDO
 */


import java.sql.Connection;
import java.sql.SQLException;

public class ConnectionTest {

    public static void main(String[] args) {

        System.out.println("Iniciando prueba de conexion...");

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            System.out.println("Conexion exitosa con MySQL.");
            System.out.println("Base de datos: "
                    + connection.getCatalog());

        } catch (SQLException e) {

            System.out.println("Error al conectar con MySQL.");
            System.out.println("Detalle: " + e.getMessage());

        } catch (RuntimeException e) {

            System.out.println("Error en la configuracion.");
            System.out.println("Detalle: " + e.getMessage());
        }
    }
}

