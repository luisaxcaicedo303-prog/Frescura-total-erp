/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

/**
 *
 * @author LUISA CAICEDO
 */


import com.frescuratotal.erp.common.DatabaseConnection;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Dice si la base de datos esta lista para las pruebas de integracion.
 *
 * Las pruebas de los DAO leen la base real (MySQL con docs/database.sql cargado).
 * En un computador sin MySQL, sin db.properties o sin los datos cargados,
 * esas pruebas se OMITEN (aparecen como "Skipped") en lugar de fallar,
 * asi "Clean and Build" no se cae.
 */
final class DatabaseAvailability {

    // se calcula una sola vez para no repetir la conexion en cada prueba
    private static Boolean available;
    private static String reason = "";

    private DatabaseAvailability() {
    }

    static synchronized boolean isAvailable() {
        if (available == null) {
            available = check();
        }
        return available;
    }

    // motivo por el que se omiten las pruebas (para mostrarlo en el reporte)
    static String skipMessage() {
        return "Pruebas de integracion omitidas: " + reason;
    }

    private static boolean check() {
        // no esperar mas de 3 segundos si MySQL no responde
        DriverManager.setLoginTimeout(3);
        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT COUNT(*) FROM lotes_inventario")) {
            if (resultSet.next() && resultSet.getInt(1) > 0) {
                return true;
            }
            reason = "la base no tiene datos; ejecuta docs/database.sql.";
            return false;
        } catch (Exception e) {
            // db.properties ausente, MySQL apagado, base inexistente, etc.
            reason = "no hay conexion con MySQL (" + e.getClass().getSimpleName() + ").";
            return false;
        }
    }
}