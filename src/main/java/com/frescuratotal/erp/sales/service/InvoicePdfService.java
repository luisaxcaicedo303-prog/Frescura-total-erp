package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.sales.model.CompanyInfo;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.InvoiceData;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.awt.Color;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/**
 * PROCESO: Dibuja la factura en PDF (con la libreria Apache PDFBox) y le
 * pone el codigo QR (con la libreria ZXing). Si la venta tiene muchos
 * productos agrega mas paginas solita. Los PDF quedan en la carpeta facturas/.
 *
 * @author LUISA CAICEDO
 */
public class InvoicePdfService {

    // diario del programa (logs/erp.log)
    private static final Logger LOG = AppLogger.get(InvoicePdfService.class);

    // leyenda obligatoria: deja claro que es una simulacion y no una factura real
    public static final String LEGEND =
            "REPRESENTACIÓN GRÁFICA DE FACTURA – SIMULACIÓN ACADÉMICA. "
            + "NO VALIDADA NI TRANSMITIDA A LA DIAN";

    // carpeta donde se guardan los PDF
    private static final Path DEFAULT_FOLDER = Path.of("facturas");

    // ---- medidas de la hoja (tamano carta, en puntos) ----
    private static final PDRectangle PAGE_SIZE = PDRectangle.LETTER;
    private static final float MARGIN = 40;                  // margen de la hoja
    private static final float LEFT = MARGIN;
    private static final float RIGHT = PAGE_SIZE.getWidth() - MARGIN;
    private static final float WIDTH = RIGHT - LEFT;
    private static final float TOP = PAGE_SIZE.getHeight() - MARGIN;
    private static final float FOOTER_LIMIT = 68;            // hasta donde se puede escribir antes del pie
    private static final float ROW_HEIGHT = 24;              // alto de cada fila de la tabla
    private static final float TABLE_HEADER_HEIGHT = 18;     // alto del encabezado de la tabla
    private static final float CLOSING_BLOCK_HEIGHT = 250;   // espacio de totales, CUFE y QR

    // ---- columnas de la tabla: titulo, ancho y si van alineadas a la derecha ----
    private static final String[] COLUMN_LABELS =
            {"#", "Producto", "Lote", "Cant.", "Und.", "P. unitario", "Descuento", "IVA", "Total"};
    private static final float[] COLUMN_WIDTHS = {16, 118, 84, 40, 30, 60, 56, 56, 72};
    private static final boolean[] COLUMN_RIGHT =
            {false, false, false, true, false, true, true, true, true};

    // ---- letras y colores ----
    private static final PDFont REGULAR = PDType1Font.HELVETICA;
    private static final PDFont BOLD = PDType1Font.HELVETICA_BOLD;
    private static final PDFont MONO = PDType1Font.COURIER;
    private static final Color BRAND = new Color(31, 111, 67);
    private static final Color BRAND_LIGHT = new Color(232, 243, 236);
    private static final Color TEXT = new Color(33, 37, 41);
    private static final Color MUTED = new Color(108, 117, 125);
    private static final Color GRID = new Color(206, 212, 218);
    private static final Color WARNING = new Color(176, 42, 55);
    private static final Color WARNING_LIGHT = new Color(253, 236, 238);

    // formato de fecha y hora que se muestra: 2026-11-03 16:30
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Path folder;   // carpeta donde se guarda el PDF

    // uso normal: guarda en la carpeta facturas/
    public InvoicePdfService() {
        this(DEFAULT_FOLDER);
    }

    // se puede escoger otra carpeta (por ejemplo para pruebas)
    public InvoicePdfService(Path folder) {
        this.folder = folder;
    }

    // HACE EL PDF Y DEVUELVE DONDE QUEDO GUARDADO
    public Path generate(InvoiceData invoice) throws IOException {

        Files.createDirectories(folder);
        Path file = uniqueFile(invoice.invoiceNumber());

        // primero reparte las lineas en paginas
        List<List<SaleLine>> pages = paginate(invoice.lines());

        try (PDDocument document = new PDDocument()) {

            for (int i = 0; i < pages.size(); i++) {
                PDPage page = new PDPage(PAGE_SIZE);
                document.addPage(page);

                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    Canvas canvas = new Canvas(content);
                    boolean first = i == 0;
                    boolean last = i == pages.size() - 1;

                    // la primera pagina lleva el encabezado completo, las otras uno corto
                    float y = first ? drawFullHeader(canvas, invoice) : drawShortHeader(canvas, invoice);

                    if (!pages.get(i).isEmpty()) {
                        y = drawTable(canvas, pages.get(i), firstRowNumber(pages, i), y);
                    }
                    // los totales, el CUFE y el QR van en la ultima pagina
                    if (last) {
                        drawClosingBlock(canvas, invoice, y - 14);
                    }
                    drawFooter(canvas, invoice.company(), i + 1, pages.size());
                }
            }

            // datos internos del archivo PDF
            document.getDocumentInformation().setTitle("Factura " + invoice.invoiceNumber());
            document.getDocumentInformation().setAuthor(invoice.company().name());
            document.getDocumentInformation().setSubject(LEGEND);
            document.save(file.toFile());
        }

        LOG.info("PDF de factura generado: " + file.toAbsolutePath());
        return file;
    }

    // ================================================================ paginas

    // reparte las lineas en paginas. En la ultima tambien deben caber los
    // totales, el CUFE y el QR; si no caben, se agrega una pagina mas para eso
    private List<List<SaleLine>> paginate(List<SaleLine> lines) {

        List<List<SaleLine>> pages = new ArrayList<>();
        List<SaleLine> current = new ArrayList<>();
        float y = firstPageTableTop() - TABLE_HEADER_HEIGHT;

        for (SaleLine line : lines) {
            if (y - ROW_HEIGHT < FOOTER_LIMIT) {
                pages.add(current);
                current = new ArrayList<>();
                y = otherPageTableTop() - TABLE_HEADER_HEIGHT;
            }
            current.add(line);
            y -= ROW_HEIGHT;
        }
        pages.add(current);

        if (y - 14 - CLOSING_BLOCK_HEIGHT < FOOTER_LIMIT) {
            pages.add(new ArrayList<>());
        }
        return pages;
    }

    // numero de la primera fila de una pagina (sigue la cuenta de las anteriores)
    private int firstRowNumber(List<List<SaleLine>> pages, int pageIndex) {
        int number = 1;
        for (int i = 0; i < pageIndex; i++) {
            number += pages.get(i).size();
        }
        return number;
    }

    // altura donde empieza la tabla en la pagina 1 (misma cuenta de drawFullHeader)
    private float firstPageTableTop() {
        return TOP - 92 - 30 - 98;
    }

    // altura donde empieza la tabla en las demas paginas
    private float otherPageTableTop() {
        return TOP - 46;
    }

    // ================================================================ encabezado

    // encabezado de la pagina 1: empresa, cuadro de la factura, leyenda y cliente
    private float drawFullHeader(Canvas c, InvoiceData invoice) throws IOException {

        CompanyInfo company = invoice.company();

        // datos de la empresa (a la izquierda)
        c.text(company.name(), LEFT, TOP - 16, BOLD, 17, BRAND);
        c.text("NIT " + company.nit(), LEFT, TOP - 32, BOLD, 9.5f, TEXT);
        c.text(joinNonBlank(", ", company.address(), company.city()), LEFT, TOP - 45, REGULAR, 8.5f, TEXT);
        c.text(joinNonBlank("   ", phoneLabel(company.phone()), company.email()),
                LEFT, TOP - 57, REGULAR, 8.5f, TEXT);
        c.text("Bodega de alimentos - Distribución mayorista y minorista",
                LEFT, TOP - 69, REGULAR, 8, MUTED);

        // cuadro con el numero de factura (a la derecha)
        float boxWidth = 196;
        float boxX = RIGHT - boxWidth;
        float boxTop = TOP + 2;
        c.fillRect(boxX, boxTop - 80, boxWidth, 80, BRAND_LIGHT);
        c.fillRect(boxX, boxTop - 20, boxWidth, 20, BRAND);
        c.textCentered("FACTURA DE VENTA", boxX, boxWidth, boxTop - 14, BOLD, 10, Color.WHITE);
        c.textCentered("No. " + invoice.invoiceNumber(), boxX, boxWidth, boxTop - 36, BOLD, 13, TEXT);
        c.text("Emisión: " + DATE_TIME.format(invoice.issuedAt()), boxX + 10, boxTop - 52, REGULAR, 8.5f, TEXT);
        c.text("Venta: " + invoice.saleNumber(), boxX + 10, boxTop - 63, REGULAR, 8.5f, TEXT);
        c.textFit("Vendedor: " + nullToDash(invoice.seller()), boxX + 10, boxTop - 74,
                boxWidth - 20, REGULAR, 8.5f, TEXT);

        c.line(LEFT, TOP - 84, RIGHT, TOP - 84, BRAND, 1.5f);

        // leyenda de simulacion en rojo
        float legendTop = TOP - 92;
        c.fillRect(LEFT, legendTop - 22, WIDTH, 22, WARNING_LIGHT);
        c.strokeRect(LEFT, legendTop - 22, WIDTH, 22, WARNING, 0.8f);
        c.textFitCentered(LEGEND, LEFT + 6, WIDTH - 12, legendTop - 14.5f, BOLD, 8.5f, WARNING);

        // cuadro del cliente
        float customerTop = legendTop - 30;
        drawCustomer(c, invoice.customer(), customerTop);

        return customerTop - 98;
    }

    // cuadro con los datos del cliente en dos columnas
    private void drawCustomer(Canvas c, Customer customer, float top) throws IOException {

        float height = 86;
        c.strokeRect(LEFT, top - height, WIDTH, height, GRID, 0.8f);
        c.fillRect(LEFT, top - 16, WIDTH, 16, BRAND_LIGHT);
        c.text("DATOS DEL CLIENTE (ADQUIRIENTE)", LEFT + 8, top - 11.5f, BOLD, 8.5f, BRAND);

        float col1 = LEFT + 8;
        float col2 = LEFT + WIDTH / 2 + 8;
        float colWidth = WIDTH / 2 - 16;

        labelValue(c, "Nombre / Razón social", customer.getName(), col1, top - 33, colWidth);
        labelValue(c, "Documento",
                customer.getDocumentType().name() + " " + customer.getDocument()
                + "  (" + customer.getDocumentType().getDescription() + ")",
                col2, top - 33, colWidth);
        labelValue(c, "Dirección", nullToDash(customer.getAddress()), col1, top - 55, colWidth);
        labelValue(c, "Tipo de cliente", nullToDash(customer.getCustomerTypeName()),
                col2, top - 55, colWidth);
        labelValue(c, "Correo", nullToDash(customer.getEmail()), col1, top - 77, colWidth);
        labelValue(c, "Teléfono", nullToDash(customer.getPhone()), col2, top - 77, colWidth);
    }

    // escribe un titulito gris y debajo el dato
    private void labelValue(Canvas c, String label, String value, float x, float y, float width)
            throws IOException {
        c.text(label.toUpperCase(), x, y + 9, BOLD, 6.5f, MUTED);
        c.textFit(value, x, y, width, REGULAR, 9, TEXT);
    }

    // encabezado corto de las paginas 2 en adelante
    private float drawShortHeader(Canvas c, InvoiceData invoice) throws IOException {
        c.text(invoice.company().name(), LEFT, TOP - 12, BOLD, 12, BRAND);
        c.textRight("Factura " + invoice.invoiceNumber() + " (continuación)", RIGHT, TOP - 12,
                BOLD, 10, TEXT);
        c.textFitCentered(LEGEND, LEFT, WIDTH, TOP - 28, BOLD, 7, WARNING);
        c.line(LEFT, TOP - 36, RIGHT, TOP - 36, BRAND, 1.2f);
        return otherPageTableTop();
    }

    // ================================================================ tabla

    // dibuja la tabla de productos y devuelve donde termino
    private float drawTable(Canvas c, List<SaleLine> lines, int firstNumber, float top)
            throws IOException {

        // fila de titulos en verde
        c.fillRect(LEFT, top - TABLE_HEADER_HEIGHT, WIDTH, TABLE_HEADER_HEIGHT, BRAND);
        float x = LEFT;
        for (int i = 0; i < COLUMN_LABELS.length; i++) {
            cell(c, COLUMN_LABELS[i], x, COLUMN_WIDTHS[i], top - 12.5f, COLUMN_RIGHT[i],
                    BOLD, 7.5f, Color.WHITE);
            x += COLUMN_WIDTHS[i];
        }

        float y = top - TABLE_HEADER_HEIGHT;
        int number = firstNumber;

        for (SaleLine line : lines) {
            // filas pares con fondo gris clarito para leer mejor
            if (number % 2 == 0) {
                c.fillRect(LEFT, y - ROW_HEIGHT, WIDTH, ROW_HEIGHT, new Color(248, 249, 250));
            }

            float main = y - 10;        // renglon principal
            float detail = y - 19.5f;   // renglon pequeno de abajo
            String[] values = {
                String.valueOf(number),
                line.getProductName(),
                line.getLotNumber(),
                quantity(line.getQuantity()),
                line.getUnit(),
                money(line.getUnitPrice()),
                line.hasDiscount() ? "-" + money(line.getDiscountAmount()) : "0,00",
                money(line.getTaxAmount()),
                money(line.getLineTotal())
            };

            x = LEFT;
            for (int i = 0; i < values.length; i++) {
                PDFont font = i == values.length - 1 ? BOLD : REGULAR;
                cell(c, values[i], x, COLUMN_WIDTHS[i], main, COLUMN_RIGHT[i], font, 8, TEXT);
                x += COLUMN_WIDTHS[i];
            }

            // renglon pequeno: promocion, porcentajes y valor bruto
            float productX = LEFT + COLUMN_WIDTHS[0];
            if (line.hasDiscount()) {
                cell(c, line.getPromotionName() == null
                        ? "Descuento promocional automático"
                        : "Promoción: " + line.getPromotionName(), productX,
                        COLUMN_WIDTHS[1] + COLUMN_WIDTHS[2], detail, false, REGULAR, 6.5f, BRAND);
            }
            float discountX = columnX(6);
            cell(c, percent(line.getDiscountRate()), discountX, COLUMN_WIDTHS[6], detail, true,
                    REGULAR, 6.5f, MUTED);
            cell(c, percent(line.getTaxRate()), columnX(7), COLUMN_WIDTHS[7], detail, true,
                    REGULAR, 6.5f, MUTED);
            cell(c, "Bruto " + money(line.getSubtotal()), columnX(8), COLUMN_WIDTHS[8], detail,
                    true, REGULAR, 6.5f, MUTED);

            c.line(LEFT, y - ROW_HEIGHT, RIGHT, y - ROW_HEIGHT, GRID, 0.5f);
            y -= ROW_HEIGHT;
            number++;
        }

        return y;
    }

    // posicion horizontal donde empieza una columna
    private float columnX(int column) {
        float x = LEFT;
        for (int i = 0; i < column; i++) {
            x += COLUMN_WIDTHS[i];
        }
        return x;
    }

    // escribe el texto de una celda, a la izquierda o a la derecha
    private void cell(Canvas c, String text, float x, float width, float y, boolean right,
            PDFont font, float size, Color color) throws IOException {
        float padding = 3;
        if (right) {
            c.textFitRight(text, x + width - padding, y, width - 2 * padding, font, size, color);
        } else {
            c.textFit(text, x + padding, y, width - 2 * padding, font, size, color);
        }
    }

    // ================================================================ totales, CUFE y QR

    // parte final: desglose de IVA, totales, CUFE y QR
    private void drawClosingBlock(Canvas c, InvoiceData invoice, float top) throws IOException {

        // --- desglose del IVA por tarifa (a la izquierda)
        float leftWidth = 250;
        c.text("DESGLOSE DE IMPUESTOS (IVA)", LEFT, top - 8, BOLD, 8, BRAND);
        float y = top - 22;
        c.text("Tarifa", LEFT, y, BOLD, 7.5f, MUTED);
        c.textRight("Base gravable", LEFT + 150, y, BOLD, 7.5f, MUTED);
        c.textRight("IVA", LEFT + leftWidth, y, BOLD, 7.5f, MUTED);
        c.line(LEFT, y - 4, LEFT + leftWidth, y - 4, GRID, 0.5f);

        for (Map.Entry<BigDecimal, BigDecimal[]> entry : taxBreakdown(invoice.lines()).entrySet()) {
            y -= 13;
            c.text(percent(entry.getKey()), LEFT, y, REGULAR, 8, TEXT);
            c.textRight(money(entry.getValue()[0]), LEFT + 150, y, REGULAR, 8, TEXT);
            c.textRight(money(entry.getValue()[1]), LEFT + leftWidth, y, REGULAR, 8, TEXT);
        }

        // --- totales (a la derecha)
        float boxWidth = 220;
        float boxX = RIGHT - boxWidth;
        float ty = top - 8;
        BigDecimal taxable = invoice.subtotal().subtract(invoice.discountTotal());

        ty = totalRow(c, "Subtotal (bruto)", "$ " + money(invoice.subtotal()), boxX, boxWidth, ty, TEXT);
        ty = totalRow(c, "Descuentos", "- $ " + money(invoice.discountTotal()), boxX, boxWidth, ty,
                invoice.discountTotal().signum() > 0 ? BRAND : TEXT);
        ty = totalRow(c, "Base gravable", "$ " + money(taxable), boxX, boxWidth, ty, TEXT);
        ty = totalRow(c, "Total IVA", "$ " + money(invoice.taxTotal()), boxX, boxWidth, ty, TEXT);

        // total a pagar resaltado en verde
        c.fillRect(boxX, ty - 22, boxWidth, 24, BRAND);
        c.text("TOTAL A PAGAR", boxX + 8, ty - 13, BOLD, 10, Color.WHITE);
        c.textRight("$ " + money(invoice.total()), boxX + boxWidth - 8, ty - 13, BOLD, 12, Color.WHITE);
        c.text("Valores en pesos colombianos (COP)", boxX, ty - 34, REGULAR, 7, MUTED);

        // --- CUFE y QR
        float qrSize = 104;
        float cufeTop = top - 132;
        c.line(LEFT, cufeTop + 8, RIGHT, cufeTop + 8, GRID, 0.6f);

        c.text("CUFE (SIMULADO)", LEFT, cufeTop - 6, BOLD, 8, BRAND);
        String cufe = invoice.cufe();
        // el CUFE es largo, se parte en dos renglones
        int half = (cufe.length() + 1) / 2;
        c.text(cufe.substring(0, half), LEFT, cufeTop - 20, MONO, 8, TEXT);
        c.text(cufe.substring(half), LEFT, cufeTop - 30, MONO, 8, TEXT);

        // notas aclaratorias
        float noteY = cufeTop - 48;
        String[] notes = {
            "El CUFE y el código QR son simulados con fines académicos (SHA-384 de los datos",
            "de la factura). No corresponden a una factura electrónica validada por la DIAN.",
            "Productos de lotes próximos a vencer con descuento automático según la promoción vigente.",
            "Trazabilidad: cada línea indica el lote de inventario del que salió la mercancía."
        };
        for (String note : notes) {
            c.textFit(note, LEFT, noteY, WIDTH - qrSize - 30, REGULAR, 7.5f, MUTED);
            noteY -= 10;
        }

        float qrX = RIGHT - qrSize;
        float qrY = cufeTop - qrSize - 2;
        drawQr(c, invoice.qrContent(), qrX, qrY, qrSize);
        c.textCentered("Escanee para ver los datos", qrX, qrSize, qrY - 9, REGULAR, 6.5f, MUTED);
    }

    // una fila de los totales: titulo a la izquierda y valor a la derecha
    private float totalRow(Canvas c, String label, String value, float x, float width, float y,
            Color valueColor) throws IOException {
        c.text(label, x + 8, y - 4, REGULAR, 8.5f, TEXT);
        c.textRight(value, x + width - 8, y - 4, REGULAR, 8.5f, valueColor);
        c.line(x, y - 9, x + width, y - 9, GRID, 0.4f);
        return y - 16;
    }

    // agrupa por tarifa de IVA: tarifa -> {base gravable, IVA}
    private Map<BigDecimal, BigDecimal[]> taxBreakdown(List<SaleLine> lines) {
        Map<BigDecimal, BigDecimal[]> breakdown = new TreeMap<>();
        for (SaleLine line : lines) {
            BigDecimal rate = line.getTaxRate().setScale(2, RoundingMode.HALF_UP);
            BigDecimal[] values = breakdown.computeIfAbsent(rate,
                    key -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            values[0] = values[0].add(line.getSubtotal().subtract(line.getDiscountAmount()));
            values[1] = values[1].add(line.getTaxAmount());
        }
        return breakdown;
    }

    // dibuja el QR con cuadritos negros: se ve nitido con cualquier zoom
    private void drawQr(Canvas c, String content, float x, float y, float size) throws IOException {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 0);

            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints);

            int quietZone = 2;   // borde blanco alrededor para que el celular lo lea
            int modules = matrix.getWidth() + 2 * quietZone;
            float module = size / modules;

            c.fillRect(x, y, size, size, Color.WHITE);
            for (int row = 0; row < matrix.getHeight(); row++) {
                for (int col = 0; col < matrix.getWidth(); col++) {
                    if (matrix.get(col, row)) {
                        c.queueRect(x + (col + quietZone) * module,
                                y + size - (row + quietZone + 1) * module, module, module);
                    }
                }
            }
            c.fillQueued(Color.BLACK);

        } catch (WriterException e) {
            throw new IOException("No se pudo crear el codigo QR", e);
        }
    }

    // ================================================================ pie de pagina

    // pie de pagina: empresa, numero de pagina y aviso de simulacion
    private void drawFooter(Canvas c, CompanyInfo company, int page, int pages) throws IOException {
        float y = 46;
        c.line(LEFT, y + 10, RIGHT, y + 10, GRID, 0.6f);
        c.textFit(company.name() + "  -  NIT " + company.nit()
                + "  -  Documento generado por el ERP Frescura Total",
                LEFT, y, WIDTH - 80, REGULAR, 7, MUTED);
        c.textRight("Página " + page + " de " + pages, RIGHT, y, BOLD, 7.5f, TEXT);
        c.textFitCentered("Simulación académica - sin validez fiscal - no transmitida a la DIAN",
                LEFT, WIDTH, y - 12, REGULAR, 6.5f, WARNING);
    }

    // ================================================================ ayudas

    // nombre del archivo: FAC-2026-0051.pdf; si ya existe (reimpresion)
    // le agrega _copia_ y la hora para no borrar el anterior
    private Path uniqueFile(String invoiceNumber) {
        String safeName = invoiceNumber.replaceAll("[^A-Za-z0-9-]", "_");
        Path file = folder.resolve(safeName + ".pdf");
        if (!Files.exists(file)) {
            return file;
        }
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
        Path copy = folder.resolve(safeName + "_copia_" + stamp + ".pdf");
        int extra = 2;
        while (Files.exists(copy)) {
            copy = folder.resolve(safeName + "_copia_" + stamp + "_" + extra++ + ".pdf");
        }
        return copy;
    }

    // plata en formato colombiano: 1.234.567,00
    static String money(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        return format.format(value == null ? BigDecimal.ZERO : value);
    }

    // cantidad sin ceros de sobra: 2 o 2,5
    static String quantity(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", symbols).format(value);
    }

    // porcentaje: 0.19 -> 19 %
    static String percent(BigDecimal rate) {
        if (rate == null) {
            return "0 %";
        }
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + " %";
    }

    // si el dato esta vacio muestra un guion
    private static String nullToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    // le pone "Tel." al telefono si hay
    private static String phoneLabel(String phone) {
        return phone == null || phone.isBlank() ? null : "Tel. " + phone;
    }

    // une los textos que no esten vacios
    private static String joinNonBlank(String separator, String... values) {
        List<String> parts = new ArrayList<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                parts.add(value);
            }
        }
        return String.join(separator, parts);
    }

    /**
     * Ayudante para dibujar en la pagina. Mide los textos para que nada se
     * salga de su espacio y cambia por ? las letras que la fuente del PDF
     * no sabe escribir.
     */
    private static final class Canvas {

        private final PDPageContentStream content;   // donde se dibuja
        private boolean queued;                      // hay cuadritos pendientes por pintar

        Canvas(PDPageContentStream content) {
            this.content = content;
        }

        // escribe un texto en una posicion
        void text(String text, float x, float y, PDFont font, float size, Color color)
                throws IOException {
            String safe = printable(text, font);
            if (safe.isEmpty()) {
                return;
            }
            content.beginText();
            content.setFont(font, size);
            content.setNonStrokingColor(color);
            content.newLineAtOffset(x, y);
            content.showText(safe);
            content.endText();
        }

        // escribe un texto pegado a la derecha
        void textRight(String text, float right, float y, PDFont font, float size, Color color)
                throws IOException {
            text(text, right - width(text, font, size), y, font, size, color);
        }

        // escribe un texto centrado
        void textCentered(String text, float x, float width, float y, PDFont font, float size,
                Color color) throws IOException {
            text(text, x + (width - width(text, font, size)) / 2, y, font, size, color);
        }

        // achica un poquito la letra y, si aun no cabe, corta el texto con "..."
        void textFit(String text, float x, float y, float maxWidth, PDFont font, float size,
                Color color) throws IOException {
            Fitted fitted = fit(text, maxWidth, font, size);
            text(fitted.text(), x, y, font, fitted.size(), color);
        }

        // igual que textFit pero pegado a la derecha
        void textFitRight(String text, float right, float y, float maxWidth, PDFont font,
                float size, Color color) throws IOException {
            Fitted fitted = fit(text, maxWidth, font, size);
            textRight(fitted.text(), right, y, font, fitted.size(), color);
        }

        // igual que textFit pero centrado
        void textFitCentered(String text, float x, float width, float y, PDFont font, float size,
                Color color) throws IOException {
            Fitted fitted = fit(text, width, font, size);
            textCentered(fitted.text(), x, width, y, font, fitted.size(), color);
        }

        // rectangulo relleno de un color
        void fillRect(float x, float y, float w, float h, Color color) throws IOException {
            content.setNonStrokingColor(color);
            content.addRect(x, y, w, h);
            content.fill();
        }

        // agrega un cuadrito para pintarlo despues junto con los demas (el QR)
        void queueRect(float x, float y, float w, float h) throws IOException {
            content.addRect(x, y, w, h);
            queued = true;
        }

        // pinta de una vez todos los cuadritos pendientes
        void fillQueued(Color color) throws IOException {
            if (queued) {
                content.setNonStrokingColor(color);
                content.fill();
                queued = false;
            }
        }

        // borde de un rectangulo
        void strokeRect(float x, float y, float w, float h, Color color, float lineWidth)
                throws IOException {
            content.setStrokingColor(color);
            content.setLineWidth(lineWidth);
            content.addRect(x, y, w, h);
            content.stroke();
        }

        // linea recta
        void line(float x1, float y1, float x2, float y2, Color color, float lineWidth)
                throws IOException {
            content.setStrokingColor(color);
            content.setLineWidth(lineWidth);
            content.moveTo(x1, y1);
            content.lineTo(x2, y2);
            content.stroke();
        }

        // texto ya ajustado y el tamano de letra que quedo
        private record Fitted(String text, float size) {
        }

        // calcula como debe quedar un texto para que quepa en el ancho
        private Fitted fit(String text, float maxWidth, PDFont font, float size)
                throws IOException {
            String value = printable(text, font);
            float minSize = Math.max(5.5f, size - 1.5f);
            float current = size;
            while (current > minSize && width(value, font, current) > maxWidth) {
                current -= 0.25f;
            }
            if (width(value, font, current) <= maxWidth) {
                return new Fitted(value, current);
            }
            String cut = value;
            while (!cut.isEmpty() && width(cut + "...", font, current) > maxWidth) {
                cut = cut.substring(0, cut.length() - 1);
            }
            return new Fitted(cut.isEmpty() ? "" : cut.stripTrailing() + "...", current);
        }

        // ancho que ocupa un texto con esa letra y tamano
        private float width(String text, PDFont font, float size) throws IOException {
            return font.getStringWidth(printable(text, font)) / 1000f * size;
        }

        // las fuentes normales del PDF solo conocen ciertas letras (las tildes si);
        // las que no conoce se cambian por ?
        private static String printable(String text, PDFont font) {
            if (text == null) {
                return "";
            }
            StringBuilder builder = new StringBuilder(text.length());
            text.codePoints().forEach(codePoint -> {
                String character = new String(Character.toChars(codePoint));
                if (Character.isWhitespace(codePoint)) {
                    builder.append(' ');
                    return;
                }
                try {
                    font.encode(character);
                    builder.append(character);
                } catch (IOException | IllegalArgumentException e) {
                    builder.append('?');
                }
            });
            return builder.toString();
        }
    }
}
