package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.sales.dao.SalesDAO;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SalesReportLine;
import com.frescuratotal.erp.sales.model.SalesReportResult;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * PROCESO: Arma el reporte de ventas y lo guarda en un archivo CSV que se
 * puede abrir en Excel. Con streams agrupa las ventas por cliente, por
 * vendedor y por estado. Despues de guardar el archivo lo vuelve a leer
 * para comprobar que quedo bien escrito.
 *
 * @author LUISA CAICEDO
 */
public class SalesReportService {

    private static final Logger LOG = AppLogger.get(SalesReportService.class);

    // carpeta donde quedan los reportes
    private static final Path DEFAULT_FOLDER = Path.of("reportes");

    // Excel en espanol separa las columnas con punto y coma
    private static final String SEPARATOR = ";";

    // marca al inicio del archivo para que Excel muestre bien las tildes
    private static final String UTF8_BOM = "﻿";

    // nombre del estado de las ventas canceladas (tabla estados_venta)
    static final String CANCELLED = "Cancelada";

    private final SalesDAO salesDAO;   // de donde salen las ventas
    private final Path folder;         // carpeta de los reportes
    private final Clock clock;         // reloj para la fecha del nombre del archivo

    // uso normal: lee de la base y guarda en reportes/
    public SalesReportService() {
        this(new SalesDAO(), DEFAULT_FOLDER, Clock.systemDefaultZone());
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public SalesReportService(SalesDAO salesDAO, Path folder, Clock clock) {
        this.salesDAO = Objects.requireNonNull(salesDAO);
        this.folder = Objects.requireNonNull(folder);
        this.clock = Objects.requireNonNull(clock);
    }

    // ------------------------------------------------------------ exportar

    // trae las ventas, arma el CSV, lo guarda y lo vuelve a leer para comprobar
    public SalesReportResult exportSalesReport() throws SQLException, IOException {

        List<SaleRecord> sales = salesDAO.findAllSales();
        if (sales.isEmpty()) {
            throw new IllegalStateException("No hay ventas para el reporte.");
        }

        LocalDate today = LocalDate.now(clock);
        List<String> lines = buildCsvLines(sales, today);

        // 1. escribe el archivo (si ya existe uno de hoy, lo reemplaza)
        Files.createDirectories(folder);
        Path file = folder.resolve("reporte_ventas_" + today + ".csv");
        Files.write(file, lines, StandardCharsets.UTF_8);

        // 2. lo vuelve a leer para comprobar que quedo completo
        List<String> readBack = readReport(file);
        if (readBack.size() != lines.size()) {
            throw new IllegalStateException("El archivo quedo incompleto: se escribieron "
                    + lines.size() + " lineas y se leyeron " + readBack.size() + ".");
        }

        List<String> preview = readBack.stream()
                .limit(8)
                .map(line -> line.replace(UTF8_BOM, ""))
                .toList();

        List<SalesReportLine> top = totalsByCustomer(sales).stream().limit(5).toList();

        LOG.info("Reporte de ventas exportado: " + file.toAbsolutePath()
                + " (" + lines.size() + " lineas)");

        return new SalesReportResult(file, validSales(sales).size(), lines.size(), readBack.size(),
                preview, top);
    }

    // lee un reporte guardado, linea por linea
    public List<String> readReport(Path file) throws IOException {
        if (file == null || !Files.exists(file)) {
            throw new IllegalArgumentException("No existe el archivo del reporte.");
        }
        return Files.readAllLines(file, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------ resumenes con streams

    // solo las ventas que cuentan para la plata (las canceladas no)
    public List<SaleRecord> validSales(List<SaleRecord> sales) {
        return sales.stream()
                .filter(sale -> !CANCELLED.equalsIgnoreCase(sale.statusName()))
                .toList();
    }

    // cuanto compro cada cliente, del que mas compro al que menos
    public List<SalesReportLine> totalsByCustomer(List<SaleRecord> sales) {
        return groupAndSum(validSales(sales), SaleRecord::customerName);
    }

    // cuanto vendio cada vendedor, del que mas vendio al que menos
    public List<SalesReportLine> totalsBySeller(List<SaleRecord> sales) {
        return groupAndSum(validSales(sales), sale -> sale.seller() == null ? "Sin vendedor" : sale.seller());
    }

    // cuantas ventas hay en cada estado (aqui si cuentan las canceladas)
    public Map<String, Long> countByStatus(List<SaleRecord> sales) {
        return sales.stream()
                .collect(Collectors.groupingBy(SaleRecord::statusName, TreeMap::new,
                        Collectors.counting()));
    }

    // suma de todas las ventas validas
    public BigDecimal grandTotal(List<SaleRecord> sales) {
        return validSales(sales).stream()
                .map(SaleRecord::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // agrupa las ventas con la regla que le pasen y suma cada grupo
    private List<SalesReportLine> groupAndSum(List<SaleRecord> sales,
            Function<SaleRecord, String> groupBy) {

        Map<String, List<SaleRecord>> groups = sales.stream()
                .collect(Collectors.groupingBy(groupBy));

        return groups.entrySet().stream()
                .map(entry -> new SalesReportLine(
                        entry.getKey(),
                        entry.getValue().size(),
                        entry.getValue().stream()
                                .map(SaleRecord::total)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .sorted(Comparator.comparing(SalesReportLine::total).reversed()
                        .thenComparing(SalesReportLine::group))
                .toList();
    }

    // ------------------------------------------------------------ armar el CSV

    // todas las lineas del archivo: detalle de ventas y despues los resumenes
    public List<String> buildCsvLines(List<SaleRecord> sales, LocalDate date) {

        List<String> lines = new ArrayList<>();

        lines.add(UTF8_BOM + row("REPORTE DE VENTAS - FRESCURA TOTAL", "Generado el " + date));
        lines.add("");

        // detalle: una linea por venta
        lines.add(row("Venta", "Fecha", "Cliente", "Vendedor", "Estado", "Factura", "Total"));
        sales.stream()
                .map(sale -> row(
                        sale.saleNumber(),
                        sale.saleDate().toLocalDate().toString(),
                        sale.customerName(),
                        sale.seller(),
                        sale.statusName(),
                        sale.invoiceNumber() == null ? "Sin factura" : sale.invoiceNumber(),
                        number(sale.total())))
                .forEach(lines::add);

        // resumen por cliente
        lines.add("");
        lines.add(row("VENTAS POR CLIENTE (sin canceladas)"));
        lines.add(row("Cliente", "Ventas", "Total"));
        totalsByCustomer(sales).stream()
                .map(line -> row(line.group(), String.valueOf(line.sales()), number(line.total())))
                .forEach(lines::add);

        // resumen por vendedor
        lines.add("");
        lines.add(row("VENTAS POR VENDEDOR (sin canceladas)"));
        lines.add(row("Vendedor", "Ventas", "Total"));
        totalsBySeller(sales).stream()
                .map(line -> row(line.group(), String.valueOf(line.sales()), number(line.total())))
                .forEach(lines::add);

        // resumen por estado
        lines.add("");
        lines.add(row("VENTAS POR ESTADO"));
        lines.add(row("Estado", "Cantidad"));
        countByStatus(sales).forEach((status, count) -> lines.add(row(status, String.valueOf(count))));

        // total general
        lines.add("");
        lines.add(row("TOTAL VENDIDO (sin canceladas)", number(grandTotal(sales))));

        return lines;
    }

    // une las columnas con punto y coma
    private String row(String... values) {
        return Arrays.stream(values)
                .map(this::csv)
                .collect(Collectors.joining(SEPARATOR));
    }

    // si el texto tiene ; o comillas lo encierra en comillas, como pide el formato CSV
    String csv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(SEPARATOR) || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    // numero con coma decimal, como lo lee Excel en espanol: 1234,50
    private String number(BigDecimal value) {
        return value == null ? "" : value.setScale(2, RoundingMode.HALF_UP)
                .toPlainString().replace('.', ',');
    }
}
