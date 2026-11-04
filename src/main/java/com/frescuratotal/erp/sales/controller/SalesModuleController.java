package com.frescuratotal.erp.sales.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.sales.dao.SalesDAO;
import com.frescuratotal.erp.sales.model.CartItem;
import com.frescuratotal.erp.sales.model.ConfirmedSale;
import com.frescuratotal.erp.sales.model.Customer;
import com.frescuratotal.erp.sales.model.CustomerType;
import com.frescuratotal.erp.sales.model.InvoiceData;
import com.frescuratotal.erp.sales.model.SaleRecord;
import com.frescuratotal.erp.sales.model.SaleSummary;
import com.frescuratotal.erp.sales.model.SellableProduct;
import com.frescuratotal.erp.sales.service.CustomerService;
import com.frescuratotal.erp.sales.service.InvoiceService;
import com.frescuratotal.erp.sales.service.SalesReportService;
import com.frescuratotal.erp.sales.service.SalesService;
import com.frescuratotal.erp.sales.view.SalesConsoleView;
import com.frescuratotal.erp.users.model.User;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Maneja los menus de Ventas y Facturacion: lee lo que escoge la
 * persona, llama a los servicios y muestra los resultados. Las reglas del
 * negocio estan en los servicios, no aqui.
 *
 * @author LUISA CAICEDO
 */
public class SalesModuleController {

    // cuantas ventas se muestran en la lista
    private static final int RECENT_SALES = 30;

    // una accion de un menu: pide datos, consulta y muestra resultados
    @FunctionalInterface
    private interface Action {
        void run() throws SQLException;
    }

    // opcion de un menu: si tiene titulo de panel es una operacion; si no, es otro submenu
    private record MenuItem(String label, String panelTitle, Action action) {

        // opcion que hace algo y muestra su resultado
        static MenuItem operation(String label, String panelTitle, Action action) {
            return new MenuItem(label, panelTitle, action);
        }

        // opcion que abre otro menu
        static MenuItem submenu(String label, Action action) {
            return new MenuItem(label, null, action);
        }
    }

    private final CustomerService customerService;   // reglas de clientes
    private final SalesService salesService;         // reglas de ventas
    private final InvoiceService invoiceService;     // facturas
    private final SalesDAO salesDAO;                 // lista de ventas
    private final SalesReportService reportService;  // reporte en CSV
    private final SalesConsoleView view;             // pantallas
    private final SalesInput input;                  // lectura de datos
    private final User user;                         // quien inicio sesion

    // uso normal: crea los servicios y la vista del modulo
    public SalesModuleController(Scanner scanner, User user) {
        this(new CustomerService(), new SalesService(), new InvoiceService(), new SalesDAO(),
                new SalesReportService(), new SalesConsoleView(scanner), user);
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public SalesModuleController(CustomerService customerService, SalesService salesService,
            InvoiceService invoiceService, SalesDAO salesDAO, SalesReportService reportService,
            SalesConsoleView view, User user) {
        this.customerService = Objects.requireNonNull(customerService);
        this.salesService = Objects.requireNonNull(salesService);
        this.invoiceService = Objects.requireNonNull(invoiceService);
        this.salesDAO = Objects.requireNonNull(salesDAO);
        this.reportService = Objects.requireNonNull(reportService);
        this.view = Objects.requireNonNull(view);
        this.input = new SalesInput(view);
        this.user = user;
    }

    // ------------------------------------------------------------ ciclo del modulo

    // entra al modulo (solo administrador o vendedor)

    public void start() {
        if (user == null || (!user.isAdmin() && !user.isSeller())) {
            view.clearConsole();
            view.showError("No tiene permisos para acceder a este modulo.");
            view.pause();
            return;
        }

        try {
            runMenu("MENU DE VENTAS", "Volver al menu principal", List.of(
                    MenuItem.submenu("Gestion de clientes", this::customersMenu),
                    MenuItem.submenu("Nueva venta", this::newSale),
                    MenuItem.operation("Consultar productos disponibles (FEFO)",
                            "PRODUCTOS DISPONIBLES", this::showProducts),
                    MenuItem.operation("Consultar ventas registradas",
                            "VENTAS REGISTRADAS", this::showSales),
                    MenuItem.operation("Ver o reimprimir factura (PDF)",
                            "REIMPRIMIR FACTURA", this::reprintInvoice),
                    MenuItem.operation("Enviar ventas a despacho (En Preparacion)",
                            "ENVIAR A DESPACHO", this::sendToDispatch),
                    MenuItem.operation("Exportar reporte de ventas (CSV)",
                            "REPORTE DE VENTAS", this::exportReport)));

        } catch (NoSuchElementException e) {
            // se cerro la entrada: se sale del modulo
        }
    }

    // dibuja un menu, lee la opcion y ejecuta lo que se escogio
    private void runMenu(String title, String backLabel, List<MenuItem> items) {
        List<String> labels = new ArrayList<>();
        for (MenuItem item : items) {
            labels.add(item.label());
        }

        boolean running = true;
        while (running) {
            view.clearConsole();
            view.showMenu(title, labels, backLabel);

            int option = input.readMenuOption();

            if (option == 0) {
                running = false;
            } else if (option < 1 || option > items.size()) {
                view.showError("Opcion no valida.");
                view.pause();
            } else {
                run(items.get(option - 1));
            }
        }
    }

    // ejecuta una opcion: si es submenu lo abre, si no hace la operacion
    private void run(MenuItem item) {
        if (item.panelTitle() == null) {
            try {
                item.action().run();
            } catch (SQLException e) {
                view.showError("Error de base de datos: " + e.getMessage());
                view.pause();
            }
            return;
        }
        execute(item.panelTitle(), item.action());
    }

    // operacion completa: titulo, datos, resultado y pausa
    private void execute(String panelTitle, Action action) {
        view.clearConsole();
        view.showTitle(panelTitle);

        try {
            action.run();
        } catch (OperationCancelledException e) {
            view.showMessage("Operacion cancelada. Regresando al menu anterior.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            view.showError(e.getMessage());
        } catch (SQLException e) {
            view.showError("Error de base de datos: " + e.getMessage());
        }

        view.pause();
    }

    // ------------------------------------------------------------ clientes

    // submenu de clientes
    private void customersMenu() {
        runMenu("GESTION DE CLIENTES", "Volver al menu de ventas", List.of(
                MenuItem.operation("Registrar cliente", "REGISTRAR CLIENTE",
                        () -> registerCustomer(null)),
                MenuItem.operation("Listar clientes", "CLIENTES REGISTRADOS",
                        () -> view.showCustomers(customerService.findAll())),
                MenuItem.operation("Buscar cliente por documento", "BUSCAR POR DOCUMENTO",
                        this::searchByDocument),
                MenuItem.operation("Buscar cliente por nombre", "BUSCAR POR NOMBRE",
                        this::searchByName)));
    }

    // pide todos los datos y guarda el cliente. Si documentNumber ya viene
    // lleno (desde la venta) no lo vuelve a pedir
    private Customer registerCustomer(String documentNumber) throws SQLException {
        input.showReturnHint();

        Customer customer = new Customer();
        customer.setName(input.readRequiredText("Nombre completo o razon social"));
        customer.setDocumentType(input.readDocumentType());
        customer.setDocument(documentNumber != null
                ? documentNumber
                : input.readRequiredText("Numero de documento"));
        CustomerType type = input.readCustomerType();
        customer.setCustomerTypeId(type.getId());
        customer.setCustomerTypeName(type.getLabel());
        customer.setEmail(input.readOptionalText("Correo electronico"));
        customer.setPhone(input.readOptionalText("Telefono"));
        customer.setAddress(input.readRequiredText("Direccion"));

        System.out.println();
        view.showCustomer(customer);
        System.out.println();

        if (!input.confirm("Confirma el registro del cliente?")) {
            view.showMessage("Registro cancelado.");
            return null;
        }

        int id = customerService.registerCustomer(customer);
        view.showSuccess("Cliente registrado correctamente. ID: " + id);
        return customerService.findByDocument(customer.getDocument());
    }

    // busca un cliente por documento y muestra su ficha
    private void searchByDocument() throws SQLException {
        input.showReturnHint();
        String document = input.readRequiredText("Numero de documento");
        System.out.println();
        view.showCustomer(customerService.findByDocument(document));
    }

    // busca clientes por una parte del nombre
    private void searchByName() throws SQLException {
        input.showReturnHint();
        String name = input.readRequiredText("Nombre o parte del nombre");
        System.out.println();
        view.showCustomers(customerService.findByName(name));
    }

    // ------------------------------------------------------------ productos y ventas

    // muestra los productos que se pueden vender y, si quiere, los lotes de uno
    private void showProducts() throws SQLException {
        List<SellableProduct> products = salesService.findSellableProducts();
        view.showProducts(products);

        if (products.isEmpty() || !input.confirm("\nDesea ver los lotes de un producto?")) {
            return;
        }
        int productId = input.readPositiveInt("ID del producto");
        System.out.println();
        view.showLots(salesService.findSellableLots(productId));
    }

    // muestra las ultimas ventas
    private void showSales() throws SQLException {
        view.showMessage("Ultimas " + RECENT_SALES + " ventas:");
        view.showSales(salesDAO.findRecentSales(RECENT_SALES));
    }

    // vuelve a crear el PDF de una factura que ya existe
    private void reprintInvoice() throws SQLException {
        input.showReturnHint();
        String number = input.readRequiredText("Numero de factura (FAC-...) o de venta (VEN-...)");

        InvoiceData invoice = invoiceService.findInvoice(number);
        if (invoice == null) {
            view.showError("No existe una factura con ese numero.");
            return;
        }

        try {
            Path pdf = invoiceService.createPdf(invoice);
            view.showSuccess("Factura " + invoice.invoiceNumber() + " guardada en: "
                    + pdf.toAbsolutePath());
        } catch (java.io.IOException e) {
            view.showError("No se pudo crear el PDF: " + e.getMessage());
        }
    }

    // guarda el reporte de ventas en un archivo CSV y muestra lo que se leyo de vuelta
    private void exportReport() throws SQLException {
        view.showMessage("Armando el reporte con todas las ventas...");
        try {
            view.showReportResult(reportService.exportSalesReport());
        } catch (IOException e) {
            view.showError("No se pudo guardar el archivo del reporte: " + e.getMessage());
        }
    }

    // manda ventas Registradas a despacho para que logistica las vea en su panel
    private void sendToDispatch() throws SQLException {
        List<SaleRecord> registered = salesService.findRegisteredSales();
        view.showMessage("Ventas Registradas que todavia no van a despacho:");
        view.showSales(registered);
        if (registered.isEmpty()) {
            return;
        }

        input.showReturnHint();
        String text = input.readRequiredText("Numeros de venta separados por coma (ej. VEN-2026-0054)");

        int sent = 0;
        for (String number : text.split(",")) {
            if (number.isBlank()) {
                continue;
            }
            try {
                salesService.sendToPreparation(number);
                view.showSuccess("Venta " + number.trim().toUpperCase() + " enviada a despacho.");
                sent++;
            } catch (IllegalArgumentException | IllegalStateException e) {
                view.showError(e.getMessage());
            }
        }
        view.showMessage("");
        view.showMessage(sent + " venta(s) quedaron En Preparacion y ya aparecen en el panel de despachos.");
    }

    // ------------------------------------------------------------ nueva venta

    // empieza una venta: primero se escoge el cliente y luego se arma el pedido
    private void newSale() {
        view.clearConsole();
        view.showTitle("NUEVA VENTA - SELECCIONAR CLIENTE");

        Customer customer;
        try {
            customer = selectCustomer();
        } catch (OperationCancelledException e) {
            view.showMessage("Venta cancelada. No se modifico el inventario.");
            view.pause();
            return;
        } catch (IllegalArgumentException | IllegalStateException e) {
            view.showError(e.getMessage());
            view.pause();
            return;
        } catch (SQLException e) {
            view.showError("Error de base de datos: " + e.getMessage());
            view.pause();
            return;
        }

        if (customer == null) {
            view.pause();
            return;
        }

        orderLoop(customer);
    }

    // pide el documento del cliente; si no existe ofrece registrarlo ahi mismo
    private Customer selectCustomer() throws SQLException {
        input.showReturnHint();
        String document = input.readRequiredText("Documento del cliente");

        Customer customer = customerService.findByDocument(document);
        if (customer != null) {
            System.out.println();
            view.showCustomer(customer);
            System.out.println();
            if (input.confirm("Es este el cliente de la venta?")) {
                return customer;
            }
            view.showMessage("Venta cancelada.");
            return null;
        }

        view.showMessage("No existe un cliente con el documento " + document + ".");
        if (!input.confirm("Desea registrarlo ahora?")) {
            view.showMessage("Venta cancelada.");
            return null;
        }
        System.out.println();
        return registerCustomer(document);
    }

    // el pedido se arma en memoria; el inventario solo cambia al confirmar
    private void orderLoop(Customer customer) {
        List<CartItem> cart = new ArrayList<>();
        List<String> options = List.of(
                "Agregar producto",
                "Quitar producto",
                "Ver resumen (lotes FEFO, descuentos e IVA)",
                "Confirmar venta y generar factura");

        while (true) {
            view.clearConsole();
            view.showTitle("NUEVA VENTA");
            view.showOrderHeader(customer, cart);
            view.showMenu("PEDIDO EN CONSTRUCCION", options, "Cancelar venta");

            int option = input.readMenuOption();

            try {
                switch (option) {
                    case 0 -> {
                        if (cart.isEmpty() || input.confirm(
                                "Cancelar la venta? No se descontara inventario")) {
                            view.showMessage("Venta cancelada. No se modifico el inventario.");
                            view.pause();
                            return;
                        }
                        continue;
                    }
                    case 1 -> addProduct(cart);
                    case 2 -> removeProduct(cart);
                    case 3 -> {
                        System.out.println();
                        view.showSummary(salesService.previewSale(cart));
                    }
                    case 4 -> {
                        if (confirmSale(customer, cart)) {
                            view.pause();
                            return;
                        }
                    }
                    default -> view.showError("Opcion no valida.");
                }
            } catch (OperationCancelledException e) {
                view.showMessage("Operacion cancelada. Regresando al pedido.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                view.showError(e.getMessage());
            } catch (SQLException e) {
                view.showError("Error de base de datos: " + e.getMessage());
            }

            view.pause();
        }
    }

    // muestra los productos, pide cual y cuanto, y lo agrega al pedido
    private void addProduct(List<CartItem> cart) throws SQLException {
        System.out.println();
        view.showProducts(salesService.findSellableProducts());
        System.out.println();

        int productId = input.readPositiveInt("ID del producto");
        BigDecimal quantity = input.readQuantity("Cantidad");

        CartItem item = salesService.addToCart(cart, productId, quantity);
        view.showSuccess("Agregado: " + item.getProductName() + ". Cantidad en el pedido: "
                + SalesConsoleView.quantity(item.getQuantity()) + " " + item.getUnit());
    }

    // quita un producto del pedido
    private void removeProduct(List<CartItem> cart) {
        if (cart.isEmpty()) {
            view.showMessage("El pedido no tiene productos.");
            return;
        }
        int productId = input.readPositiveInt("ID del producto a quitar");
        if (salesService.removeFromCart(cart, productId)) {
            view.showSuccess("Producto quitado del pedido.");
        } else {
            view.showError("Ese producto no esta en el pedido.");
        }
    }

    // muestra el resumen, pide confirmacion y guarda la venta.
    // Devuelve true si la venta quedo guardada
    private boolean confirmSale(Customer customer, List<CartItem> cart) throws SQLException {
        SaleSummary summary = salesService.previewSale(cart);

        System.out.println();
        view.showSummary(summary);
        System.out.println();

        if (!input.confirm("Confirma la venta? Se descontara el inventario y se generara la factura")) {
            view.showMessage("La venta no se confirmo. Puede seguir editando el pedido.");
            return false;
        }

        ConfirmedSale confirmed = salesService.confirmSale(customer, cart, summary, user);
        view.showConfirmedSale(confirmed);
        return true;
    }
}
