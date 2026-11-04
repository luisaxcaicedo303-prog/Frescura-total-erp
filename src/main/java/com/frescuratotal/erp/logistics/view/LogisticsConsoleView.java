package com.frescuratotal.erp.logistics.view;

import com.frescuratotal.erp.common.view.ConsoleBox;
import com.frescuratotal.erp.common.view.ConsoleScreen;
import com.frescuratotal.erp.logistics.model.DeliveryRoute;
import com.frescuratotal.erp.logistics.model.DispatchOrder;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.RouteStop;
import com.frescuratotal.erp.logistics.model.Vehicle;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Scanner;

/**
 * PROCESO: Muestra las pantallas del modulo de Logistica y Entregas: panel
 * de despachos, rutas, pedidos de cada ruta, vehiculos y conductores.
 *
 * @author LUISA CAICEDO
 */
public class LogisticsConsoleView {

    // ancho de las tablas en la consola
    private static final int TABLE_WIDTH = 100;

    // formato de fecha y hora que se muestra
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;   // el mismo Scanner de todo el programa

    // recibe el Scanner del programa (no puede ser null)
    public LogisticsConsoleView(Scanner scanner) {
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
        ConsoleBox.centered("LOGISTICA Y ENTREGAS");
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
        ConsoleBox.centered("LOGISTICA Y ENTREGAS");
        ConsoleBox.empty();
        ConsoleBox.divider();
        ConsoleBox.centered(title);
        ConsoleBox.bottom();
        System.out.println();
    }

    // ------------------------------------------------------------ panel de despachos

    // pedidos En Preparacion que esperan ruta
    public void showDispatchPanel(List<DispatchOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            showMessage("No hay pedidos En Preparacion esperando ruta.");
            return;
        }

        System.out.printf("%-6s %-14s %-16s %-24s %-24s %12s%n",
                "ID", "VENTA", "FECHA", "CLIENTE", "DIRECCION", "CARGA");
        line();
        for (DispatchOrder order : orders) {
            System.out.printf("%-6d %-14s %-16s %-24s %-24s %12s%n",
                    order.saleId(),
                    order.saleNumber(),
                    DATE_TIME.format(order.saleDate()),
                    cut(order.customerName(), 24),
                    cut(order.address(), 24),
                    number(order.load()));
        }
        line();
        System.out.println("Total: " + orders.size() + " pedido(s) por despachar.");
    }

    // ------------------------------------------------------------ rutas

    // tabla de rutas
    public void showRoutes(List<DeliveryRoute> routes) {
        if (routes == null || routes.isEmpty()) {
            showMessage("No hay rutas para mostrar.");
            return;
        }

        System.out.printf("%-5s %-28s %-12s %-8s %-22s %-16s %s%n",
                "ID", "RUTA", "ESTADO", "PLACA", "CONDUCTOR", "CREADA", "ENTREGADOS");
        line();
        for (DeliveryRoute route : routes) {
            System.out.printf("%-5d %-28s %-12s %-8s %-22s %-16s %d de %d%n",
                    route.getId(),
                    cut(route.getName(), 28),
                    route.getStatus().getDbValue(),
                    dash(route.getVehiclePlate()),
                    cut(dash(route.getDriverName()), 22),
                    time(route.getCreatedAt()),
                    route.getDeliveredStops(),
                    route.getTotalStops());
        }
        line();
    }

    // ficha completa de una ruta con sus pedidos
    public void showRouteDetail(DeliveryRoute route, List<RouteStop> stops) {
        if (route == null) {
            showMessage("No se encontro la ruta.");
            return;
        }

        field("Ruta", route.getId() + " - " + route.getName());
        field("Estado", route.getStatus().getDbValue());
        field("Vehiculo", dash(route.getVehiclePlate()));
        field("Conductor", dash(route.getDriverName()));
        field("Creada", time(route.getCreatedAt()) + " por " + dash(route.getCreatedBy()));
        field("Salida", "estimada " + time(route.getEstimatedDeparture())
                + " | real " + time(route.getActualDeparture()));
        field("Llegada", "estimada " + time(route.getEstimatedArrival())
                + " | real " + time(route.getActualArrival()));
        field("Avance", route.getDeliveredStops() + " de " + route.getTotalStops() + " entregados");
        System.out.println();
        showStops(stops);
    }

    // pedidos de una ruta en su orden de entrega
    public void showStops(List<RouteStop> stops) {
        if (stops == null || stops.isEmpty()) {
            showMessage("La ruta no tiene pedidos.");
            return;
        }

        System.out.printf("%-6s %-6s %-14s %-22s %-24s %-12s %s%n",
                "ORDEN", "ID", "VENTA", "CLIENTE", "DIRECCION", "ESTADO", "RECIBIO");
        line();
        for (RouteStop stop : stops) {
            System.out.printf("%-6d %-6d %-14s %-22s %-24s %-12s %s%n",
                    stop.deliveryOrder(),
                    stop.saleId(),
                    stop.saleNumber(),
                    cut(stop.customerName(), 22),
                    cut(stop.address(), 24),
                    cut(stop.saleStatus(), 12),
                    stop.isDelivered()
                            ? cut(stop.receivedBy(), 18) + " (" + time(stop.deliveredAt()) + ")"
                            : "Pendiente");
        }
        line();
    }

    // ------------------------------------------------------------ flota

    // tabla de vehiculos
    public void showVehicles(List<Vehicle> vehicles) {
        if (vehicles == null || vehicles.isEmpty()) {
            showMessage("No hay vehiculos para mostrar.");
            return;
        }

        System.out.printf("%-5s %-8s %-28s %12s %-14s %s%n",
                "ID", "PLACA", "MODELO", "CAPACIDAD", "ESTADO", "DISPONIBLE");
        line();
        for (Vehicle vehicle : vehicles) {
            System.out.printf("%-5d %-8s %-28s %12s %-14s %s%n",
                    vehicle.getId(),
                    vehicle.getPlate(),
                    cut(dash(vehicle.getModel()), 28),
                    number(vehicle.getCapacity()),
                    vehicle.getStatus().getDbValue(),
                    vehicle.isAvailable() ? "Si" : (vehicle.isOnActiveRoute() ? "No (en ruta)" : "No"));
        }
        line();
    }

    // tabla de conductores
    public void showDrivers(List<Driver> drivers) {
        if (drivers == null || drivers.isEmpty()) {
            showMessage("No hay conductores para mostrar.");
            return;
        }

        System.out.printf("%-5s %-28s %-14s %-12s %-9s %s%n",
                "ID", "NOMBRE", "LICENCIA", "TELEFONO", "ESTADO", "DISPONIBLE");
        line();
        for (Driver driver : drivers) {
            System.out.printf("%-5d %-28s %-14s %-12s %-9s %s%n",
                    driver.getId(),
                    cut(driver.getName(), 28),
                    driver.getLicenseNumber(),
                    dash(driver.getPhone()),
                    driver.isActive() ? "Activo" : "Inactivo",
                    driver.isAvailable() ? "Si" : (driver.isOnActiveRoute() ? "No (en ruta)" : "No"));
        }
        line();
    }

    // ------------------------------------------------------------ formatos

    // numero sin ceros de sobra: 1.500 o 22,5
    public static String number(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("#,##0.##", symbols).format(value);
    }

    // fecha y hora o un guion si esta vacia
    private String time(LocalDateTime value) {
        return value == null ? "-" : DATE_TIME.format(value);
    }

    // renglon "Dato: valor"
    private void field(String label, String value) {
        System.out.printf("%-11s %s%n", label + ":", value);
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
