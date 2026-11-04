package com.frescuratotal.erp.common.view;

import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * PROCESO: Acciones de consola que usan todas las vistas del ERP: limpiar
 * la pantalla, esperar ENTER y leer una linea. Antes este codigo estaba
 * copiado en cada vista; ahora esta en un solo lugar.
 *
 * @author LUISA CAICEDO
 */
public final class ConsoleScreen {

    // lineas en blanco para "limpiar" la ventana Output de NetBeans
    private static final int BLANK_LINES = 60;

    // esta clase no se crea con new, solo se usa directo
    private ConsoleScreen() {
    }

    // Limpia la pantalla. En NetBeans desplaza el contenido anterior.
    public static void clear() {
        if (System.console() != null) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        } else {
            for (int i = 0; i < BLANK_LINES; i++) {
                System.out.println();
            }
        }
    }

    // Espera que el usuario presione ENTER.
    public static void pause(Scanner scanner) {
        System.out.println();
        System.out.print("  Presione ENTER para continuar...");
        nextLine(scanner);
    }

    // Muestra el mensaje y devuelve lo que escribe el usuario, sin espacios a los lados.
    public static String readLine(Scanner scanner, String prompt) {
        return readRawLine(scanner, prompt).trim();
    }

    // Igual que readLine pero sin quitar espacios (por ejemplo, para contrasenas).
    public static String readRawLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return nextLine(scanner);
    }

    // Si la entrada se cerro, avisa con NoSuchElementException.
    private static String nextLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }
        return scanner.nextLine();
    }
}
