package com.frescuratotal.erp.logistics.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.logistics.model.DeliveryRoute;
import com.frescuratotal.erp.logistics.model.DispatchOrder;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import com.frescuratotal.erp.logistics.model.RouteStop;
import com.frescuratotal.erp.logistics.model.Vehicle;
import com.frescuratotal.erp.logistics.model.VehicleStatus;
import com.frescuratotal.erp.logistics.service.FleetService;
import com.frescuratotal.erp.logistics.service.LogisticsService;
import com.frescuratotal.erp.logistics.view.LogisticsConsoleView;
import com.frescuratotal.erp.users.model.User;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Maneja los menus de Logistica y Entregas: lee lo que escoge la
 * persona, llama a los servicios y muestra los resultados. Las reglas
 * estan en LogisticsService y FleetService, no aqui.
 *
 * @author LUISA CAICEDO
 */
public class LogisticsModuleController {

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

    private final LogisticsService logisticsService;   // reglas de despachos y entregas
    private final FleetService fleetService;           // reglas de vehiculos y conductores
    private final LogisticsConsoleView view;           // pantallas
    private final LogisticsInput input;                // lectura de datos
    private final User user;                           // quien inicio sesion

    // uso normal: crea los servicios y la vista del modulo
    public LogisticsModuleController(Scanner scanner, User user) {
        this(new LogisticsService(), new FleetService(), new LogisticsConsoleView(scanner), user);
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public LogisticsModuleController(LogisticsService logisticsService, FleetService fleetService,
            LogisticsConsoleView view, User user) {
        this.logisticsService = Objects.requireNonNull(logisticsService);
        this.fleetService = Objects.requireNonNull(fleetService);
        this.view = Objects.requireNonNull(view);
        this.input = new LogisticsInput(view);
        this.user = user;
    }

    // ------------------------------------------------------------ ciclo del modulo

    // entra al modulo (solo administrador o logistica)
    public void start() {
        if (user == null || (!user.isAdmin() && !user.isLogistics())) {
            view.clearConsole();
            view.showError("No tiene permisos para acceder a este modulo.");
            view.pause();
            return;
        }

        try {
            runMenu("MENU DE LOGISTICA", "Volver al menu principal", List.of(
                    MenuItem.operation("Panel de despachos (pedidos En Preparacion)",
                            "PANEL DE DESPACHOS", this::showDispatchPanel),
                    MenuItem.operation("Crear ruta de entrega (asignar vehiculo y conductor)",
                            "CREAR RUTA DE ENTREGA", this::createRoute),
                    MenuItem.operation("Iniciar ruta (sale de la bodega: En Transito)",
                            "INICIAR RUTA", this::startRoute),
                    MenuItem.operation("Registrar entrega de un pedido (Entregado)",
                            "REGISTRAR ENTREGA", this::registerDelivery),
                    MenuItem.operation("Consultar rutas",
                            "RUTAS DE ENTREGA", this::showRoutes),
                    MenuItem.operation("Ver detalle de una ruta",
                            "DETALLE DE RUTA", this::showRouteDetail),
                    MenuItem.operation("Cancelar ruta planificada",
                            "CANCELAR RUTA", this::cancelRoute),
                    MenuItem.submenu("Vehiculos y conductores", this::fleetMenu)));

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

    // ------------------------------------------------------------ despachos y rutas

    // muestra los pedidos que esperan ruta
    private void showDispatchPanel() throws SQLException {
        view.showDispatchPanel(logisticsService.findDispatchPanel());
    }

    // escoge pedidos, vehiculo y conductor y crea la ruta
    private void createRoute() throws SQLException {
        List<DispatchOrder> panel = logisticsService.findDispatchPanel();
        view.showDispatchPanel(panel);
        if (panel.isEmpty()) {
            return;
        }

        System.out.println();
        input.showReturnHint();
        List<Integer> saleIds = input.readIdList("IDs de los pedidos en orden de entrega");

        // carga de los pedidos escogidos, para comparar con los vehiculos
        BigDecimal load = BigDecimal.ZERO;
        for (DispatchOrder order : panel) {
            if (saleIds.contains(order.saleId())) {
                load = load.add(order.load());
            }
        }

        System.out.println();
        List<Vehicle> vehicles = fleetService.findAvailableVehicles();
        view.showMessage("Vehiculos disponibles (carga de los pedidos: "
                + LogisticsConsoleView.number(load) + "):");
        view.showVehicles(vehicles);
        if (vehicles.isEmpty()) {
            view.showError("No hay vehiculos disponibles para crear la ruta.");
            return;
        }
        int vehicleId = input.readPositiveInt("ID del vehiculo");

        System.out.println();
        List<Driver> drivers = fleetService.findAvailableDrivers();
        view.showMessage("Conductores disponibles:");
        view.showDrivers(drivers);
        if (drivers.isEmpty()) {
            view.showError("No hay conductores disponibles para crear la ruta.");
            return;
        }
        int driverId = input.readPositiveInt("ID del conductor");

        System.out.println();
        String name = input.readRequiredText("Nombre de la ruta (ej. Ruta Norte 2026-11-04)");
        LocalDateTime departure = input.readOptionalDateTime("Salida estimada");
        LocalDateTime arrival = input.readOptionalDateTime("Llegada estimada");
        String notes = input.readOptionalText("Notas para el conductor");

        if (!input.confirm("Confirma la creacion de la ruta con " + saleIds.size() + " pedido(s)?")) {
            view.showMessage("La ruta no se creo.");
            return;
        }

        int routeId = logisticsService.createRoute(name, saleIds, vehicleId, driverId,
                departure, arrival, notes, user);
        view.showSuccess("Ruta creada con ID " + routeId + ". Queda Planificada hasta que salga.");
    }

    // la ruta sale de la bodega: sus pedidos quedan En Transito
    private void startRoute() throws SQLException {
        List<DeliveryRoute> planned = logisticsService.findRoutes(RouteStatus.PLANNED);
        view.showMessage("Rutas planificadas:");
        view.showRoutes(planned);
        if (planned.isEmpty()) {
            return;
        }

        input.showReturnHint();
        int routeId = input.readPositiveInt("ID de la ruta que sale");
        if (!input.confirm("Confirma que la ruta sale ahora? Sus pedidos quedaran En Transito")) {
            view.showMessage("La ruta no se inicio.");
            return;
        }

        logisticsService.startRoute(routeId);
        view.showSuccess("La ruta " + routeId + " esta En Transito.");
    }

    // registra que un pedido de una ruta En Transito se entrego
    private void registerDelivery() throws SQLException {
        List<DeliveryRoute> inTransit = logisticsService.findRoutes(RouteStatus.IN_TRANSIT);
        view.showMessage("Rutas en transito:");
        view.showRoutes(inTransit);
        if (inTransit.isEmpty()) {
            return;
        }

        input.showReturnHint();
        int routeId = input.readPositiveInt("ID de la ruta");

        System.out.println();
        List<RouteStop> stops = logisticsService.findStops(routeId);
        view.showStops(stops);
        if (stops.isEmpty()) {
            return;
        }

        int saleId = input.readPositiveInt("ID de la venta entregada");
        String receivedBy = input.readRequiredText("Nombre de quien recibio");
        String notes = input.readOptionalText("Observaciones de la entrega");

        boolean completed = logisticsService.registerDelivery(routeId, saleId, receivedBy, notes);
        view.showSuccess("Pedido entregado.");
        if (completed) {
            view.showSuccess("Se entregaron todos los pedidos: la ruta " + routeId + " quedo Completada.");
        }
    }

    // muestra todas las rutas
    private void showRoutes() throws SQLException {
        view.showRoutes(logisticsService.findRoutes());
    }

    // muestra una ruta con sus pedidos
    private void showRouteDetail() throws SQLException {
        input.showReturnHint();
        int routeId = input.readPositiveInt("ID de la ruta");
        System.out.println();
        DeliveryRoute route = logisticsService.findRoute(routeId);
        view.showRouteDetail(route, route == null ? List.of() : logisticsService.findStops(routeId));
    }

    // cancela una ruta que no ha salido; sus pedidos vuelven al panel
    private void cancelRoute() throws SQLException {
        List<DeliveryRoute> planned = logisticsService.findRoutes(RouteStatus.PLANNED);
        view.showMessage("Rutas planificadas:");
        view.showRoutes(planned);
        if (planned.isEmpty()) {
            return;
        }

        input.showReturnHint();
        int routeId = input.readPositiveInt("ID de la ruta a cancelar");
        if (!input.confirm("Confirma la cancelacion? Sus pedidos vuelven al panel de despachos")) {
            view.showMessage("La ruta no se cancelo.");
            return;
        }

        int released = logisticsService.cancelRoute(routeId);
        view.showSuccess("Ruta cancelada. " + released + " pedido(s) volvieron al panel de despachos.");
    }

    // ------------------------------------------------------------ flota

    // submenu de vehiculos y conductores
    private void fleetMenu() {
        runMenu("VEHICULOS Y CONDUCTORES", "Volver al menu de logistica", List.of(
                MenuItem.operation("Listar vehiculos", "VEHICULOS",
                        () -> view.showVehicles(fleetService.findAllVehicles())),
                MenuItem.operation("Registrar vehiculo", "REGISTRAR VEHICULO", this::registerVehicle),
                MenuItem.operation("Cambiar estado de un vehiculo", "ESTADO DE VEHICULO",
                        this::changeVehicleStatus),
                MenuItem.operation("Listar conductores", "CONDUCTORES",
                        () -> view.showDrivers(fleetService.findAllDrivers())),
                MenuItem.operation("Registrar conductor", "REGISTRAR CONDUCTOR", this::registerDriver),
                MenuItem.operation("Activar o desactivar conductor", "ESTADO DE CONDUCTOR",
                        this::changeDriverActive)));
    }

    // pide los datos y guarda un vehiculo
    private void registerVehicle() throws SQLException {
        input.showReturnHint();
        String plate = input.readRequiredText("Placa (ej. WKP312)");
        String model = input.readOptionalText("Marca y modelo");
        BigDecimal capacity = input.readPositiveDecimal("Capacidad (kg o unidades)");

        if (!input.confirm("Confirma el registro del vehiculo?")) {
            view.showMessage("El vehiculo no se registro.");
            return;
        }
        int id = fleetService.registerVehicle(plate, model, capacity);
        view.showSuccess("Vehiculo registrado con ID " + id + ".");
    }

    // cambia el estado de un vehiculo
    private void changeVehicleStatus() throws SQLException {
        view.showVehicles(fleetService.findAllVehicles());
        input.showReturnHint();
        int vehicleId = input.readPositiveInt("ID del vehiculo");
        VehicleStatus status = input.readVehicleStatus();
        fleetService.changeVehicleStatus(vehicleId, status);
        view.showSuccess("Estado del vehiculo actualizado a " + status.getDbValue() + ".");
    }

    // pide los datos y guarda un conductor
    private void registerDriver() throws SQLException {
        input.showReturnHint();
        String name = input.readRequiredText("Nombre completo");
        String license = input.readRequiredText("Numero de licencia (ej. C2-10234567)");
        String phone = input.readOptionalText("Telefono");
        String email = input.readOptionalText("Correo electronico");

        if (!input.confirm("Confirma el registro del conductor?")) {
            view.showMessage("El conductor no se registro.");
            return;
        }
        int id = fleetService.registerDriver(name, license, phone, email);
        view.showSuccess("Conductor registrado con ID " + id + ".");
    }

    // activa o desactiva un conductor
    private void changeDriverActive() throws SQLException {
        view.showDrivers(fleetService.findAllDrivers());
        input.showReturnHint();
        int driverId = input.readPositiveInt("ID del conductor");
        boolean active = input.confirm("Dejarlo ACTIVO? (N = dejarlo inactivo)");
        fleetService.changeDriverActive(driverId, active);
        view.showSuccess(active ? "Conductor activado." : "Conductor desactivado.");
    }
}
