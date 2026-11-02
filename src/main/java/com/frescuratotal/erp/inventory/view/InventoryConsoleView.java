package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Predicate;

/**
 * Vista de consola del modulo de inventario.
 * Solo muestra mensajes y lee lo que escribe el usuario: no toma decisiones de negocio.
 * Los textos y los bordes usan solo caracteres ASCII (sin tildes ni caracteres de dibujo)
 * para que la alineacion se mantenga igual en cualquier fuente, zoom o consola.
 *
 * @author LUISA CAICEDO
 */
public class InventoryConsoleView {

    private static final int MIN_PANEL_WIDTH = 62;
    private static final int MAX_PANEL_WIDTH = 100;
    private static final int PANEL_PADDING = 2;

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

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

    // ------------------------------------------------------------ menus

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

    public int showConsultMenu() {

        List<String> rows = new ArrayList<>();

        rows.add("[1]  Todos los lotes");
        rows.add("[2]  Lotes con existencias");
        rows.add("[3]  Lotes proximos a vencer (7 dias o menos)");
        rows.add("[4]  Lotes por ubicacion (pasillo y estante)");
        rows.add("[5]  Lotes en cuarentena pendientes de inspeccion");
        rows.add("[6]  Buscar lotes por nombre de producto");
        rows.add("");
        rows.add("[0]  Volver al menu anterior");

        printPanel("OPCIONES DE CONSULTA", rows);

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
     */
    private void printPanel(String title, List<String> rows) {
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
                : wrapText(text, availableWidth);

        for (String line : lines) {

            String content = " ".repeat(PANEL_PADDING)
                    + line
                    + " ".repeat(availableWidth - line.length())
                    + " ".repeat(PANEL_PADDING);

            System.out.println("|" + content + "|");
        }
    }

    /**
     * Divide textos largos sin salirse del ancho disponible.
     */
    private List<String> wrapText(String text, int width) {

        List<String> lines = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            lines.add("");
            return lines;
        }

        StringBuilder current = new StringBuilder();

        for (String word : text.trim().split("\\s+")) {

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

    // ------------------------------------------------------------ ubicaciones de bodega

    public void showSections(Map<Integer, String> sections) {

        List<String> rows = new ArrayList<>();

        if (sections == null || sections.isEmpty()) {
            rows.add("No existe una seccion activa para la categoria del producto.");
        } else {
            sections.forEach((id, name) ->
                    rows.add(String.format("%3d - %s", id, name)));
        }

        printPanel("SECCION DE BODEGA", rows);
    }

    public void showAisles(Map<Integer, String> aisles) {

        List<String> rows = new ArrayList<>();

        if (aisles == null || aisles.isEmpty()) {
            rows.add("No hay pasillos activos en esta seccion.");
        } else {
            aisles.forEach((id, code) ->
                    rows.add(String.format("%3d - %s", id, code)));
        }

        printPanel("PASILLOS DISPONIBLES", rows);
    }

    public void showShelves(List<Map<String, Object>> shelves) {

        List<String> rows = new ArrayList<>();

        if (shelves == null || shelves.isEmpty()) {
            rows.add("No hay estantes con posiciones disponibles en este pasillo.");
        } else {

            rows.add(String.format("%-6s %-15s %-20s %12s %12s %12s",
                    "ID", "CODIGO", "NOMBRE", "CAPACIDAD", "OCUPADAS", "DISPONIBLES"));

            rows.add("-".repeat(85));

            for (Map<String, Object> shelf : shelves) {
                rows.add(String.format("%-6s %-15s %-20s %12s %12s %12s",
                        shelf.get("id_estante"),
                        shelf.get("codigo"),
                        shelf.get("nombre"),
                        shelf.get("capacidad_posiciones"),
                        shelf.get("posiciones_ocupadas"),
                        shelf.get("posiciones_disponibles")));
            }

            rows.add("-".repeat(85));
            rows.add("Seleccione el ID del estante donde se almacenara el lote.");
        }

        printPanel("ESTANTES DISPONIBLES", rows);
    }

    // ------------------------------------------------------------ listados

    public void showLots(String title, List<Lot> lots, Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        if (lots == null || lots.isEmpty()) {
            rows.add("No se encontraron lotes.");
            printPanel(title, rows);
            return;
        }

        int[] widths = {3, 13, 12, 8, 10, 16, 10};
        String[] headers = {
            "ID", "LOTE", "PRODUCTO", "CANTIDAD",
            "VENCE", "ESTADO", "UBICACION"
        };

        String border = tableBorder(widths);
        rows.add(border);
        rows.add(tableRow(widths, -1, headers));
        rows.add(border);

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
            rows.add(tableRow(widths, -1, values));
            rows.add(border);
        }

        rows.add("Total: " + lots.size() + " lote(s).");
        printPanel(title, rows);
    }

    public void showLotDetail(Lot lot, Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        rows.add("Lote: " + lot.getLotNumber() + " (ID " + lot.getId() + ")");
        rows.add("Producto: " + productName(lot.getProductId(), productNames));
        rows.add("Cantidad inicial: " + plain(lot.getInitialQuantity()));
        rows.add("Cantidad actual: " + plain(lot.getQuantity()));
        rows.add("Fecha de ingreso: "
                + (lot.getEntryDate() == null ? "-" : lot.getEntryDate().format(DATE_TIME)));
        rows.add("Fecha de vencim.: " + lot.getExpirationDate()
                + " (" + lot.daysUntilExpiration() + " dias)");
        rows.add("Estado: " + statusLabel(lot.getStatus()));
        rows.add("Ubicacion: " + lot.getAisle() + " / " + lot.getShelf());

        printPanel("DETALLE DEL LOTE", rows);
    }

    public void showWasteRecords(List<WasteRecord> records,
                                 Map<Integer, String> lotNumbers) {

        List<String> rows = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            rows.add("No hay mermas registradas.");
            printPanel("REGISTRO DE MERMAS", rows);
            return;
        }

        final int dateWidth = 10;
        final int reasonWidth = 18;
        final int maxUserWidth = 10;

        int idWidth = "ID".length();
        int lotWidth = "Lote".length();
        int quantityWidth = "Cantidad".length();
        int userWidth = "Usuario".length();
        int inspectionWidth = "Insp.".length();

        for (WasteRecord record : records) {
            idWidth = Math.max(idWidth, String.valueOf(record.getId()).length());
            lotWidth = Math.max(lotWidth, wasteLot(record, lotNumbers).length());
            quantityWidth = Math.max(quantityWidth, plain(record.getQuantityLost()).length());
            userWidth = Math.max(userWidth, wasteUser(record).length());
            inspectionWidth = Math.max(inspectionWidth, wasteInspection(record).length());
        }

        idWidth = Math.min(idWidth, 6);
        lotWidth = Math.min(lotWidth, 13);
        quantityWidth = Math.min(quantityWidth, 8);
        userWidth = Math.min(userWidth, maxUserWidth);
        inspectionWidth = Math.min(inspectionWidth, 7);

        int[] widths = {
            idWidth, dateWidth, lotWidth, quantityWidth,
            userWidth, inspectionWidth, reasonWidth
        };

        final int quantityColumn = 3;
        String border = tableBorder(widths);

        rows.add(border);
        rows.add(tableRow(widths, quantityColumn, new String[]{
            "ID", "Fecha", "Lote", "Cantidad", "Usuario", "Insp.", "Motivo"
        }));
        rows.add(border);

        for (WasteRecord record : records) {
            String date = record.getRegisteredAt() == null
                    ? "-"
                    : record.getRegisteredAt().toString().replace('T', ' ');

            if (date.length() > dateWidth) {
                date = date.substring(0, dateWidth);
            }

            String reason = record.getReason() == null ? "-" : record.getReason();
            List<String> reasonLines = wrapText(reason, reasonWidth);

            for (int i = 0; i < reasonLines.size(); i++) {
                String[] cells = (i == 0)
                        ? new String[]{
                            String.valueOf(record.getId()),
                            date,
                            wasteLot(record, lotNumbers),
                            plain(record.getQuantityLost()),
                            cut(wasteUser(record), userWidth),
                            wasteInspection(record),
                            reasonLines.get(i)
                        }
                        : new String[]{"", "", "", "", "", "", reasonLines.get(i)};

                rows.add(tableRow(widths, quantityColumn, cells));
            }
            rows.add(border);
        }

        rows.add("Total de mermas: " + records.size());
        printPanel("REGISTRO DE MERMAS", rows);
    }

    private String tableBorder(int[] widths) {

        StringBuilder border = new StringBuilder("+");

        for (int width : widths) {
            border.append("-".repeat(width + 2)).append('+');
        }

        return border.toString();
    }

    private String tableRow(int[] widths, int rightAlignedColumn, String[] cells) {

        StringBuilder row = new StringBuilder("|");

        for (int i = 0; i < widths.length; i++) {

            String text = cells[i] == null ? "" : cells[i];

            if (text.length() > widths[i]) {
                text = text.substring(0, widths[i] - 1) + ".";
            }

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

    // ------------------------------------------------------------ listados de texto y productos

    public void showTextList(String title, List<String> items, String emptyMessage) {

        List<String> rows = new ArrayList<>();

        if (items == null || items.isEmpty()) {
            rows.add(emptyMessage);
        } else {
            for (String item : items) {
                rows.add("- " + item);
            }
        }

        printPanel(title, rows);
    }

    public void showProducts(Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        if (productNames == null || productNames.isEmpty()) {
            rows.add("No hay productos registrados.");
        } else {
            productNames.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> rows.add(
                            String.format("%3d - %s", e.getKey(), e.getValue())));
        }

        printPanel("PRODUCTOS", rows);
    }

    /**
     * Muestra los productos encontrados en una pagina de resultados.
     */
    public void showProductSearchResults(
            Map<Integer, String> products,
            int page,
            boolean hasPrevious,
            boolean hasNext) {

        List<String> rows = new ArrayList<>();

        if (products == null || products.isEmpty()) {
            rows.add("No se encontraron productos con ese nombre.");
            rows.add("El producto debe registrarse primero en Gestion de productos.");
        } else {
            rows.add(String.format("%-10s %s", "ID", "PRODUCTO"));
            rows.add("-".repeat(55));

            products.forEach((id, name) ->
                    rows.add(String.format("%-10d %s", id, name)));

            rows.add("-".repeat(55));
            rows.add("Pagina: " + (page + 1));
            rows.add("Escriba el ID para seleccionar el producto.");

            if (hasPrevious) {
                rows.add("A - Pagina anterior");
            }
            if (hasNext) {
                rows.add("N - Pagina siguiente");
            }
        }

        rows.add("0 - Volver");
        printPanel("PRODUCTOS ENCONTRADOS", rows);
    }

    public void showSuppliers(Map<Integer, String> suppliers) {

        List<String> rows = new ArrayList<>();

        rows.add("Proveedores que suministran este producto:");

        if (suppliers == null || suppliers.isEmpty()) {
            rows.add("No hay proveedores asociados a este producto.");
        } else {
            suppliers.forEach((id, name) ->
                    rows.add(String.format("%3d - %s", id, name)));
        }

        printPanel("PROVEEDORES DEL PRODUCTO", rows);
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