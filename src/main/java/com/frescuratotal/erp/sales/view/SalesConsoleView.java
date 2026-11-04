package com.frescuratotal.erp.sales.view;

import com.frescuratotal.erp.common.view.ConsoleScreen;
import com.frescuratotal.erp.common.view.ConsoleBox;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.sales.model.CartItem;
import com.frescuratotal.erp.sales.model.ConfirmedSale;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.CustomerType;
import com.frescuratotal.erp.sales.model.DocumentType;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SalesReportLine;
import com.frescuratotal.erp.sales.model.SalesReportResult;
import com.frescuratotal.erp.sales.model.SellableLot;
import com.frescuratotal.erp.sales.model.SellableProduct;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Muestra las pantallas del modulo de Ventas y Facturacion:
 * menus, clientes, productos, el pedido, su resumen y la lista de ventas.
 *
 * @author LUISA CAICEDO
 */
public class SalesConsoleView {

    // ancho de las tablas en la consola
    private static final int TABLE_WIDTH = 96;

    // formatos de fecha que se muestran
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;   // el mismo Scanner de todo el programa

    // recibe el Scanner del programa (no puede ser null)
    public SalesConsoleView(Scanner scanner) {
        this.scanner = Objects.requireNonNull(scanner, "El Scanner no puede ser null.");
    }

    // ------------------------------------------------------------ pantalla

    // limpia la pantalla
    public void clearConsole() {
        ConsoleScreen.clear();
    }

    // espera que el usuario presione ENTER
    public void pause() {
        ConsoleScreen.pause(scanner);
    }

    // muestra el mensaje y devuelve lo que escribe el usuario
    public String readLine(String prompt) {
        return ConsoleScreen.readLine(scanner, prompt);
    }

    // mensaje normal
    public void showMessage(String message) {
        System.out.println(message);
    }

    // mensaje de error
    public void showError(String message) {
        System.out.println();
        System.out.println("[ERROR] " + message);
    }

    // mensaje de que algo salio bien
    public void showSuccess(String message) {
        System.out.println();
        System.out.println("[EXITO] " + message);
    }

    // ------------------------------------------------------------ menus

    // dibuja un menu numerado con la opcion 0 para volver

    public void showMenu(String title, List<String> options, String backLabel) {
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("VENTAS Y FACTURACION");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.divider();

        for (int i = 0; i < options.size(); i++) {
            ConsoleBox.left("[" + (i + 1) + "]  " + options.get(i));
        }

        ConsoleBox.empty();
        ConsoleBox.left("[0]  " + backLabel);
        ConsoleBox.bottom();
    }

    // cuadro de titulo al empezar una operacion
    public void showTitle(String title) {
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("FRESCURA TOTAL");
        ConsoleBox.centered("VENTAS Y FACTURACION");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.bottom();
        System.out.println();
    }

    // ------------------------------------------------------------ clientes

    // lista de tipos de documento para escoger
    public void showDocumentTypes() {
        System.out.println("Tipos de documento:");
        DocumentType[] types = DocumentType.values();
        for (int i = 0; i < types.length; i++) {
            System.out.printf("  %d. %-4s %-22s (%s)%n", i + 1, types[i].name(),
                    types[i].getDescription(), types[i].getFormatHint());
        }
    }

    // lista de tipos de cliente para escoger
    public void showCustomerTypes() {
        System.out.println("Tipos de cliente:");
        for (CustomerType type : CustomerType.values()) {
            System.out.println("  " + type.getId() + ". " + type.getLabel());
        }
    }

    // tabla de clientes, un renglon por cliente
    public void showCustomers(List<Customer> customers) {
        if (customers == null || customers.isEmpty()) {
            showMessage("No se encontraron clientes.");
            return;
        }

        System.out.printf("%-5s %-34s %-4s %-14s %-10s %s%n",
                "ID", "NOMBRE / RAZON SOCIAL", "TIPO", "DOCUMENTO", "CLIENTE", "TELEFONO");
        line();
        for (Customer customer : customers) {
            System.out.printf("%-5d %-34s %-4s %-14s %-10s %s%n",
                    customer.getId(),
                    cut(customer.getName(), 34),
                    customer.getDocumentType().name(),
                    customer.getDocument(),
                    customer.getCustomerTypeName(),
                    dash(customer.getPhone()));
        }
        line();
        System.out.println("Total: " + customers.size() + " cliente(s).");
    }

    // ficha completa de un cliente
    public void showCustomer(Customer customer) {
        if (customer == null) {
            showMessage("No se encontro el cliente.");
            return;
        }
        field("ID", String.valueOf(customer.getId()));
        field("Nombre", customer.getName());
        field("Documento", customer.getDocumentType().name() + " " + customer.getDocument()
                + " (" + customer.getDocumentType().getDescription() + ")");
        field("Tipo cliente", customer.getCustomerTypeName());
        field("Correo", dash(customer.getEmail()));
        field("Telefono", dash(customer.getPhone()));
        field("Direccion", dash(customer.getAddress()));
        field("Registrado", customer.getRegistrationDate() == null
                ? "-" : DATE_TIME.format(customer.getRegistrationDate()));
    }

    // ------------------------------------------------------------ productos

    // tabla de productos que se pueden vender
    public void showProducts(List<SellableProduct> products) {
        if (products == null || products.isEmpty()) {
            showMessage("No hay productos con lotes disponibles para la venta.");
            return;
        }

        System.out.printf("%-5s %-28s %-11s %12s %-7s %5s %-12s %s%n",
                "ID", "PRODUCTO", "CATEGORIA", "DISPONIBLE", "UNIDAD", "LOTES",
                "VENCE (FEFO)", "PROMO");
        line();
        for (SellableProduct product : products) {
            System.out.printf("%-5d %-28s %-11s %12s %-7s %5d %-12s %s%n",
                    product.productId(),
                    cut(product.name(), 28),
                    cut(product.categoryName(), 11),
                    quantity(product.available()),
                    product.unit(),
                    product.lotCount(),
                    DATE.format(product.nextExpiration()),
                    product.nearExpiryLots() > 0 ? "SI" : "");
        }
        line();
        System.out.println("PROMO = tiene lotes Proximos a Vencer con descuento automatico.");
    }

    // lotes de un producto en el orden en que FEFO los va a usar
    public void showLots(List<SellableLot> lots) {
        if (lots == null || lots.isEmpty()) {
            showMessage("El producto no tiene lotes disponibles para la venta.");
            return;
        }

        System.out.printf("%-6s %-20s %-12s %-17s %12s %14s%n",
                "ORDEN", "LOTE", "VENCE", "ESTADO", "CANTIDAD", "PRECIO");
        line();
        int order = 1;
        for (SellableLot lot : lots) {
            System.out.printf("%-6d %-20s %-12s %-17s %12s %14s%n",
                    order++,
                    lot.getLotNumber(),
                    DATE.format(lot.getExpirationDate()),
                    lot.getStatus() == LotStatus.NEAR_EXPIRY ? "Proximo a vencer" : "Disponible",
                    quantity(lot.getQuantity()) + " " + lot.getUnit(),
                    "$ " + money(lot.getSalePrice()));
        }
        line();
        System.out.println("FEFO: se vende primero el lote que vence primero.");
    }

    // ------------------------------------------------------------ pedido

    // cliente y productos que lleva el pedido hasta ahora
    public void showOrderHeader(Customer customer, List<CartItem> cart) {
        System.out.println("Cliente: " + customer.getName() + "  |  "
                + customer.getDocumentType().name() + " " + customer.getDocument()
                + "  |  " + customer.getCustomerTypeName());
        line();

        if (cart.isEmpty()) {
            System.out.println("El pedido todavia no tiene productos.");
        } else {
            System.out.printf("%-6s %-40s %14s %-8s%n", "ID", "PRODUCTO", "CANTIDAD", "UNIDAD");
            for (CartItem item : cart) {
                System.out.printf("%-6d %-40s %14s %-8s%n", item.getProductId(),
                        cut(item.getProductName(), 40), quantity(item.getQuantity()),
                        item.getUnit());
            }
        }
        line();
        System.out.println("El inventario NO se descuenta hasta confirmar la venta.");
        System.out.println();
    }

    // lineas por lote con descuento, IVA y totales
    public void showSummary(SaleSummary summary) {

        System.out.printf("%-22s %-18s %9s %12s %13s %11s %13s%n",
                "PRODUCTO", "LOTE", "CANT.", "P. UNIT", "DESCUENTO", "IVA", "TOTAL");
        line();

        for (SaleLine line : summary.lines()) {
            System.out.printf("%-22s %-18s %9s %12s %13s %11s %13s%n",
                    cut(line.getProductName(), 22),
                    cut(line.getLotNumber(), 18),
                    quantity(line.getQuantity()),
                    money(line.getUnitPrice()),
                    line.hasDiscount() ? "-" + money(line.getDiscountAmount()) : "0,00",
                    money(line.getTaxAmount()),
                    money(line.getLineTotal()));

            if (line.hasDiscount()) {
                System.out.println("    >> Promocion aplicada: " + line.getPromotionName()
                        + " (" + percent(line.getDiscountRate()) + ")");
            }
        }

        line();
        total("Subtotal", money(summary.subtotal()));
        total("Descuentos", summary.discountTotal().signum() > 0
                ? "-" + money(summary.discountTotal()) : money(summary.discountTotal()));
        total("IVA", money(summary.taxTotal()));
        total("TOTAL A PAGAR", "$ " + money(summary.total()));
    }

    // cuadro final de la venta confirmada y donde quedo el PDF
    public void showConfirmedSale(ConfirmedSale sale) {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("VENTA CONFIRMADA");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.field("Venta", sale.saleNumber());
        ConsoleBox.field("Factura", sale.invoiceNumber());
        ConsoleBox.field("Total", "$ " + money(sale.total()));
        ConsoleBox.bottom();

        if (sale.pdfPath() != null) {
            showSuccess("Factura PDF guardada en: " + sale.pdfPath().toAbsolutePath());
        } else {
            showError("La venta quedo guardada, pero no se pudo crear el PDF: "
                    + sale.pdfError());
            showMessage("Puede generarlo despues en la opcion 'Ver o reimprimir factura'.");
        }
    }

    // ------------------------------------------------------------ lista de ventas

    // tabla de ventas registradas
    public void showSales(List<SaleRecord> sales) {
        if (sales == null || sales.isEmpty()) {
            showMessage("No hay ventas registradas.");
            return;
        }

        System.out.printf("%-14s %-16s %-26s %15s %-15s %s%n",
                "VENTA", "FECHA", "CLIENTE", "TOTAL", "ESTADO", "FACTURA");
        line();
        for (SaleRecord sale : sales) {
            System.out.printf("%-14s %-16s %-26s %15s %-15s %s%n",
                    sale.saleNumber(),
                    DATE_TIME.format(sale.saleDate()),
                    cut(sale.customerName(), 26),
                    money(sale.total()),
                    cut(sale.statusName(), 15),
                    sale.invoiceNumber() == null ? "Sin factura" : sale.invoiceNumber());
        }
        line();
    }

    // ------------------------------------------------------------ reporte en CSV

    // resultado del reporte: donde quedo, que se leyo del archivo y los mejores clientes
    public void showReportResult(SalesReportResult result) {
        System.out.println();
        ConsoleBox.top();
        ConsoleBox.empty();
        ConsoleBox.centered("REPORTE GUARDADO");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.field("Archivo", result.file().getFileName().toString());
        ConsoleBox.field("Ventas", result.salesIncluded() + " (sin canceladas)");
        ConsoleBox.field("Escritas", result.linesWritten() + " lineas");
        ConsoleBox.field("Leidas", result.linesRead() + " lineas");
        ConsoleBox.bottom();

        showSuccess("Archivo guardado en: " + result.file().toAbsolutePath());

        // lo que se leyo de vuelta del archivo, para comprobar que quedo bien
        System.out.println();
        showMessage("Primeras lineas leidas del archivo:");
        line();
        result.preview().forEach(System.out::println);
        line();

        // los clientes que mas compraron
        System.out.println();
        showMessage("Los 5 clientes que mas han comprado:");
        System.out.printf("%-4s %-40s %8s %20s%n", "#", "CLIENTE", "VENTAS", "TOTAL");
        line();
        int position = 1;
        for (SalesReportLine customer : result.topCustomers()) {
            System.out.printf("%-4s %-40s %8d %20s%n", position++, cut(customer.group(), 40),
                    customer.sales(), "$ " + money(customer.total()));
        }
        line();
    }

    // ------------------------------------------------------------ formatos

    // plata en formato colombiano: 1.234.567,00
    public static String money(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.00", symbols).format(value);
    }

    // cantidad sin ceros de sobra: 2 o 2,5
    public static String quantity(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", symbols).format(value);
    }

    // porcentaje: 0.50 -> 50 %
    private static String percent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + " %";
    }

    // renglon de totales alineado a la derecha
    private void total(String label, String value) {
        System.out.printf("%" + (TABLE_WIDTH - 20) + "s %19s%n", label + ":", value);
    }

    // renglon "Dato: valor"
    private void field(String label, String value) {
        System.out.printf("%-14s %s%n", label + ":", value);
    }

    // linea separadora
    private void line() {
        System.out.println("-".repeat(TABLE_WIDTH));
    }

    // corta textos largos para que la tabla no se desarme
    private String cut(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max - 3) + "...";
    }

    // si el dato esta vacio muestra un guion
    private String dash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
