package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * PROCESO: Muestra en pantalla la informacion de los lotes y los
 * resultados de trazabilidad.
 *
 * @author LUISA CAICEDO
 */
public class LotView {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final InventoryConsoleView console;

    public LotView(InventoryConsoleView console) {
        this.console = Objects.requireNonNull(console);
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

        console.printPanel("OPCIONES DE CONSULTA", rows);

        return console.readInt("Seleccione una opcion");
    }

    public void showLots(String title, List<Lot> lots, Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        if (lots == null || lots.isEmpty()) {
            rows.add("No se encontraron lotes.");
            console.printPanel(title, rows);
            return;
        }

        int[] widths = {3, 13, 12, 8, 10, 16, 10};
        String[] headers = {
            "ID", "LOTE", "PRODUCTO", "CANTIDAD",
            "VENCE", "ESTADO", "UBICACION"
        };

        String border = TextFormat.tableBorder(widths);
        rows.add(border);
        rows.add(TextFormat.tableRow(widths, -1, headers));
        rows.add(border);

        for (Lot lot : lots) {
            String[] values = {
                String.valueOf(lot.getId()),
                lot.getLotNumber(),
                productName(lot.getProductId(), productNames),
                TextFormat.plain(lot.getQuantity()),
                String.valueOf(lot.getExpirationDate()),
                statusLabel(lot.getStatus()),
                lot.getAisle() + " / " + lot.getShelf()
            };
            rows.add(TextFormat.tableRow(widths, -1, values));
            rows.add(border);
        }

        rows.add("Total: " + lots.size() + " lote(s).");
        console.printPanel(title, rows);
    }

    public void showLotDetail(Lot lot, Map<Integer, String> productNames) {

        List<String> rows = new ArrayList<>();

        rows.add("Lote: " + lot.getLotNumber() + " (ID " + lot.getId() + ")");
        rows.add("Producto: " + productName(lot.getProductId(), productNames));
        rows.add("Cantidad inicial: " + TextFormat.plain(lot.getInitialQuantity()));
        rows.add("Cantidad actual: " + TextFormat.plain(lot.getQuantity()));
        rows.add("Fecha de ingreso: "
                + (lot.getEntryDate() == null ? "-" : lot.getEntryDate().format(DATE_TIME)));
        rows.add("Fecha de vencim.: " + lot.getExpirationDate()
                + " (" + lot.daysUntilExpiration() + " dias)");
        rows.add("Estado: " + statusLabel(lot.getStatus()));
        rows.add("Ubicacion: " + lot.getAisle() + " / " + lot.getShelf());

        console.printPanel("DETALLE DEL LOTE", rows);
    }

    public void showTextList(String title, List<String> items, String emptyMessage) {

        List<String> rows = new ArrayList<>();

        if (items == null || items.isEmpty()) {
            rows.add(emptyMessage);
        } else {
            for (String item : items) {
                rows.add("- " + item);
            }
        }

        console.printPanel(title, rows);
    }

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
}
