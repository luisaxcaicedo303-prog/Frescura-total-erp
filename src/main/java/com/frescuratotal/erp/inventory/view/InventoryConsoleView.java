
package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Predicate;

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

    // Opciones del menu principal. Quien decide cuales ve cada rol
    // es el controlador (canAccessOption), no la vista.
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

    /**
     * Muestra unicamente las opciones que el controlador autoriza para el usuario.
     */
    public int showMainMenu(Predicate<Integer> canAccess) {
        System.out.println();
        System.out.println("*****************************************************");
        System.out.println("        FRESCURA TOTAL - INVENTARIO Y CALIDAD");
        System.out.println("*****************************************************");

        boolean anyOption = false;

        for (Map.Entry<Integer, String> option : MAIN_MENU_OPTIONS.entrySet()) {
            if (canAccess.test(option.getKey())) {
                System.out.println(" " + option.getKey() + ". " + option.getValue());
                anyOption = true;
            }
        }

        if (!anyOption) {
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
        System.out.println(" 6. Buscar lotes por nombre de producto");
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

    public void showWasteRecords(List<WasteRecord> records,
                                 Map<Integer, String> lotNumbers) {

        if (records == null || records.isEmpty()) {
            System.out.println("  No hay mermas registradas.");
            return;
        }

        final int dateWidth = 16;
        final int reasonWidth = 38;
        final int maxUserWidth = 26;

        // Cada columna se ajusta al contenido para que la tabla quede alineada.
        int idWidth = "ID".length();
        int lotWidth = "Lote".length();
        int quantityWidth = "Cantidad".length();
        int userWidth = "Usuario".length();
        int inspectionWidth = "Insp.".length();

        for (WasteRecord record : records) {
            idWidth = Math.max(idWidth, String.valueOf(record.getId()).length());
            lotWidth = Math.max(lotWidth, wasteLot(record, lotNumbers).length());
            quantityWidth = Math.max(quantityWidth,
                    plain(record.getQuantityLost()).length());
            userWidth = Math.max(userWidth, wasteUser(record).length());
            inspectionWidth = Math.max(inspectionWidth,
                    wasteInspection(record).length());
        }

        userWidth = Math.min(userWidth, maxUserWidth);

        // Orden de las columnas: ID, Fecha, Lote, Cantidad, Usuario, Insp., Motivo
        int[] widths = {idWidth, dateWidth, lotWidth, quantityWidth,
            userWidth, inspectionWidth, reasonWidth};

        final int quantityColumn = 3;

        String border = tableBorder(widths);

        System.out.println();
        System.out.println(border);
        System.out.println(tableRow(widths, quantityColumn, new String[]{
            "ID", "Fecha", "Lote", "Cantidad", "Usuario", "Insp.", "Motivo"}));
        System.out.println(border);

        for (WasteRecord record : records) {

            String date = record.getRegisteredAt() == null
                    ? "-"
                    : record.getRegisteredAt().toString().replace('T', ' ');

            if (date.length() > dateWidth) {
                date = date.substring(0, dateWidth);
            }

            String reason = record.getReason() == null ? "-" : record.getReason();

            List<String> reasonLines = wrapText(reason, reasonWidth);

            // Si el motivo es largo ocupa varias lineas dentro de la misma fila.
            for (int i = 0; i < reasonLines.size(); i++) {

                String[] cells = (i == 0)
                        ? new String[]{
                            String.valueOf(record.getId()),
                            date,
                            wasteLot(record, lotNumbers),
                            plain(record.getQuantityLost()),
                            cut(wasteUser(record), userWidth),
                            wasteInspection(record),
                            reasonLines.get(i)}
                        : new String[]{"", "", "", "", "", "", reasonLines.get(i)};

                System.out.println(tableRow(widths, quantityColumn, cells));
            }

            System.out.println(border);
        }

        System.out.println("Total de mermas: " + records.size());
    }

    // Linea horizontal de la tabla, por ejemplo: +----+--------+
    private String tableBorder(int[] widths) {

        StringBuilder border = new StringBuilder("+");

        for (int width : widths) {
            border.append("-".repeat(width + 2)).append('+');
        }

        return border.toString();
    }

    // Una linea de la tabla con sus separadores verticales.
    // La columna rightAlignedColumn se alinea a la derecha (numeros).
    private String tableRow(int[] widths, int rightAlignedColumn, String[] cells) {

        StringBuilder row = new StringBuilder("|");

        for (int i = 0; i < widths.length; i++) {

            String text = cells[i] == null ? "" : cells[i];

            String padded = (i == rightAlignedColumn)
                    ? String.format("%" + widths[i] + "s", text)
                    : String.format("%-" + widths[i] + "s", text);

            row.append(' ').append(padded).append(" |");
        }

        return row.toString();
    }

    private String wasteInspection(WasteRecord record) {
        return record.getInspectionId() == null
                ? "-"
                : "#" + record.getInspectionId();
    }

    private String wasteLot(WasteRecord record, Map<Integer, String> lotNumbers) {
        return lotNumbers.getOrDefault(
                record.getLotId(), String.valueOf(record.getLotId()));
    }

    private String wasteUser(WasteRecord record) {
        return record.getUser() == null ? "-" : record.getUser();
    }

    // Parte un texto en lineas de maximo "width" caracteres, sin cortar palabras.
    private List<String> wrapText(String text, int width) {

        List<String> lines = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String word : text.trim().split("\\s+")) {

            // Palabras mas largas que la columna se parten a la fuerza.
            while (word.length() > width) {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                lines.add(word.substring(0, width));
                word = word.substring(width);
            }

            if (current.length() == 0) {
                current.append(word);
            } else if (current.length() + 1 + word.length() <= width) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }

        if (current.length() > 0 || lines.isEmpty()) {
            lines.add(current.toString());
        }

        return lines;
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