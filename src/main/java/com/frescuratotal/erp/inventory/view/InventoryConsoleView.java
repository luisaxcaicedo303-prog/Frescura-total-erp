

package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.common.User;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Vista de consola del modulo de inventario.
 * Solo muestra mensajes y lee lo que escribe el usuario: no toma decisiones de negocio.
 * Los textos van sin tildes para que se vean bien en cualquier consola de Windows.
 *
 * @author LUISA CAICEDO
 */
public class InventoryConsoleView {

    private static final String LINE =
            "----------------------------------------------------------------------------------------";

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;

    public InventoryConsoleView() {
        this(new Scanner(System.in));
    }

    public InventoryConsoleView(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("El Scanner no puede ser null.");
        }
        this.scanner = scanner;
    }

    // ------------------------------------------------------------ menus

    public int showMainMenu() {
        System.out.println();
        System.out.println("*****************************************************");
        System.out.println("        FRESCURA TOTAL - INVENTARIO Y CALIDAD");
        System.out.println("*****************************************************");
        System.out.println(" 1. Recibir lote (ingreso de mercancia)");
        System.out.println(" 2. Consultar lotes");
        System.out.println(" 3. Trazabilidad de un lote");
        System.out.println(" 4. Enviar lote a cuarentena");
        System.out.println(" 5. Inspeccion de calidad (inspector)");
        System.out.println(" 6. Registrar merma");
        System.out.println(" 7. Lotes vencidos pendientes de baja");
        System.out.println(" 8. Ejecutar proceso diario de vencimientos");
        System.out.println(" 0. Salir");
        return readInt("Elija una opcion");
    }

    /**
     * Muestra unicamente las opciones autorizadas para el rol del usuario.
     */
    public int showMainMenu(User user) {
        System.out.println();
        System.out.println("*****************************************************");
        System.out.println("        FRESCURA TOTAL - INVENTARIO Y CALIDAD");
        System.out.println("*****************************************************");

        if (user == null) {
            showError("No hay un usuario autenticado.");
            System.out.println(" 0. Salir");
            return readInt("Elija una opcion");
        }

        if (user.isAdmin()) {
            System.out.println(" 1. Recibir lote (ingreso de mercancia)");
            System.out.println(" 2. Consultar lotes");
            System.out.println(" 3. Trazabilidad de un lote");
            System.out.println(" 4. Enviar lote a cuarentena");
            System.out.println(" 5. Inspeccion de calidad");
            System.out.println(" 6. Registrar merma");
            System.out.println(" 7. Lotes vencidos pendientes de baja");
            System.out.println(" 8. Ejecutar proceso diario de vencimientos");
        } else if (user.isOperator()) {
            System.out.println(" 1. Recibir lote (ingreso de mercancia)");
            System.out.println(" 2. Consultar lotes");
            System.out.println(" 3. Trazabilidad de un lote");
            System.out.println(" 4. Enviar lote a cuarentena");
            System.out.println(" 6. Registrar merma");
            System.out.println(" 7. Lotes vencidos pendientes de baja");
        } else if (user.isInspector()) {
            System.out.println(" 2. Consultar lotes");
            System.out.println(" 3. Trazabilidad de un lote");
            System.out.println(" 5. Inspeccion de calidad");
        } else {
            showError("Su rol no tiene acceso al modulo de Inventarios y Calidad.");
        }

        System.out.println(" 0. Salir");
        return readInt("Elija una opcion");
    }

    public int showConsultMenu() {
        System.out.println();
        System.out.println("======================================================");
        System.out.println("                   CONSULTAR LOTES                   ");
        System.out.println("======================================================");
        System.out.println(" 1. Todos los lotes");
        System.out.println(" 2. Lotes con existencias");
        System.out.println(" 3. Lotes proximos a vencer (7 dias o menos)");
        System.out.println(" 4. Lotes por ubicacion (pasillo y estante)");
        System.out.println(" 5. Lotes en cuarentena pendientes de inspeccion");
        System.out.println(" 0. Volver");
        return readInt("Elija una opcion");
    }

    // ------------------------------------------------------------ mensajes

    public void showTitle(String title) {
        int width = 54;
        int spaces = Math.max(0, (width - title.length()) / 2);

        System.out.println();
        System.out.println("=".repeat(width));
        System.out.println(" ".repeat(spaces) + title);
        System.out.println("=".repeat(width));
    }

    public void showMessage(String message) {
        System.out.println(message);
    }

    public void showSuccess(String message) {
        System.out.println("[OK] " + message);
    }

    public void showError(String message) {
        System.out.println("[ERROR] " + message);
    }

    // ------------------------------------------------------------ lecturas

    public String readLine(String prompt) {
        System.out.print(prompt + ": ");
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Entrada cerrada.");
        }
        return scanner.nextLine().trim();
    }

    public String readRequiredText(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            showError("Este dato es obligatorio.");
        }
    }

    public String readOptionalText(String prompt) {
        String text = readLine(prompt + " (opcional, Enter para omitir)");
        return text.isEmpty() ? null : text;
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

    public BigDecimal readDecimal(String prompt) {
        while (true) {
            String text = readLine(prompt).replace(',', '.');
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException e) {
                showError("Escriba un numero valido (ejemplo: 25.5).");
            }
        }
    }

    public LocalDate readDate(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                showError("Fecha invalida. Use el formato AAAA-MM-DD (ejemplo: 2026-12-31).");
            }
        }
    }

    // ------------------------------------------------------------ ubicaciones de bodega

    public void showSections(Map<Integer, String> sections) {
        showTitle("SECCION DE BODEGA");
        if (sections == null || sections.isEmpty()) {
            showError("No existe una seccion activa para la categoria del producto.");
            return;
        }

        sections.forEach((id, name) ->
                System.out.printf("  %3d - %s%n", id, name));
    }

    public void showAisles(Map<Integer, String> aisles) {
        showTitle("PASILLOS DISPONIBLES");
        if (aisles == null || aisles.isEmpty()) {
            showError("No hay pasillos activos en esta seccion.");
            return;
        }

        aisles.forEach((id, code) ->
                System.out.printf("  %3d - %s%n", id, code));
    }

    public void showShelves(List<Map<String, Object>> shelves) {
        showTitle("ESTANTES DISPONIBLES");

        if (shelves == null || shelves.isEmpty()) {
            showError("No hay estantes con posiciones disponibles en este pasillo.");
            return;
        }

        System.out.println(LINE);
        System.out.printf("%-6s %-15s %-20s %12s %12s %12s%n",
                "ID", "CODIGO", "NOMBRE", "CAPACIDAD", "OCUPADAS", "DISPONIBLES");
        System.out.println(LINE);

        for (Map<String, Object> shelf : shelves) {
            System.out.printf("%-6s %-15s %-20s %12s %12s %12s%n",
                    shelf.get("id_estante"),
                    shelf.get("codigo"),
                    shelf.get("nombre"),
                    shelf.get("capacidad_posiciones"),
                    shelf.get("posiciones_ocupadas"),
                    shelf.get("posiciones_disponibles"));
        }

        System.out.println(LINE);
        System.out.println("Seleccione el ID del estante donde se almacenara el lote.");
    }

    // ------------------------------------------------------------ listados

    public void showLots(String title, List<Lot> lots, Map<Integer, String> productNames) {
        showTitle(title);

        if (lots == null || lots.isEmpty()) {
            System.out.println("No se encontraron lotes.");
            return;
        }

        int[] widths = {4, 20, 22, 10, 12, 19, 15};

        String[] headers = {
            "ID", "LOTE", "PRODUCTO", "CANTIDAD",
            "VENCE", "ESTADO", "UBICACION"
        };

        StringBuilder border = new StringBuilder("+");

        for (int width : widths) {
            border.append("-".repeat(width + 2)).append("+");
        }

        String line = border.toString();

        System.out.println(line);
        printTableRow(headers, widths);
        System.out.println(line);

        for (Lot lot : lots) {
            String[] values = {
                String.valueOf(lot.getId()),
                lot.getLotNumber(),
                productName(lot.getProductId(), productNames),
                plain(lot.getQuantity()),
                String.valueOf(lot.getExpirationDate()),
                statusLabel(lot.getStatus()),
                lot.getAisle() + " / " + lot.getShelf()
            };

            printTableRow(values, widths);
            System.out.println(line);
        }

        System.out.println("Total: " + lots.size() + " lote(s).");
    }

    private void printTableRow(String[] values, int[] widths) {
        StringBuilder row = new StringBuilder("|");

        for (int i = 0; i < values.length; i++) {
            String value = values[i] == null ? "-" : values[i];

            if (value.length() > widths[i]) {
                value = value.substring(0, widths[i] - 3) + "...";
            }

            row.append(" ")
               .append(String.format("%-" + widths[i] + "s", value))
               .append(" |");
        }

        System.out.println(row);
    }

    public void showLotDetail(Lot lot, Map<Integer, String> productNames) {
        System.out.println("Lote:               " + lot.getLotNumber() + " (ID " + lot.getId() + ")");
        System.out.println("Producto:           " + productName(lot.getProductId(), productNames));
        System.out.println("Cantidad inicial:   " + plain(lot.getInitialQuantity()));
        System.out.println("Cantidad actual:    " + plain(lot.getQuantity()));
        System.out.println("Fecha de ingreso:   "
                + (lot.getEntryDate() == null ? "-" : lot.getEntryDate().format(DATE_TIME)));
        System.out.println("Fecha de vencim.:   " + lot.getExpirationDate()
                + " (" + lot.daysUntilExpiration() + " dias)");
        System.out.println("Estado:             " + statusLabel(lot.getStatus()));
        System.out.println("Ubicacion:          " + lot.getAisle() + " / " + lot.getShelf());
    }

    public void showTextList(String title, List<String> items, String emptyMessage) {
        System.out.println(title);
        if (items == null || items.isEmpty()) {
            System.out.println("  " + emptyMessage);
            return;
        }
        for (String item : items) {
            System.out.println("  - " + item);
        }
    }

    public void showProducts(Map<Integer, String> productNames) {
        showTitle("PRODUCTOS");
        productNames.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> System.out.printf("%3d - %s%n", e.getKey(), e.getValue()));
    }

    public void showSuppliers(Map<Integer, String> suppliers) {
        System.out.println("Proveedores que suministran este producto:");
        suppliers.forEach((id, name) -> System.out.printf("  %3d - %s%n", id, name));
    }

    // ------------------------------------------------------------ ayudas

    public String statusLabel(LotStatus status) {
        if (status == null) {
            return "-";
        }
        switch (status) {
            case AVAILABLE:
                return "Disponible";
            case NEAR_EXPIRY:
                return "Proximo a vencer";
            case EXPIRED:
                return "Vencido";
            case IN_QUARANTINE:
                return "En cuarentena";
            case REJECTED:
                return "Rechazado";
            default:
                return status.name();
        }
    }

    private String productName(int productId, Map<Integer, String> productNames) {
        if (productNames != null && productNames.containsKey(productId)) {
            return productNames.get(productId);
        }
        return "Producto #" + productId;
    }

    private String plain(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }

    private String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }
}
