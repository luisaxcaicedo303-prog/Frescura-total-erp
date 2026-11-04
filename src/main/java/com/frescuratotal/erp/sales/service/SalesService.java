package com.frescuratotal.erp.sales.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.sales.dao.InvoiceDAO;
import com.frescuratotal.erp.sales.dao.PromotionDAO;
import com.frescuratotal.erp.sales.dao.SalesDAO;
import com.frescuratotal.erp.sales.model.CartItem;
import com.frescuratotal.erp.sales.model.CompanyInfo;
import com.frescuratotal.erp.sales.model.ConfirmedSale;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.Promotion;
import com.frescuratotal.erp.sales.model.SaleLine;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SaleStatus;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SellableLot;
import com.frescuratotal.erp.sales.model.SellableProduct;
import com.frescuratotal.erp.users.model.User;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PROCESO: Reglas de la venta.
 * - Mientras se arma el pedido solo se mira el inventario; no se aparta nada.
 * - Al confirmar, todo pasa en UNA sola operacion de base de datos: se
 *   bloquean los lotes, se revisa otra vez que haya cantidad, se aplica
 *   FEFO y promociones, se guarda la venta, sus lineas (una por lote), se
 *   descuenta el inventario y se guarda la factura. Si algo falla, se
 *   deshace todo (rollback) y no queda nada a medias.
 * - El PDF de la factura se hace solo cuando la venta ya quedo guardada.
 *
 * @author LUISA CAICEDO
 */
public class SalesService {

    // diario del programa (logs/erp.log)
    private static final Logger LOG = AppLogger.get(SalesService.class);

    // lo que se vende por unidad no se puede vender partido
    private static final String WHOLE_UNIT = "unidad";

    // la cantidad acepta maximo 2 decimales, como la columna de la tabla
    private static final int QUANTITY_MAX_DECIMALS = 2;

    private final SalesDAO salesDAO;
    private final PromotionDAO promotionDAO;
    private final InvoiceDAO invoiceDAO;
    private final LotDAO lotDAO;                 // se reutiliza el del modulo de inventario
    private final InvoiceService invoiceService;
    private final FefoAllocator fefoAllocator;
    private final SaleCalculator calculator;
    private final Clock clock;                   // reloj (en pruebas se puede fijar un dia)

    // uso normal: crea todo lo que necesita
    public SalesService() {
        this(new SalesDAO(), new PromotionDAO(), new InvoiceDAO(), new LotDAO(),
                new InvoiceService(), Clock.systemDefaultZone());
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public SalesService(SalesDAO salesDAO, PromotionDAO promotionDAO, InvoiceDAO invoiceDAO,
            LotDAO lotDAO, InvoiceService invoiceService, Clock clock) {
        this.salesDAO = Objects.requireNonNull(salesDAO);
        this.promotionDAO = Objects.requireNonNull(promotionDAO);
        this.invoiceDAO = Objects.requireNonNull(invoiceDAO);
        this.lotDAO = Objects.requireNonNull(lotDAO);
        this.invoiceService = Objects.requireNonNull(invoiceService);
        this.clock = Objects.requireNonNull(clock);
        this.fefoAllocator = new FefoAllocator();
        this.calculator = new SaleCalculator();
    }

    // ------------------------------------------------------------ catalogo

    // productos que tienen algo para vender hoy
    public List<SellableProduct> findSellableProducts() throws SQLException {
        return salesDAO.findSellableProducts(today());
    }

    // lotes de un producto en el orden en que se van a vender
    public List<SellableLot> findSellableLots(int productId) throws SQLException {
        return salesDAO.findSellableLots(productId, today());
    }

    // ------------------------------------------------------------ pedido

    // agrega un producto al pedido despues de revisar la cantidad y que alcance.
    // OJO: aqui NO se descuenta el inventario, eso pasa solo al confirmar.
    public CartItem addToCart(List<CartItem> cart, int productId, BigDecimal quantity)
            throws SQLException {

        Objects.requireNonNull(cart);

        List<SellableLot> lots = salesDAO.findSellableLots(productId, today());
        if (lots.isEmpty()) {
            throw new IllegalStateException(
                    "El producto no tiene lotes disponibles para la venta.");
        }

        SellableLot first = lots.get(0);
        validateQuantity(quantity, first.getUnit());

        // si el producto ya estaba en el pedido se suma a lo que ya habia
        CartItem existing = findInCart(cart, productId);
        BigDecimal alreadyInCart = existing == null ? BigDecimal.ZERO : existing.getQuantity();

        // revisa con FEFO que alcance para todo (lo que ya habia + lo nuevo)
        fefoAllocator.allocate(lots, alreadyInCart.add(quantity), today());

        if (existing != null) {
            existing.addQuantity(quantity);
            return existing;
        }

        CartItem item = new CartItem(productId, first.getProductName(), first.getUnit(), quantity);
        cart.add(item);
        return item;
    }

    // quita un producto del pedido; devuelve false si no estaba
    public boolean removeFromCart(List<CartItem> cart, int productId) {
        return cart.removeIf(item -> item.getProductId() == productId);
    }

    // arma el resumen (lineas por lote con FEFO y totales) para que el vendedor lo revise
    public SaleSummary previewSale(List<CartItem> cart) throws SQLException {
        requireItems(cart);
        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return buildSummary(connection, cart, today());
        }
    }

    // ------------------------------------------------------------ confirmar

    /**
     * Guarda la venta en una sola operacion y despues hace el PDF de la factura.
     *
     * @param reviewed el resumen que vio el vendedor; si mientras tanto
     *                 cambiaron los precios o el inventario, la venta no se guarda
     */
    public ConfirmedSale confirmSale(Customer customer, List<CartItem> cart,
            SaleSummary reviewed, User seller) throws SQLException {

        if (customer == null || customer.getId() <= 0) {
            throw new IllegalArgumentException("Debe seleccionar un cliente registrado.");
        }
        if (seller == null) {
            throw new IllegalArgumentException("No hay un vendedor en la sesion.");
        }
        requireItems(cart);

        LocalDateTime now = LocalDateTime.now(clock).withNano(0);
        ConfirmedSale confirmed = saveSaleInTransaction(customer, cart, reviewed, seller, now);

        // la venta ya quedo guardada: si el PDF falla la venta NO se deshace,
        // y la factura se puede volver a imprimir desde el menu
        try {
            Path pdf = invoiceService.createPdf(
                    invoiceService.findInvoice(confirmed.invoiceNumber()));
            return confirmed.withPdf(pdf, null);

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "No se pudo generar el PDF de la factura "
                    + confirmed.invoiceNumber(), e);
            return confirmed.withPdf(null, e.getMessage());
        }
    }

    // todo el guardado de la venta dentro de una transaccion (todo o nada)
    private ConfirmedSale saveSaleInTransaction(Customer customer, List<CartItem> cart,
            SaleSummary reviewed, User seller, LocalDateTime now) throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {

            // READ COMMITTED: despues de bloquear, cada lectura ve los datos mas nuevos
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                // 1. bloquea los lotes (siempre en el mismo orden para que dos
                //    ventas no se queden esperandose la una a la otra)
                for (int productId : sortedProductIds(cart)) {
                    salesDAO.lockLotsOfProduct(connection, productId);
                }

                // 2. vuelve a hacer FEFO, promociones e IVA con los datos ya bloqueados
                SaleSummary summary = buildSummary(connection, cart, now.toLocalDate());

                // si el total cambio desde que el vendedor lo reviso, no se guarda
                if (reviewed != null && summary.total().compareTo(reviewed.total()) != 0) {
                    throw new IllegalStateException("El inventario o los precios cambiaron "
                            + "mientras se armaba el pedido. Revise el resumen y confirme de nuevo.");
                }

                CompanyInfo company = invoiceDAO.findCompany(connection);
                if (company == null) {
                    throw new IllegalStateException(
                            "No hay informacion de la empresa registrada para facturar.");
                }

                // 3. guarda la venta y sus lineas
                String saleNumber = salesDAO.nextSaleNumber(connection, now.getYear());
                int saleId = salesDAO.insertSale(connection, saleNumber, customer.getId(),
                        now, summary, SaleStatus.REGISTERED, seller.getName());

                for (SaleLine line : summary.lines()) {
                    salesDAO.insertSaleLine(connection, saleId, line);

                    // 4. descuenta el inventario (la consulta vuelve a revisar estado,
                    //    cantidad y fecha; si no puede, se deshace todo)
                    if (!lotDAO.decreaseQuantity(connection, line.getLotId(), line.getQuantity())) {
                        throw new IllegalStateException("No se pudo descontar el lote "
                                + line.getLotNumber() + ". La venta no se guardo.");
                    }
                }

                // 5. guarda la factura con el CUFE y el QR simulados
                String invoiceNumber = invoiceDAO.nextInvoiceNumber(connection, now.getYear());
                String cufe = invoiceService.buildCufe(invoiceNumber, now, summary,
                        company.nit(), customer.getDocument());
                String qr = invoiceService.buildQrContent(invoiceNumber, now,
                        company.nit(), customer.getDocument(), summary.total(), cufe);

                invoiceDAO.insert(connection, saleId, invoiceNumber, cufe, qr, now, summary);

                // todo salio bien: se guarda de verdad
                connection.commit();

                LOG.info("Venta confirmada " + saleNumber + " / " + invoiceNumber
                        + " por " + seller.getName() + ", total " + summary.total()
                        + ", lineas " + summary.lines().size());

                return new ConfirmedSale(saleId, saleNumber, invoiceNumber,
                        summary.total(), null, null);

            } catch (SQLException | RuntimeException e) {
                // algo fallo: se deshace todo lo que se alcanzo a hacer
                rollback(connection);
                LOG.log(Level.WARNING, "Venta cancelada con rollback: " + e.getMessage(), e);
                throw e;
            }
        }
    }

    // para cada producto del pedido: FEFO + mejor promocion + IVA
    private SaleSummary buildSummary(Connection connection, List<CartItem> cart,
            LocalDate today) throws SQLException {

        List<Promotion> promotions = promotionDAO.findActive(connection, today);
        List<SaleLine> lines = new ArrayList<>();

        for (CartItem item : cart) {
            List<SellableLot> lots = salesDAO.findSellableLots(
                    connection, item.getProductId(), today);

            List<FefoAllocator.Allocation> allocations;
            try {
                allocations = fefoAllocator.allocate(lots, item.getQuantity(), today);
            } catch (IllegalStateException e) {
                // le pone el nombre del producto al mensaje para que se entienda
                throw new IllegalStateException(item.getProductName() + ": " + e.getMessage(), e);
            }

            // una linea por cada lote usado
            for (FefoAllocator.Allocation allocation : allocations) {
                Promotion promotion = calculator.bestPromotion(allocation.lot(), promotions);
                lines.add(calculator.buildLine(allocation.lot(), allocation.quantity(), promotion));
            }
        }

        return calculator.summarize(lines);
    }

    // ------------------------------------------------------------ despacho

    // ventas Registradas que todavia no se han mandado a despacho
    public List<SaleRecord> findRegisteredSales() throws SQLException {
        return salesDAO.findSalesByStatus(SaleStatus.REGISTERED);
    }

    // manda una venta Registrada a despacho: queda En Preparacion y
    // aparece en el panel de despachos del modulo de logistica
    public void sendToPreparation(String saleNumber) throws SQLException {
        if (saleNumber == null || saleNumber.isBlank()) {
            throw new IllegalArgumentException("Debe escribir el numero de la venta.");
        }
        String number = saleNumber.trim().toUpperCase();
        if (!salesDAO.updateStatusByNumber(number, SaleStatus.REGISTERED, SaleStatus.IN_PREPARATION)) {
            throw new IllegalStateException("La venta " + number
                    + " no existe o no esta Registrada (solo las ventas Registradas se mandan a despacho).");
        }
        LOG.info("Venta " + number + " enviada a despacho (En Preparacion)");
    }

    // ------------------------------------------------------------ ayudas

    // revisa que la cantidad sea mayor que cero, con maximo 2 decimales,
    // y entera si el producto se vende por unidad
    void validateQuantity(BigDecimal quantity, String unit) {

        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }
        if (quantity.stripTrailingZeros().scale() > QUANTITY_MAX_DECIMALS) {
            throw new IllegalArgumentException("La cantidad admite maximo 2 decimales.");
        }
        if (WHOLE_UNIT.equalsIgnoreCase(unit)
                && quantity.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException(
                    "Este producto se vende por unidad: escriba una cantidad entera.");
        }
    }

    // ids de los productos del pedido, sin repetir y de menor a mayor
    private List<Integer> sortedProductIds(List<CartItem> cart) {
        return cart.stream()
                .map(CartItem::getProductId)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    // busca si el producto ya esta en el pedido
    private CartItem findInCart(List<CartItem> cart, int productId) {
        for (CartItem item : cart) {
            if (item.getProductId() == productId) {
                return item;
            }
        }
        return null;
    }

    // el pedido no puede estar vacio
    private void requireItems(List<CartItem> cart) {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("El pedido no tiene productos.");
        }
    }

    // deshace la transaccion; si eso tambien falla lo anota en el diario
    private void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo hacer rollback de la venta", e);
        }
    }

    // fecha de hoy segun el reloj
    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
