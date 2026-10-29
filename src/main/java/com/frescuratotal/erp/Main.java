/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

/**
 *
 * @author LUISA CAICEDO
 */
package com.frescuratotal.erp;

import com.frescuratotal.erp.common.DatabaseConnection;
import java.sql.Connection;


public class Main {

    public static void main(String[] args) {

        // Intentamos abrir una conexión con la base de datos.
        // "try-with-resources": el paréntesis del try abre la conexión
        // y Java la CIERRA automáticamente al terminar el bloque,
        // así no dejamos conexiones abiertas sin necesidad.
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {

            // Si llegamos aquí, la conexión funcionó
            System.out.println("Conexión exitosa a la base de datos");

        } catch (Exception e) {

            // Si algo falla (MySQL apagado, clave mala, base inexistente),
            // el programa no se rompe: muestra el motivo del error
            System.out.println("Error de conexión: " + e.getMessage());
        }
    }
}