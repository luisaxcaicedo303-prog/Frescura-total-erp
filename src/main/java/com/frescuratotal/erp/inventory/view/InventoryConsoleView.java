
package com.frescuratotal.erp.inventory.view;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Predicate;

/**
 * Nucleo de la vista de consola del modulo de inventario.
 * Dibuja los paneles, muestra mensajes, lee lo que escribe el usuario
 * y muestra el menu principal. No toma decisiones de negocio.
 *
 * Los listados de cada tema viven en LotView, ReceivingView y WasteView,
 * que usan este nucleo para imprimir.
 *
 * Los textos y los bordes usan solo caracteres ASCII (sin tildes ni caracteres de dibujo)
 * para que la alineacion se mantenga igual en cualquier fuente, zoom o consola.
 *
 * @author LUISA CAICEDO
 */
public class InventoryConsoleView {

    private static final int MIN_PANEL_WIDTH = 62;
    private static final int MAX_PANEL_WIDTH = 100;
    private static final int PANEL_PADDING = 2;

    private final Scanner scanner;
    private boolean operationPanelOpen;
    private String operationPanelTitle;
    private int operationPanelWidth;

    public InventoryConsoleView() {
        this(new Scanner(System.in));
    }

    public InventoryConsoleView(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("El Scanner no puede ser null.");
        }
        this.scanner = scanner;
    }

    // ------------------------------------------------------------ limpieza de consola

    /**
     * Limpia la pantalla antes de mostrar una nueva pantalla.
     * En NetBeans desplaza el contenido anterior.
     */
    public void clearConsole() {

        if (System.console() != null) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        } else {
            // Alternativa para la ventana Output de NetBeans.
            for (int i = 0; i < 60; i++) {
                System.out.println();
            }
        }
    }

    /**
     * Espera que el usuario presione ENTER.
     */
    public void pause() {
        System.out.println();
        System.out.print("  Presione ENTER para continuar...");

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        scanner.nextLine();
    }

    // ------------------------------------------------------------ menu principal

    private static final Map<Integer, String> MAIN_MENU_OPTIONS = new LinkedHashMap<>();

    static {
        MAIN_MENU_OPTIONS.put(1, "Recibir lote (ingreso de mercancia)");
        MAIN_MENU_OPTIONS.put(2, "Consultar lotes");
        MAIN_MENU_OPTIONS.put(3, "Trazabilidad de un lote");
        MAIN_MENU_OPTIONS.put(4, "Enviar lote a cuarentena");
        MAIN_MENU_OPTIONS.put(5, "Inspeccion de calidad");
        MAIN_MENU_OPTIONS.put(6, "Registrar merma");
        MAIN_MENU_OPTIONS.put(7, "Lotes vencidos pendientes de baja");
        MAIN_MENU_OPTIONS.put(8, "Ejecutar proceso diario de vencimientos");
        MAIN_MENU_OPTIONS.put(9, "Consultar mermas");
    }

    public int showMainMenu(Predicate<Integer> canAccess) {

        List<String> rows = new ArrayList<>();

        rows.add("INVENTARIOS Y CALIDAD");
        rows.add("");
        rows.add("MENU DE INVENTARIO");

        boolean anyOption = false;

        for (Map.Entry<Integer, String> option : MAIN_MENU_OPTIONS.entrySet()) {
            if (canAccess.test(option.getKey())) {
                rows.add("[" + option.getKey() + "]  " + option.getValue());
                anyOption = true;
            }
        }

        if (!anyOption) {
            rows.add("Su rol no tiene opciones disponibles.");
        }

        rows.add("");
        rows.add("[0]  Volver al menu principal");

        printPanel("FRESCURA TOTAL", rows);

        return readInt("Seleccione una opcion");
    }

    // ------------------------------------------------------------ formato dinamico de paneles

    /**
     * Calcula el ancho del panel segun el contenido.
     * Respeta un ancho minimo y uno maximo.
     */
    private int calculatePanelWidth(String title, List<String> rows) {

        int contentWidth = title == null ? 0 : title.length();

        if (rows != null) {
            for (String row : rows) {
                if (row != null) {
                    contentWidth = Math.max(contentWidth, row.length());
                }
            }
        }

        return Math.min(
                MAX_PANEL_WIDTH,
                Math.max(MIN_PANEL_WIDTH, contentWidth + PANEL_PADDING * 2)
        );
    }

    /**
     * Inicia un unico panel para toda la operacion.
     * Los mensajes y listados se acumulan hasta cerrar la operacion.
     */
    public void beginPanel(String title) {
        if (operationPanelOpen) {
            return;
        }

        operationPanelOpen = true;
        operationPanelTitle = title == null ? "OPERACION" : title;

        // Durante una operacion se usa el ancho maximo permitido para que
        // el panel no tenga que cambiar de tamano mientras se solicitan datos.
        operationPanelWidth = MAX_PANEL_WIDTH;
        int innerWidth = operationPanelWidth - 2;

        System.out.println();
        System.out.println("+" + "=".repeat(innerWidth) + "+");
        printCentered(operationPanelTitle, innerWidth);
    }

    /**
     * Cierra el unico panel que contiene toda la operacion.
     */
    public void endPanel() {
        if (!operationPanelOpen) {
            return;
        }

        System.out.println("+" + "=".repeat(operationPanelWidth - 2) + "+");
        operationPanelOpen = false;
        operationPanelTitle = null;
        operationPanelWidth = 0;
    }

    /**
     * Dentro de una operacion imprime el contenido en el panel abierto.
     * Fuera de una operacion conserva los paneles independientes de los menus.
     * Lo usan tambien LotView, ReceivingView y WasteView.
     */
    void printPanel(String title, List<String> rows) {
        if (operationPanelOpen) {
            if (title != null
                    && !title.equals(operationPanelTitle)
                    && !title.equals("INFORMACION")
                    && !title.equals("ATENCION")
                    && !title.equals("OPERACION EXITOSA")) {
                printWrappedPanelRow("--- " + title + " ---", operationPanelWidth - 2);
            }

            if (rows != null) {
                for (String row : rows) {
                    if (row == null || row.isEmpty()) {
                        printEmptyPanelRow(operationPanelWidth - 2);
                    } else {
                        printWrappedPanelRow(row, operationPanelWidth - 2);
                    }
                }
            }
            return;
        }

        printCompletePanel(title, rows);
    }

    private void printCompletePanel(String title, List<String> rows) {
        int width = calculatePanelWidth(title, rows);
        int innerWidth = width - 2;

        System.out.println();
        System.out.println("+" + "=".repeat(innerWidth) + "+");
        printCentered(title, innerWidth);

        if (rows != null) {
            for (String row : rows) {
                if (row == null || row.isEmpty()) {
                    printEmptyPanelRow(innerWidth);
                } else {
                    printWrappedPanelRow(row, innerWidth);
                }
            }
        }

        System.out.println("+" + "=".repeat(innerWidth) + "+");
    }

    private void printCentered(String text, int width) {

        if (text == null) {
            text = "";
        }

        if (text.length() > width) {
            text = text.substring(0, width);
        }

        int left = (width - text.length()) / 2;
        int right = width - text.length() - left;

        System.out.println("|"
                + " ".repeat(left)
                + text
                + " ".repeat(right)
                + "|");
    }

    private void printEmptyPanelRow(int width) {
        System.out.println("|" + " ".repeat(width) + "|");
    }

    /**
     * Ajusta automaticamente los textos largos al ancho del panel.
     */
    private void printWrappedPanelRow(String text, int width) {

        int availableWidth = width - PANEL_PADDING * 2;
        // Si la fila cabe, se imprime tal cual para no perder el relleno de las tablas.
        // Solo se parte en palabras cuando es mas larga que el panel.
        List<String> lines = text.length() <= availableWidth
                ? List.of(text)
                : TextFormat.wrapText(text, availableWidth);

        for (String line : lines) {

            String content = " ".repeat(PANEL_PADDING)
                    + line
                    + " ".repeat(availableWidth - line.length())
                    + " ".repeat(PANEL_PADDING);

            System.out.println("|" + content + "|");
        }
    }

    // ------------------------------------------------------------ mensajes

    public void showTitle(String title) {
        if (operationPanelOpen) {
            if (title != null && !title.equals(operationPanelTitle)) {
                printEmptyPanelRow(operationPanelWidth - 2);
                printWrappedPanelRow("--- " + title + " ---", operationPanelWidth - 2);
            }
        } else {
            printPanel(title, new ArrayList<>());
        }
    }

    public void showMessage(String message) {

        List<String> rows = new ArrayList<>();
        rows.add(message);

        printPanel("INFORMACION", rows);
    }

    public void showSuccess(String message) {

        List<String> rows = new ArrayList<>();
        rows.add("[OK] " + message);

        printPanel("OPERACION EXITOSA", rows);
    }

    public void showError(String message) {

        List<String> rows = new ArrayList<>();
        rows.add("[ERROR] " + message);

        printPanel("ATENCION", rows);
    }

    // ------------------------------------------------------------ lecturas

    public String readLine(String prompt) {
        if (operationPanelOpen) {
            printWrappedPanelRow(prompt + ":", operationPanelWidth - 2);
            System.out.print("> ");
        } else {
            System.out.print(prompt + ": ");
        }

        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }

        return scanner.nextLine().trim();
    }

    public int readInt(String prompt) {

        while (true) {

            String text = readLine(prompt);

            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                showError("Escriba un numero entero valido.");
            }
        }
    }
}
