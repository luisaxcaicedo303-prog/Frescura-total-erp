/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

import com.frescuratotal.erp.inventory.dao.CategoryDAO;
import com.frescuratotal.erp.inventory.model.Category;

import java.sql.SQLException;
import java.util.List;

public class CategoryDAOTest {

    public static void main(String[] args) {

        CategoryDAO categoryDAO = new CategoryDAO();

        try {

            // PRUEBA 1: consultar todas las categorias
            System.out.println("===== PRUEBA 1: FIND ALL =====");

            List<Category> categories = categoryDAO.findAll();

            System.out.println("Cantidad de categorias: "
                    + categories.size());

            for (Category category : categories) {
                System.out.println(category);
            }

            // PRUEBA 2: buscar categoria por ID
            System.out.println("\n===== PRUEBA 2: FIND BY ID =====");

            Category category = categoryDAO.findById(1);

            if (category != null) {
                System.out.println("Categoria encontrada:");
                System.out.println(category);
            } else {
                System.out.println("No se encontro la categoria.");
            }

            // PRUEBA 3: buscar categoria por nombre
            System.out.println("\n===== PRUEBA 3: FIND BY NAME =====");

            List<Category> results = categoryDAO.findByName("Frut");

            for (Category result : results) {
                System.out.println(result);
            }

        } catch (SQLException e) {
            System.out.println("Error al probar CategoryDAO:");
            e.printStackTrace();
        }
    }
}
