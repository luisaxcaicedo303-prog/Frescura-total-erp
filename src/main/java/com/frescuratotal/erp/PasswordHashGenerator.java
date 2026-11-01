
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java
 */
package com.frescuratotal.erp;

import org.mindrot.jbcrypt.BCrypt;

/**
 *
 * @author LUISA CAICEDO
 */
public class PasswordHashGenerator {

    public static void main(String[] args) {

        String password = "Frescura2026*";

        String hash = BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );

        System.out.println();
        System.out.println("========================================");
        System.out.println(" GENERADOR DE CONTRASENAS - FRESCURA TOTAL");
        System.out.println("========================================");
        System.out.println("Contrasena original: " + password);
        System.out.println("Hash BCrypt generado:");
        System.out.println(hash);
        System.out.println("========================================");
    }
}
