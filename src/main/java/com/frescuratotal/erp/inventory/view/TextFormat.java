package com.frescuratotal.erp.inventory.view;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Funciones de texto para la consola: partir textos largos,
 * armar bordes y filas de tablas, y recortar valores.
 * Son funciones puras (no imprimen ni guardan estado).
 *
 * @author LUISA CAICEDO
 */
final class TextFormat {

    private TextFormat() {
    }

    /**
     * Divide textos largos sin salirse del ancho disponible.
     */
    static List<String> wrapText(String text, int width) {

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

    static String tableBorder(int[] widths) {

        StringBuilder border = new StringBuilder("+");

        for (int width : widths) {
            border.append("-".repeat(width + 2)).append('+');
        }

        return border.toString();
    }

    static String tableRow(int[] widths, int rightAlignedColumn, String[] cells) {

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

    static String plain(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }

    static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }
}