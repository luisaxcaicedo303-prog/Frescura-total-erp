package com.frescuratotal.erp.logistics.service;

import com.frescuratotal.erp.common.AppLogger;
import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.logistics.dao.DispatchDAO;
import com.frescuratotal.erp.logistics.dao.DriverDAO;
import com.frescuratotal.erp.logistics.dao.RouteDAO;
import com.frescuratotal.erp.logistics.dao.VehicleDAO;
import com.frescuratotal.erp.logistics.model.DeliveryRoute;
import com.frescuratotal.erp.logistics.model.DispatchOrder;
import com.frescuratotal.erp.logistics.model.Driver;
import com.frescuratotal.erp.logistics.model.RouteStatus;
import com.frescuratotal.erp.logistics.model.RouteStop;
import com.frescuratotal.erp.logistics.model.Vehicle;
import com.frescuratotal.erp.sales.model.SaleStatus;
import com.frescuratotal.erp.users.model.User;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PROCESO: Reglas de despachos y entregas. El ciclo de un pedido es:
 * En Preparacion (aparece en el panel) -> se mete en una ruta Planificada
 * con vehiculo y conductor -> la ruta sale y el pedido queda En Transito ->
 * se registra la entrega y el pedido queda Entregado. Cuando se entregan
 * todos los pedidos, la ruta queda Completada.
 * Cada paso se guarda completo o no se guarda (transaccion con rollback).
 *
 * @author LUISA CAICEDO
 */
public class LogisticsService {

    // diario del programa (logs/erp.log)
    private static final Logger LOG = AppLogger.get(LogisticsService.class);

    // largo maximo de los textos, como en las columnas de la tabla
    private static final int MAX_ROUTE_NAME = 255;
    private static final int MAX_RECEIVED_BY = 255;

    private final DispatchDAO dispatchDAO;
    private final RouteDAO routeDAO;
    private final VehicleDAO vehicleDAO;
    private final DriverDAO driverDAO;
    private final Clock clock;   // reloj (en pruebas se puede fijar una hora)

    // uso normal: crea sus propios DAO
    public LogisticsService() {
        this(new DispatchDAO(), new RouteDAO(), new VehicleDAO(), new DriverDAO(),
                Clock.systemDefaultZone());
    }

    // las piezas llegan desde afuera para facilitar las pruebas
    public LogisticsService(DispatchDAO dispatchDAO, RouteDAO routeDAO, VehicleDAO vehicleDAO,
            DriverDAO driverDAO, Clock clock) {
        this.dispatchDAO = Objects.requireNonNull(dispatchDAO);
        this.routeDAO = Objects.requireNonNull(routeDAO);
        this.vehicleDAO = Objects.requireNonNull(vehicleDAO);
        this.driverDAO = Objects.requireNonNull(driverDAO);
        this.clock = Objects.requireNonNull(clock);
    }

    // ------------------------------------------------------------ consultas

    // pedidos En Preparacion que esperan ruta
    public List<DispatchOrder> findDispatchPanel() throws SQLException {
        return dispatchDAO.findPendingOrders();
    }

    // todas las rutas
    public List<DeliveryRoute> findRoutes() throws SQLException {
        return routeDAO.findAll();
    }

    // rutas de un estado (por ejemplo las Planificadas para hacerlas salir)
    public List<DeliveryRoute> findRoutes(RouteStatus status) throws SQLException {
        return routeDAO.findByStatus(status);
    }

    // una ruta (null si no existe)
    public DeliveryRoute findRoute(int routeId) throws SQLException {
        return routeDAO.findById(routeId);
    }

    // pedidos de una ruta en su orden de entrega
    public List<RouteStop> findStops(int routeId) throws SQLException {
        return routeDAO.findStops(routeId);
    }

    // ------------------------------------------------------------ crear ruta

    /**
     * Crea una ruta Planificada con los pedidos escogidos, un vehiculo y un
     * conductor. Los pedidos se entregan en el orden en que vienen en la lista.
     *
     * @return el id de la ruta nueva
     */
    public int createRoute(String routeName, List<Integer> saleIds, int vehicleId, int driverId,
            LocalDateTime estimatedDeparture, LocalDateTime estimatedArrival, String notes,
            User user) throws SQLException {

        String name = clean(routeName);
        validateRouteRequest(name, saleIds, estimatedDeparture, estimatedArrival, user);

        LocalDateTime now = now();

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                // 1. bloquea el vehiculo y el conductor y revisa que sigan libres
                Vehicle vehicle = vehicleDAO.findByIdForUpdate(connection, vehicleId);
                if (vehicle == null) {
                    throw new IllegalArgumentException("No existe un vehiculo con ese ID.");
                }
                if (!vehicle.isAvailable()) {
                    throw new IllegalStateException("El vehiculo " + vehicle.getPlate()
                            + " no esta disponible (no esta Activo o ya esta en otra ruta).");
                }

                Driver driver = driverDAO.findByIdForUpdate(connection, driverId);
                if (driver == null) {
                    throw new IllegalArgumentException("No existe un conductor con ese ID.");
                }
                if (!driver.isAvailable()) {
                    throw new IllegalStateException("El conductor " + driver.getName()
                            + " no esta disponible (esta inactivo o ya esta en otra ruta).");
                }

                // 2. bloquea los pedidos y revisa que sigan en el panel
                List<DispatchOrder> orders = new ArrayList<>();
                for (int saleId : saleIds) {
                    DispatchOrder order = dispatchDAO.findPendingOrderForUpdate(connection, saleId);
                    if (order == null) {
                        throw new IllegalStateException("La venta con ID " + saleId
                                + " no esta en el panel de despachos (no esta En Preparacion o ya tiene ruta).");
                    }
                    if (order.address() == null || order.address().isBlank()) {
                        throw new IllegalStateException("El cliente de la venta " + order.saleNumber()
                                + " no tiene direccion de entrega.");
                    }
                    orders.add(order);
                }

                // 3. la carga no puede pasar la capacidad del vehiculo
                BigDecimal load = totalLoad(orders);
                if (vehicle.getCapacity() != null && load.compareTo(vehicle.getCapacity()) > 0) {
                    throw new IllegalStateException("La carga de los pedidos (" + load.stripTrailingZeros().toPlainString()
                            + ") supera la capacidad del vehiculo " + vehicle.getPlate() + " ("
                            + vehicle.getCapacity().stripTrailingZeros().toPlainString() + ").");
                }

                // 4. guarda la ruta, la asignacion y los pedidos en su orden
                int routeId = routeDAO.insertRoute(connection, name, user.getName(), now,
                        estimatedDeparture, estimatedArrival);
                routeDAO.insertAssignment(connection, routeId, vehicleId, driverId,
                        user.getName(), now, clean(notes));

                int order = 1;
                for (DispatchOrder dispatchOrder : orders) {
                    routeDAO.insertStop(connection, routeId, dispatchOrder.saleId(), order++,
                            dispatchOrder.address());
                }

                connection.commit();
                LOG.info("Ruta creada " + routeId + " '" + name + "' con " + orders.size()
                        + " pedido(s), vehiculo " + vehicle.getPlate() + ", conductor " + driver.getName());
                return routeId;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, "crear ruta", e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ salida de la ruta

    // la ruta sale de la bodega: la ruta y todos sus pedidos quedan En Transito
    public void startRoute(int routeId) throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                RouteStatus status = routeDAO.lockRoute(connection, routeId);
                requireStatus(status, RouteStatus.PLANNED, "iniciar");

                List<RouteStop> stops = routeDAO.findStops(connection, routeId);
                if (stops.isEmpty()) {
                    throw new IllegalStateException("La ruta no tiene pedidos.");
                }

                // cada pedido pasa de En Preparacion a En Transito
                for (RouteStop stop : stops) {
                    if (!dispatchDAO.updateSaleStatus(connection, stop.saleId(),
                            SaleStatus.IN_PREPARATION, SaleStatus.IN_TRANSIT)) {
                        throw new IllegalStateException("La venta " + stop.saleNumber()
                                + " ya no esta En Preparacion. La ruta no salio.");
                    }
                }

                routeDAO.updateStatus(connection, routeId, RouteStatus.IN_TRANSIT, now(), null);

                connection.commit();
                LOG.info("Ruta " + routeId + " en transito con " + stops.size() + " pedido(s)");

            } catch (SQLException | RuntimeException e) {
                rollback(connection, "iniciar ruta", e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ entregas

    /**
     * Registra que un pedido de la ruta se entrego. Si era el ultimo, la ruta
     * queda Completada.
     *
     * @return true si con esta entrega se completo la ruta
     */
    public boolean registerDelivery(int routeId, int saleId, String receivedBy, String notes)
            throws SQLException {

        String receiver = clean(receivedBy);
        if (receiver == null) {
            throw new IllegalArgumentException("Debe escribir quien recibio el pedido.");
        }
        if (receiver.length() > MAX_RECEIVED_BY) {
            throw new IllegalArgumentException("El nombre de quien recibe es muy largo.");
        }

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                RouteStatus status = routeDAO.lockRoute(connection, routeId);
                requireStatus(status, RouteStatus.IN_TRANSIT, "registrar entregas en");

                LocalDateTime now = now();

                // la parada debe ser de esta ruta y no estar entregada
                if (!routeDAO.markDelivered(connection, routeId, saleId, now, receiver, clean(notes))) {
                    throw new IllegalStateException(
                            "Ese pedido no esta en la ruta o ya fue entregado.");
                }

                // la venta pasa de En Transito a Entregada
                if (!dispatchDAO.updateSaleStatus(connection, saleId,
                        SaleStatus.IN_TRANSIT, SaleStatus.DELIVERED)) {
                    throw new IllegalStateException("La venta no estaba En Transito.");
                }

                // si ya no queda ninguno por entregar, la ruta termina
                boolean completed = routeDAO.countPending(connection, routeId) == 0;
                if (completed) {
                    routeDAO.updateStatus(connection, routeId, RouteStatus.COMPLETED, null, now);
                }

                connection.commit();
                LOG.info("Entrega registrada: venta " + saleId + " de la ruta " + routeId
                        + (completed ? " (ruta completada)" : ""));
                return completed;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, "registrar entrega", e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ cancelar

    // cancela una ruta que no ha salido: sus pedidos vuelven al panel de despachos
    public int cancelRoute(int routeId) throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {
                RouteStatus status = routeDAO.lockRoute(connection, routeId);
                requireStatus(status, RouteStatus.PLANNED, "cancelar");

                int released = routeDAO.deleteStops(connection, routeId);
                routeDAO.updateStatus(connection, routeId, RouteStatus.CANCELLED, null, null);

                connection.commit();
                LOG.info("Ruta " + routeId + " cancelada; " + released + " pedido(s) vuelven al panel");
                return released;

            } catch (SQLException | RuntimeException e) {
                rollback(connection, "cancelar ruta", e);
                throw e;
            }
        }
    }

    // ------------------------------------------------------------ ayudas

    // revisa los datos de la ruta antes de tocar la base de datos
    void validateRouteRequest(String name, List<Integer> saleIds, LocalDateTime estimatedDeparture,
            LocalDateTime estimatedArrival, User user) {

        if (user == null) {
            throw new IllegalArgumentException("No hay un usuario en la sesion.");
        }
        if (name == null) {
            throw new IllegalArgumentException("El nombre de la ruta es obligatorio.");
        }
        if (name.length() > MAX_ROUTE_NAME) {
            throw new IllegalArgumentException("El nombre de la ruta es muy largo.");
        }
        if (saleIds == null || saleIds.isEmpty()) {
            throw new IllegalArgumentException("Debe escoger al menos un pedido.");
        }
        Set<Integer> seen = new HashSet<>();
        for (Integer id : saleIds) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException("Hay un ID de venta no valido.");
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("La venta con ID " + id + " esta repetida.");
            }
        }
        if (estimatedDeparture != null && estimatedArrival != null
                && !estimatedArrival.isAfter(estimatedDeparture)) {
            throw new IllegalArgumentException("La llegada estimada debe ser despues de la salida.");
        }
    }

    // suma la carga de los pedidos
    BigDecimal totalLoad(List<DispatchOrder> orders) {
        BigDecimal load = BigDecimal.ZERO;
        for (DispatchOrder order : orders) {
            load = load.add(order.load() == null ? BigDecimal.ZERO : order.load());
        }
        return load;
    }

    // revisa que la ruta exista y este en el estado que se necesita
    void requireStatus(RouteStatus actual, RouteStatus expected, String action) {
        if (actual == null) {
            throw new IllegalArgumentException("No existe una ruta con ese ID.");
        }
        if (actual != expected) {
            throw new IllegalStateException("No se puede " + action + " la ruta porque esta "
                    + actual.getDbValue() + ". Debe estar " + expected.getDbValue() + ".");
        }
    }

    // deshace la operacion y lo anota en el diario
    private void rollback(Connection connection, String action, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo hacer rollback al " + action, e);
        }
        LOG.log(Level.WARNING, "No se pudo " + action + ": " + cause.getMessage(), cause);
    }

    // quita espacios de sobra; si queda vacio devuelve null
    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        return trimmed.isEmpty() ? null : trimmed;
    }

    // fecha y hora de ahora, sin milisegundos
    private LocalDateTime now() {
        return LocalDateTime.now(clock).withNano(0);
    }
}
