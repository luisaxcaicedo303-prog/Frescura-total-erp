/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.test;

import com.frescuratotal.erp.inventory.dao.CategoryDAO;
import com.frescuratotal.erp.inventory.model.Category;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class CategoryDAOTest {

    private CategoryDAO categoryDAO;

    @BeforeEach
    void setUp() {
        // sin MySQL o sin datos cargados, la prueba se omite en vez de fallar
        assumeTrue(DatabaseAvailability.isAvailable(),
                DatabaseAvailability.skipMessage());
        categoryDAO = new CategoryDAO();
    }

    @Test
    void testFindAll() throws SQLException {

        // PRUEBA 1: consultar todas las categorias
        System.out.println("===== PRUEBA 1: FIND ALL =====");

        List<Category> categories = categoryDAO.findAll();

        assertNotNull(categories, "La lista de categorias no debe ser null.");

        System.out.println("Cantidad de categorias: "
                + categories.size());

        for (Category category : categories) {
            System.out.println(category);
        }
    }

    @Test
    void testFindById() throws SQLException {

        // PRUEBA 2: buscar categoria por ID
        System.out.println("\n===== PRUEBA 2: FIND BY ID =====");

        Category category = categoryDAO.findById(1);

        assertNotNull(category,
                "Debe existir una categoria con ID 1 para esta prueba.");

        System.out.println("Categoria encontrada:");
        System.out.println(category);
    }

    @Test
    void testFindByName() throws SQLException {

        // PRUEBA 3: buscar categoria por nombre
        System.out.println("\n===== PRUEBA 3: FIND BY NAME =====");

        List<Category> results = categoryDAO.findByName("Frut");

        assertNotNull(results, "La lista de resultados no debe ser null.");

        for (Category result : results) {
            System.out.println(result);
        }
    }
}