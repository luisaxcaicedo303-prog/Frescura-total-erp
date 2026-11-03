package com.frescuratotal.erp;

import com.frescuratotal.erp.common.controller.MainController;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * PROCESO: Es la puerta de entrada del programa. Prepara la consola para
 * que se vean bien las letras y le entrega el control al menu principal.
 *
 * @author LUISA CAICEDO
 */
public class Main {

    public static void main(String[] args) {

        // salida en UTF-8
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));

        // un solo Scanner para todo el programa
        new MainController(new Scanner(System.in)).run();
    }
}
