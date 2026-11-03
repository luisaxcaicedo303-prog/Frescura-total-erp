package com.frescuratotal.erp.common.view;

/**
 * PROCESO: Dibuja cuadros y lineas en la consola para que los menus y las
 * tablas se vean ordenados.
 *
 * @author LUISA CAICEDO
 */
public final class ConsoleBox {

    // ancho interior del cuadro
    private static final int WIDTH = 62;

    // solo ASCII para que se vea igual en la ventana Output de NetBeans
    private static final char CORNER = '+';
    private static final char HORIZONTAL = '=';
    private static final char VERTICAL = '|';

    // esta clase no se crea con new, solo se usa directo
    private ConsoleBox() {
    }

    // linea de arriba
    public static void top() {
        System.out.println(CORNER + line() + CORNER);
    }

    // linea que separa secciones
    public static void divider() {
        System.out.println(CORNER + line() + CORNER);
    }

    // linea de abajo
    public static void bottom() {
        System.out.println(CORNER + line() + CORNER);
    }

    // renglon vacio
    public static void empty() {
        row("");
    }

    // texto centrado
    public static void centered(String text) {
        String value = fit(text, WIDTH);
        int spaces = (WIDTH - value.length()) / 2;
        row(" ".repeat(spaces) + value);
    }

    // texto pegado a la izquierda con un poco de sangria
    public static void left(String text) {
        row("  " + fit(text, WIDTH - 2));
    }

    // renglon "Etiqueta: valor" alineado en columna
    public static void field(String label, String value) {
        left(String.format("%-14s %s", label + ":", value));
    }

    // cuadro completo de titulo
    public static void title(String... lines) {
        top();
        empty();

        for (String text : lines) {
            centered(text);
        }

        empty();
        bottom();
    }

    // linea horizontal del ancho del cuadro
    private static String line() {
        return String.valueOf(HORIZONTAL).repeat(WIDTH);
    }

    // escribe un renglon completo
    private static void row(String content) {
        System.out.println(VERTICAL
                + String.format("%-" + WIDTH + "s", content)
                + VERTICAL);
    }

    // recorta el texto si no cabe
    private static String fit(String text, int max) {
        String value = text == null ? "" : text;

        if (value.length() > max) {
            return value.substring(0, max - 3) + "...";
        }

        return value;
    }
}
