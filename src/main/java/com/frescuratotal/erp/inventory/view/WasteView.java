package com.frescuratotal.erp.inventory.view;

import com.frescuratotal.erp.inventory.model.WasteRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * PROCESO: Muestra en pantalla las mermas registradas y los lotes vencidos
 * pendientes de baja.
 *
 * @author LUISA CAICEDO
 */
public class WasteView {

    private final InventoryConsoleView console;

    public WasteView(InventoryConsoleView console) {
        this.console = Objects.requireNonNull(console);
    }

    public void showWasteRecords(List<WasteRecord> records,
                                 Map<Integer, String> lotNumbers) {

        List<String> rows = new ArrayList<>();

        if (records == null || records.isEmpty()) {
            rows.add("No hay mermas registradas.");
            console.printPanel("REGISTRO DE MERMAS", rows);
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
            quantityWidth = Math.max(quantityWidth,
                    TextFormat.plain(record.getQuantityLost()).length());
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
        String border = TextFormat.tableBorder(widths);

        rows.add(border);
        rows.add(TextFormat.tableRow(widths, quantityColumn, new String[]{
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
            List<String> reasonLines = TextFormat.wrapText(reason, reasonWidth);

            for (int i = 0; i < reasonLines.size(); i++) {
                String[] cells = (i == 0)
                        ? new String[]{
                            String.valueOf(record.getId()),
                            date,
                            wasteLot(record, lotNumbers),
                            TextFormat.plain(record.getQuantityLost()),
                            TextFormat.cut(wasteUser(record), userWidth),
                            wasteInspection(record),
                            reasonLines.get(i)
                        }
                        : new String[]{"", "", "", "", "", "", reasonLines.get(i)};

                rows.add(TextFormat.tableRow(widths, quantityColumn, cells));
            }
            rows.add(border);
        }

        rows.add("Total de mermas: " + records.size());
        console.printPanel("REGISTRO DE MERMAS", rows);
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
}
