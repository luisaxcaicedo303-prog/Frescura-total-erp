package com.frescuratotal.erp.suppliers.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.suppliers.model.Supplier;
import com.frescuratotal.erp.suppliers.model.SupplierProduct;
import com.frescuratotal.erp.suppliers.view.SupplierCatalogView;
import com.frescuratotal.erp.suppliers.view.SupplierConsoleView;
import com.frescuratotal.erp.suppliers.view.SupplierHistoryView;
import com.frescuratotal.erp.suppliers.view.SupplierPerformanceView;
import com.frescuratotal.erp.users.model.User;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Controla el menu del modulo de Proveedores y Compras y manda
 * cada opcion al controlador que corresponde segun el rol.
 *
 * @author LUISA CAICEDO
 */
public class SupplierModuleController {

    // Una accion de un menu: puede pedir datos, consultar y mostrar resultados.
    @FunctionalInterface
    private interface Action {
        void run() throws SQLException;
    }

    // Opcion de un menu. Si no tiene titulo de panel, es otro submenu.
    private record MenuItem(String label, String panelTitle, Action action) {

        static MenuItem operation(String label, String panelTitle, Action action) {
            return new MenuItem(label, panelTitle, action);
        }

        static MenuItem submenu(String label, Action action) {
            return new MenuItem(label, null, action);
        }
    }

    // Rango de fechas opcional para las consultas (vacio significa sin limite).
    private record DateRange(LocalDate from, LocalDate to) {
    }

    private final SupplierController supplierController;
    private final SupplierCatalogController catalogController;
    private final SupplierHistoryController historyController;
    private final SupplierPerformanceController performanceController;

    private final SupplierConsoleView view;
    private final SupplierCatalogView catalogView;
    private final SupplierHistoryView historyView;
    private final SupplierPerformanceView performanceView;
    private final SupplierInput input;

    private final User user;

    // Uso normal: crea los controladores y las vistas del modulo.
    public SupplierModuleController(Scanner scanner, User user) {
        this(new SupplierController(),
                new SupplierCatalogController(),
                new SupplierHistoryController(),
                new SupplierPerformanceController(),
                new SupplierConsoleView(scanner),
                user);
    }

    // Los controladores llegan desde afuera para facilitar las pruebas.
    public SupplierModuleController(SupplierController supplierController,
                                    SupplierCatalogController catalogController,
                                    SupplierHistoryController historyController,
                                    SupplierPerformanceController performanceController,
                                    SupplierConsoleView view,
                                    User user) {
        this.supplierController = Objects.requireNonNull(supplierController);
        this.catalogController = Objects.requireNonNull(catalogController);
        this.historyController = Objects.requireNonNull(historyController);
        this.performanceController = Objects.requireNonNull(performanceController);
        this.view = Objects.requireNonNull(view);
        this.input = new SupplierInput(view);
        this.catalogView = new SupplierCatalogView();
        this.historyView = new SupplierHistoryView();
        this.performanceView = new SupplierPerformanceView();
        this.user = user;
    }

    // ------------------------------------------------------------
    // CICLO DEL MODULO
    // ------------------------------------------------------------

    public void start() {
        if (user == null || (!user.isAdmin() && !user.isOperator())) {
            view.clearConsole();
            view.showError("No tiene permisos para acceder a este modulo.");
            view.pause();
            return;
        }

        try {
            if (user.isAdmin()) {
                runMenu("MENU DE PROVEEDORES", "Volver al menu principal", List.of(
                        MenuItem.submenu("Directorio de proveedores", this::adminDirectoryMenu),
                        MenuItem.submenu("Catalogo de proveedores", this::adminCatalogMenu),
                        MenuItem.submenu("Historial de compras y entregas", this::historyMenu),
                        MenuItem.submenu("Evaluacion de proveedores", this::performanceMenu)));
            } else {
                runMenu("MENU DE PROVEEDORES", "Volver al menu principal", List.of(
                        MenuItem.submenu("Consultar proveedores", this::operatorDirectoryMenu),
                        MenuItem.submenu("Consultar catalogo de productos", this::operatorCatalogMenu)));
            }
        } catch (NoSuchElementException e) {
            // La entrada se cerro: se sale del modulo.
        }
    }

    // Dibuja un menu, lee la opcion y ejecuta la accion elegida.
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

    // Ejecuta una operacion completa: titulo, datos, resultado y pausa.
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

    // ------------------------------------------------------------
    // SUBMENUS
    // ------------------------------------------------------------

    private void adminDirectoryMenu() {
        runMenu("DIRECTORIO DE PROVEEDORES", "Volver al menu anterior", List.of(
                MenuItem.operation("Registrar proveedor",
                        "REGISTRAR PROVEEDOR", this::registerSupplier),
                MenuItem.operation("Consultar y buscar proveedores",
                        "CONSULTAR PROVEEDORES", this::searchSuppliers),
                MenuItem.operation("Ver perfil completo de un proveedor",
                        "PERFIL DE PROVEEDOR", this::showSupplierProfile),
                MenuItem.operation("Actualizar proveedor",
                        "ACTUALIZAR PROVEEDOR", this::updateSupplier),
                MenuItem.operation("Activar o desactivar proveedor",
                        "ACTIVAR O DESACTIVAR PROVEEDOR", this::changeSupplierStatus)));
    }

    private void operatorDirectoryMenu() {
        runMenu("CONSULTA DE PROVEEDORES", "Volver al menu anterior", List.of(
                MenuItem.operation("Buscar proveedores por nombre o NIT",
                        "CONSULTAR PROVEEDORES", this::searchSuppliers),
                MenuItem.operation("Consultar perfil completo por ID",
                        "PERFIL DE PROVEEDOR", this::showSupplierProfile)));
    }

    private void adminCatalogMenu() {
        runMenu("CATALOGO DE PROVEEDORES", "Volver al menu anterior", List.of(
                MenuItem.operation("Consultar productos de un proveedor",
                        "PRODUCTOS DE UN PROVEEDOR", this::showProductsBySupplier),
                MenuItem.operation("Buscar proveedores por producto",
                        "PROVEEDORES POR PRODUCTO", this::searchSuppliersByProduct),
                MenuItem.operation("Asociar producto a proveedor",
                        "ASOCIAR PRODUCTO A PROVEEDOR", this::addProductToSupplier),
                MenuItem.operation("Retirar producto de proveedor",
                        "RETIRAR PRODUCTO DE PROVEEDOR", this::removeProductFromSupplier)));
    }

    private void operatorCatalogMenu() {
        runMenu("CONSULTA DE CATALOGO", "Volver al menu anterior", List.of(
                MenuItem.operation("Consultar productos por proveedor",
                        "PRODUCTOS DE UN PROVEEDOR", this::showProductsBySupplier),
                MenuItem.operation("Buscar proveedores por producto",
                        "PROVEEDORES POR PRODUCTO", this::searchSuppliersByProduct)));
    }

    private void historyMenu() {
        runMenu("HISTORIAL DE COMPRAS Y ENTREGAS", "Volver al menu anterior", List.of(
                MenuItem.operation("Consultar todas las entregas",
                        "HISTORIAL DE ENTREGAS", this::showAllDeliveries),
                MenuItem.operation("Consultar entregas de un proveedor",
                        "ENTREGAS DE UN PROVEEDOR", this::showDeliveriesBySupplier),
                MenuItem.operation("Consultar entregas de un producto",
                        "ENTREGAS DE UN PRODUCTO", this::showDeliveriesByProduct),
                MenuItem.operation("Consultar entregas por fechas",
                        "ENTREGAS POR FECHAS", this::showDeliveriesByDates),
                MenuItem.operation("Resumen de compras por proveedor",
                        "RESUMEN DE COMPRAS", this::showPurchaseSummaries)));
    }

    private void performanceMenu() {
        runMenu("EVALUACION DE PROVEEDORES", "Volver al menu anterior", List.of(
                MenuItem.operation("Ranking de rendimiento de todos",
                        "RENDIMIENTO DE PROVEEDORES", this::showAllPerformance),
                MenuItem.operation("Rendimiento de un proveedor",
                        "RENDIMIENTO DE UN PROVEEDOR", this::showPerformanceBySupplier),
                MenuItem.operation("Evolucion mensual de un proveedor",
                        "EVOLUCION MENSUAL", this::showMonthlyPerformance)));
    }

    // ------------------------------------------------------------
    // DIRECTORIO DE PROVEEDORES
    // ------------------------------------------------------------

    private void registerSupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readSupplierData(null);

        if (!input.confirm("Desea registrar este proveedor?")) {
            return;
        }

        int id = supplierController.registerSupplier(supplier);
        view.showSuccess("Proveedor registrado. ID: " + id);
    }

    private void searchSuppliers() throws SQLException {
        input.showReturnHint();

        String term = input.readOptionalText(
                "Nombre o NIT del proveedor", "ver todos");

        System.out.println();

        if (term == null) {
            view.showSuppliers(supplierController.findAllSuppliers());
        } else {
            view.showSuppliers(supplierController.searchSuppliers(term));
        }
    }

    private void showSupplierProfile() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();

        System.out.println();
        view.showSupplier(supplier);

        // El perfil incluye el catalogo de productos del proveedor
        view.showSection("CATALOGO DE PRODUCTOS");
        catalogView.showProductsBySupplier(supplier.getName(),
                catalogController.findProductsBySupplier(supplier.getId()));

        // Compras y calidad solo las ve el administrador
        if (user.isAdmin()) {
            view.showSection("RESUMEN DE COMPRAS");
            historyView.showPurchaseSummary(
                    historyController.findPurchaseSummary(
                            supplier.getId(), null, null));

            view.showSection("EVALUACION DE CALIDAD");
            performanceView.showPerformance(
                    performanceController.findPerformanceBySupplier(
                            supplier.getId(), null, null),
                    null, null);
        }
    }

    private void updateSupplier() throws SQLException {
        input.showReturnHint();

        Supplier existing = readExistingSupplier();

        System.out.println();
        view.showSupplier(existing);
        System.out.println();
        view.showMessage("Presione Enter en un dato para dejarlo igual.");

        Supplier updated = readSupplierData(existing);
        updated.setId(existing.getId());
        updated.setActive(existing.isActive());

        if (!input.confirm("Desea guardar los cambios?")) {
            return;
        }

        supplierController.updateSupplier(updated);
        view.showSuccess("Proveedor actualizado correctamente.");
    }

    private void changeSupplierStatus() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();

        System.out.println();
        view.showSupplier(supplier);
        System.out.println();

        boolean newState = !supplier.isActive();
        String question = newState
                ? "El proveedor esta INACTIVO. Desea activarlo?"
                : "El proveedor esta ACTIVO. Desea desactivarlo?";

        if (!input.confirm(question)) {
            return;
        }

        supplierController.updateSupplierStatus(supplier.getId(), newState);
        view.showSuccess("Proveedor " + (newState ? "activado" : "desactivado")
                + " correctamente.");
    }

    // Pide los datos de un proveedor. Con "current" (actualizar) Enter
    // deja cada dato igual; sin "current" (registrar) los obligatorios se piden.
    private Supplier readSupplierData(Supplier current) throws SQLException {
        boolean updating = current != null;
        Supplier supplier = new Supplier();

        supplier.setName(updating
                ? input.readTextOrKeep("Nombre del proveedor", current.getName())
                : input.readRequiredText("Nombre del proveedor"));

        supplier.setNit(readNit(current));

        supplier.setContactPerson(updating
                ? input.readTextOrKeep("Persona de contacto", current.getContactPerson())
                : input.readOptionalText("Persona de contacto", "omitir"));

        supplier.setEmail(updating
                ? input.readTextOrKeep("Correo electronico", current.getEmail())
                : input.readRequiredText("Correo electronico"));

        supplier.setPhone(updating
                ? input.readTextOrKeep("Telefono", current.getPhone())
                : input.readOptionalText("Telefono", "omitir"));

        supplier.setAddress(updating
                ? input.readTextOrKeep("Direccion", current.getAddress())
                : input.readOptionalText("Direccion", "omitir"));

        supplier.setActive(true);
        return supplier;
    }

    // Pide el NIT y avisa de inmediato si ya lo tiene otro proveedor.
    private String readNit(Supplier current) throws SQLException {
        while (true) {
            String nit = current != null
                    ? input.readTextOrKeep("NIT", current.getNit())
                    : input.readRequiredText("NIT");

            Supplier owner = supplierController.findSupplierByNit(nit);

            if (owner == null || (current != null && owner.getId() == current.getId())) {
                return nit;
            }

            view.showError("Ya existe un proveedor con ese NIT: " + owner.getName());
        }
    }

    // Pide un ID hasta que exista un proveedor con ese ID (o el usuario escriba 0).
    private Supplier readExistingSupplier() throws SQLException {
        while (true) {
            int supplierId = input.readPositiveInt("ID del proveedor");
            Supplier supplier = supplierController.findSupplierById(supplierId);

            if (supplier != null) {
                return supplier;
            }

            view.showError("No existe un proveedor con ID " + supplierId + ".");
        }
    }

    // ------------------------------------------------------------
    // CATALOGO DE PROVEEDORES
    // ------------------------------------------------------------

    private void showProductsBySupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();

        System.out.println();
        catalogView.showProductsBySupplier(supplier.getName(),
                catalogController.findProductsBySupplier(supplier.getId()));
    }

    private void searchSuppliersByProduct() throws SQLException {
        input.showReturnHint();

        String productName = input.readRequiredText(
                "Nombre del producto (o parte del nombre)");

        System.out.println();
        catalogView.showSuppliersByProduct(
                catalogController.searchSuppliersByProduct(productName));
    }

    private void addProductToSupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();

        int productId;
        String productName;

        while (true) {
            productId = input.readPositiveInt("ID del producto");
            productName = catalogController.findProductName(productId);

            if (productName != null) {
                break;
            }

            view.showError("No existe un producto con ID " + productId + ".");
        }

        System.out.println();

        if (!input.confirm("Asociar '" + productName + "' al proveedor '"
                + supplier.getName() + "'?")) {
            return;
        }

        catalogController.addProductToSupplier(supplier.getId(), productId);
        view.showSuccess("Producto asociado correctamente.");
    }

    private void removeProductFromSupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();

        List<SupplierProduct> products =
                catalogController.findProductsBySupplier(supplier.getId());

        System.out.println();
        catalogView.showProductsBySupplier(supplier.getName(), products);

        if (products.isEmpty()) {
            return;
        }

        System.out.println();
        int productId = input.readPositiveInt("ID del producto que desea retirar");

        // Avisa antes de confirmar si no se puede o si ya hay entregas
        catalogController.checkCanRemove(supplier.getId(), productId);

        int lots = catalogController.countLotsReceived(supplier.getId(), productId);

        if (lots > 0) {
            view.showMessage("Aviso: este proveedor ya entrego " + lots
                    + " lote(s) de este producto. El historial se conserva.");
        }

        if (!input.confirm("Retirar el producto " + productId
                + " del proveedor '" + supplier.getName() + "'?")) {
            return;
        }

        catalogController.removeProductFromSupplier(supplier.getId(), productId);
        view.showSuccess("Asociacion eliminada correctamente.");
    }

    // ------------------------------------------------------------
    // HISTORIAL DE COMPRAS Y ENTREGAS
    // ------------------------------------------------------------

    private void showAllDeliveries() throws SQLException {
        historyView.showDeliveries(historyController.findAllDeliveries());
    }

    private void showDeliveriesBySupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();
        DateRange range = readRange();

        System.out.println();
        view.showMessage("Proveedor: " + supplier.getName());
        System.out.println();
        historyView.showDeliveries(historyController.findDeliveries(
                supplier.getId(), null, range.from(), range.to()));
    }

    private void showDeliveriesByProduct() throws SQLException {
        input.showReturnHint();

        int productId;
        String productName;

        while (true) {
            productId = input.readPositiveInt("ID del producto");
            productName = catalogController.findProductName(productId);

            if (productName != null) {
                break;
            }

            view.showError("No existe un producto con ID " + productId + ".");
        }

        DateRange range = readRange();

        System.out.println();
        view.showMessage("Producto: " + productName);
        System.out.println();
        historyView.showDeliveries(historyController.findDeliveries(
                null, productId, range.from(), range.to()));
    }

    private void showDeliveriesByDates() throws SQLException {
        input.showReturnHint();

        DateRange range = readRange();

        if (range.from() == null && range.to() == null) {
            throw new IllegalArgumentException("Escriba al menos una fecha.");
        }

        System.out.println();
        historyView.showDeliveries(historyController.findDeliveries(
                null, null, range.from(), range.to()));
    }

    private void showPurchaseSummaries() throws SQLException {
        input.showReturnHint();

        DateRange range = readRange();

        System.out.println();
        historyView.showPurchaseSummaries(
                historyController.findPurchaseSummaries(range.from(), range.to()));
    }

    // ------------------------------------------------------------
    // EVALUACION DE PROVEEDORES
    // ------------------------------------------------------------

    private void showAllPerformance() throws SQLException {
        input.showReturnHint();

        DateRange range = readRange();

        System.out.println();
        performanceView.showAllPerformance(
                performanceController.findAllPerformance(range.from(), range.to()),
                range.from(), range.to());
    }

    private void showPerformanceBySupplier() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();
        DateRange range = readRange();

        System.out.println();
        performanceView.showPerformance(
                performanceController.findPerformanceBySupplier(
                        supplier.getId(), range.from(), range.to()),
                range.from(), range.to());
    }

    private void showMonthlyPerformance() throws SQLException {
        input.showReturnHint();

        Supplier supplier = readExistingSupplier();
        DateRange range = readRange();

        System.out.println();
        performanceView.showMonthly(supplier.getName(),
                performanceController.findMonthlyPerformance(
                        supplier.getId(), range.from(), range.to()),
                range.from(), range.to());
    }

    // Pide el rango de fechas. Con Enter en las dos se usa todo el historial.
    private DateRange readRange() {
        LocalDate from = input.readOptionalDate("Fecha desde");
        LocalDate to = input.readOptionalDate("Fecha hasta");

        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser mayor que la final.");
        }

        return new DateRange(from, to);
    }
}
