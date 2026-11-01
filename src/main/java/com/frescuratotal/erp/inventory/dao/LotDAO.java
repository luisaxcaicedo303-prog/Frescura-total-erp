
package com.frescuratotal.erp.inventory.dao;

/**
 *
 * @author LUISA CAICEDO
 */

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LotDAO {

    private static final String SELECT_ALL =
            "SELECT * FROM lotes_inventario";

    // REGISTRAR LOTE Y VALIDAR CAPACIDAD DEL ESTANTE
    public int insert(Lot lot) throws SQLException {

        if (lot == null) {
            throw new IllegalArgumentException("El lote no puede ser null.");
        }

        if (lot.getLotNumber() == null || lot.getLotNumber().isBlank()) {
            lot.setLotNumber(generateLotNumber());
        }

        LocalDateTime entryDate = lot.getEntryDate() != null
                ? lot.getEntryDate()
                : LocalDateTime.now();

        lot.setEntryDate(entryDate);
        lot.setOccupiedPositions(1);

        if (lot.getShelfId() <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un estante válido.");
        }

        String sqlShelf = "SELECT e.codigo AS estante_codigo, "
                + "e.capacidad_posiciones, "
                + "p.codigo AS pasillo_codigo "
                + "FROM estantes_bodega e "
                + "INNER JOIN pasillos_bodega p "
                + "ON e.id_pasillo = p.id_pasillo "
                + "INNER JOIN secciones_bodega s "
                + "ON p.id_seccion = s.id_seccion "
                + "WHERE e.id_estante = ? "
                + "AND e.activo = 1 "
                + "AND p.activo = 1 "
                + "AND s.activa = 1 "
                + "FOR UPDATE";

        String sqlOccupied = "SELECT COALESCE("
                + "SUM(posiciones_ocupadas), 0) "
                + "FROM lotes_inventario "
                + "WHERE id_estante = ? "
                + "AND cantidad > 0";

        String sqlInsert = "INSERT INTO lotes_inventario "
                + "(numero_lote, id_producto, id_proveedor, fecha_ingreso, "
                + "fecha_vencimiento, cantidad_inicial, cantidad, "
                + "precio_compra, precio_venta, pasillo, estante, "
                + "id_estante, posiciones_ocupadas, id_estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                String aisleCode;
                String shelfCode;
                int capacity;

                try (PreparedStatement statement =
                        connection.prepareStatement(sqlShelf)) {

                    statement.setInt(1, lot.getShelfId());

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "El estante seleccionado no existe "
                                    + "o se encuentra inactivo.");
                        }

                        shelfCode = resultSet.getString("estante_codigo");
                        aisleCode = resultSet.getString("pasillo_codigo");
                        capacity = resultSet.getInt("capacidad_posiciones");
                    }
                }

                int occupied = 0;

                try (PreparedStatement statement =
                        connection.prepareStatement(sqlOccupied)) {

                    statement.setInt(1, lot.getShelfId());

                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (resultSet.next()) {
                            occupied = resultSet.getInt(1);
                        }
                    }
                }

                if (occupied + lot.getOccupiedPositions() > capacity) {
                    throw new SQLException(
                            "El estante " + shelfCode
                            + " no tiene posiciones disponibles. "
                            + "Capacidad: " + capacity
                            + ", ocupadas: " + occupied + ".");
                }

                lot.setAisle(aisleCode);
                lot.setShelf(shelfCode);

                validate(lot);

                try (PreparedStatement statement =
                        connection.prepareStatement(
                                sqlInsert, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, lot.getLotNumber());
                    statement.setInt(2, lot.getProductId());
                    statement.setInt(3, lot.getSupplierId());
                    statement.setTimestamp(
                            4, Timestamp.valueOf(entryDate));
                    statement.setObject(5, lot.getExpirationDate());
                    statement.setBigDecimal(6, lot.getInitialQuantity());
                    statement.setBigDecimal(7, lot.getQuantity());
                    statement.setBigDecimal(8, lot.getPurchasePrice());
                    statement.setBigDecimal(9, lot.getSalePrice());
                    statement.setString(10, lot.getAisle());
                    statement.setString(11, lot.getShelf());
                    statement.setInt(12, lot.getShelfId());
                    statement.setInt(13, lot.getOccupiedPositions());
                    statement.setInt(14, lot.getStatus().getId());

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (keys.next()) {
                            int generatedId = keys.getInt(1);
                            lot.setId(generatedId);

                            connection.commit();
                            return generatedId;
                        }
                    }
                }

                throw new SQLException(
                        "No se pudo obtener el ID del lote insertado.");

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // CONSULTAR TODOS LOS LOTES
    public List<Lot> findAll() throws SQLException {

        String sql = SELECT_ALL + " ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                lots.add(mapRow(resultSet));
            }
        }

        return lots;
    }

    // BUSCAR LOTE POR ID
    public Lot findById(int id) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // BUSCAR Y BLOQUEAR LOTE DENTRO DE UNA TRANSACCION
    public Lot findByIdForUpdate(Connection connection, int id)
            throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        if (id <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = SELECT_ALL + " WHERE id_lote = ? FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // BUSCAR LOTE POR NUMERO
    public Lot findByLotNumber(String lotNumber) throws SQLException {

        if (lotNumber == null || lotNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "El numero de lote no puede estar vacio.");
        }

        String sql = SELECT_ALL + " WHERE numero_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, lotNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }

        return null;
    }

    // BUSCAR LOTES POR ESTADO
    public List<Lot> findByStatus(LotStatus status) throws SQLException {

        if (status == null) {
            throw new IllegalArgumentException("El estado del lote no puede ser null.");
        }

        String sql = SELECT_ALL
                + " WHERE id_estado = ? ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, status.getId());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // LOTES PENDIENTES DE INSPECCION
    public List<Lot> findPendingInspection() throws SQLException {

        String sql = "SELECT li.* "
                + "FROM lotes_inventario li "
                + "WHERE li.id_estado = ? "
                + "AND EXISTS ("
                + "    SELECT 1 "
                + "    FROM registro_cuarentena rc "
                + "    WHERE rc.id_lote = li.id_lote "
                + "    AND rc.resuelta = FALSE"
                + ") "
                + "ORDER BY li.fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, LotStatus.IN_QUARANTINE.getId());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // ACTUALIZAR ESTADO
    public boolean updateStatus(int lotId, LotStatus status) throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return updateStatus(connection, lotId, status);
        }
    }

    // ACTUALIZAR ESTADO CON CONEXION EXISTENTE
    public boolean updateStatus(Connection connection, int lotId, LotStatus status)
            throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        if (status == null) {
            throw new IllegalArgumentException("El estado del lote no puede ser null.");
        }

        String sql = "UPDATE lotes_inventario SET id_estado = ? WHERE id_lote = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, status.getId());
            statement.setInt(2, lotId);

            return statement.executeUpdate() > 0;
        }
    }

    // ACTUALIZAR ESTADO SOLO SI EL LOTE SIGUE SIENDO ELEGIBLE
    /**
     * Actualiza el estado de un lote únicamente si todavía
     * se encuentra en AVAILABLE o NEAR_EXPIRY.
     *
     * Evita sobrescribir cambios realizados por el inspector
     * o reactivar lotes vencidos o rechazados.
     *
     * @param lotId identificador del lote
     * @param newStatus nuevo estado
     * @return true si se actualizó el registro
     * @throws SQLException si ocurre un error de base de datos
     */
    public boolean updateStatusIfEligible(
            int lotId,
            LotStatus newStatus) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del lote no es válido."
            );
        }

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "El nuevo estado no puede ser nulo."
            );
        }

        String sql = "UPDATE lotes_inventario "
                + "SET id_estado = ? "
                + "WHERE id_lote = ? "
                + "AND id_estado IN (?, ?)";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, newStatus.getId());
            statement.setInt(2, lotId);
            statement.setInt(3, LotStatus.AVAILABLE.getId());
            statement.setInt(4, LotStatus.NEAR_EXPIRY.getId());

            return statement.executeUpdate() == 1;
        }
    }

    // DEJAR EXISTENCIAS EN CERO
    public boolean setQuantityZero(Connection connection, int lotId)
            throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        if (lotId <= 0) {
            throw new IllegalArgumentException("El ID del lote debe ser valido.");
        }

        String sql = "UPDATE lotes_inventario SET cantidad = 0 WHERE id_lote = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            return statement.executeUpdate() > 0;
        }
    }

    // BUSCAR LOTES POR UBICACION
    public List<Lot> findByLocation(String aisle, String shelf)
            throws SQLException {

        if (aisle == null || aisle.isBlank()
                || shelf == null || shelf.isBlank()) {
            throw new IllegalArgumentException(
                    "El pasillo y el estante son obligatorios.");
        }

        String sql = SELECT_ALL
                + " WHERE pasillo = ? AND estante = ?"
                + " AND cantidad > 0"
                + " ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, aisle);
            statement.setString(2, shelf);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // PROVEEDOR DE CADA LOTE CON EXISTENCIAS EN UNA UBICACION (UNA SOLA CONSULTA)
    public Map<Integer, String> findSupplierNamesByLocation(
            String aisle,
            String shelf) throws SQLException {

        if (aisle == null || aisle.isBlank()
                || shelf == null || shelf.isBlank()) {
            throw new IllegalArgumentException(
                    "El pasillo y el estante son obligatorios.");
        }

        String sql = "SELECT li.id_lote, p.nombre "
                + "FROM lotes_inventario li "
                + "INNER JOIN proveedores p "
                + "ON li.id_proveedor = p.id_proveedor "
                + "WHERE li.pasillo = ? AND li.estante = ? "
                + "AND li.cantidad > 0";

        Map<Integer, String> suppliers = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, aisle);
            statement.setString(2, shelf);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    suppliers.put(resultSet.getInt("id_lote"),
                            resultSet.getString("nombre"));
                }
            }
        }

        return suppliers;
    }

    // BUSCAR LOTES CON EXISTENCIAS POR NOMBRE DE PRODUCTO
    public List<Lot> findWithStockByProductName(String productName)
            throws SQLException {

        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del producto no puede estar vacio.");
        }

        String sql = "SELECT li.* "
                + "FROM lotes_inventario li "
                + "INNER JOIN productos p "
                + "ON li.id_producto = p.id_producto "
                + "WHERE p.nombre LIKE ? "
                + "AND li.cantidad > 0 "
                + "ORDER BY li.fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "%" + productName.trim() + "%");

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // CONSULTAR PROVEEDOR ASOCIADO A UN LOTE
    public String findSupplierByLot(int lotId) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        String sql = "SELECT p.nombre "
                + "FROM proveedores p "
                + "INNER JOIN lotes_inventario li "
                + "ON p.id_proveedor = li.id_proveedor "
                + "WHERE li.id_lote = ?";

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getString("nombre");
                }
            }
        }

        return null;
    }

    // CONSULTAR CLIENTES QUE RECIBIERON PRODUCTOS DE UN LOTE
    public List<String> findCustomersByLot(int lotId)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        // Una fila por venta: cliente, numero de venta, fecha, cantidad y estado.
        // Se excluyen las ventas canceladas (estado 5).
        String sql = "SELECT c.nombre, c.documento, v.numero_venta, "
                + "v.fecha_venta, dv.cantidad_vendida, ev.nombre AS estado_venta "
                + "FROM clientes c "
                + "INNER JOIN ventas v ON c.id_cliente = v.id_cliente "
                + "INNER JOIN detalles_venta dv ON v.id_venta = dv.id_venta "
                + "INNER JOIN estados_venta ev ON v.id_estado = ev.id_estado "
                + "WHERE dv.id_lote = ? "
                + "AND v.id_estado <> 5 "
                + "ORDER BY v.fecha_venta ASC, c.nombre ASC";

        List<String> customers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, lotId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {

                    String name = resultSet.getString("nombre");
                    String document = resultSet.getString("documento");
                    String saleNumber = resultSet.getString("numero_venta");
                    Timestamp saleDate = resultSet.getTimestamp("fecha_venta");
                    BigDecimal soldQuantity =
                            resultSet.getBigDecimal("cantidad_vendida");
                    String saleStatus = resultSet.getString("estado_venta");

                    customers.add(name + " (" + document + ")"
                            + " | Venta " + saleNumber
                            + " | " + (saleDate == null
                                    ? "-"
                                    : saleDate.toLocalDateTime().toLocalDate())
                            + " | Cantidad: "
                            + soldQuantity.stripTrailingZeros().toPlainString()
                            + " | Estado: " + saleStatus);
                }
            }
        }

        return customers;
    }

    // CONSULTAR LOTES PROXIMOS A VENCER CON EXISTENCIAS
    public List<Lot> findLotsNearExpiration() throws SQLException {

        // Se usa la fecha de Java (no CURDATE) para que toda la aplicacion
        // trabaje con el mismo reloj que el proceso diario de vencimientos.
        LocalDate today = LocalDate.now();

        String sql = SELECT_ALL
                + " WHERE fecha_vencimiento BETWEEN ? AND ? "
                + "AND cantidad > 0 "
                + "AND id_estado IN (?, ?) "
                + "ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setDate(1, Date.valueOf(today));
            statement.setDate(2, Date.valueOf(today.plusDays(7)));
            statement.setInt(3, LotStatus.AVAILABLE.getId());
            statement.setInt(4, LotStatus.NEAR_EXPIRY.getId());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    lots.add(mapRow(resultSet));
                }
            }
        }

        return lots;
    }

    // CONSULTAR LOTES QUE TODAVIA TIENEN EXISTENCIAS
    public List<Lot> findLotsWithRemainingQuantity() throws SQLException {

        String sql = SELECT_ALL
                + " WHERE cantidad > 0 "
                + "ORDER BY fecha_vencimiento ASC";

        List<Lot> lots = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                lots.add(mapRow(resultSet));
            }
        }

        return lots;
    }

    // DESCONTAR EXISTENCIAS PARA VENTAS
    public boolean decreaseQuantity(int lotId, BigDecimal quantity)
            throws SQLException {

        try (Connection connection = DatabaseConnection.getInstance().getConnection()) {
            return decreaseQuantity(connection, lotId, quantity);
        }
    }

    // DESCONTAR EXISTENCIAS PARA VENTAS CON CONEXION EXISTENTE
    public boolean decreaseQuantity(Connection connection, int lotId, BigDecimal quantity)
            throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException("La conexion no puede ser null.");
        }

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad a descontar debe ser mayor que cero.");
        }

        validateDecimal(quantity, "La cantidad a descontar");

        String sql = "UPDATE lotes_inventario "
                + "SET cantidad = cantidad - ? "
                + "WHERE id_lote = ? "
                + "AND cantidad >= ? "
                + "AND id_estado IN (?, ?) "
                + "AND fecha_vencimiento >= ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, quantity);
            statement.setInt(2, lotId);
            statement.setBigDecimal(3, quantity);
            statement.setInt(4, LotStatus.AVAILABLE.getId());
            statement.setInt(5, LotStatus.NEAR_EXPIRY.getId());
            statement.setDate(6, Date.valueOf(LocalDate.now()));

            return statement.executeUpdate() > 0;
        }
    }

    // DESCONTAR EXISTENCIAS POR MERMA
    // Permite lotes vencidos, pero no lotes en cuarentena o rechazados.
    public boolean decreaseQuantityForWaste(
            Connection connection,
            int lotId,
            BigDecimal quantity) throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException(
                    "La conexion no puede ser null.");
        }

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad de merma debe ser mayor que cero.");
        }

        validateDecimal(quantity, "La cantidad de merma");

        String sql = "UPDATE lotes_inventario "
                + "SET cantidad = cantidad - ? "
                + "WHERE id_lote = ? "
                + "AND cantidad >= ? "
                + "AND id_estado IN (?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, quantity);
            statement.setInt(2, lotId);
            statement.setBigDecimal(3, quantity);
            statement.setInt(4, LotStatus.AVAILABLE.getId());
            statement.setInt(5, LotStatus.NEAR_EXPIRY.getId());
            statement.setInt(6, LotStatus.EXPIRED.getId());

            return statement.executeUpdate() == 1;
        }
    }

    // =========================================================
    // CONSULTAS DE UBICACION DE BODEGA
    // =========================================================

    /**
     * Busca la sección de bodega que corresponde a una categoría.
     *
     * La categoría del producto debe coincidir con el nombre
     * de la sección de almacenamiento.
     */
    public Map<Integer, String> findSectionByCategory(String categoryName)
            throws SQLException {

        if (categoryName == null || categoryName.isBlank()) {
            throw new IllegalArgumentException(
                    "La categoría del producto es obligatoria.");
        }

        String sql = "SELECT id_seccion, nombre "
                + "FROM secciones_bodega "
                + "WHERE activa = 1 "
                + "AND LOWER(TRIM(nombre)) = LOWER(TRIM(?))";

        Map<Integer, String> section = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, categoryName.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    section.put(
                            resultSet.getInt("id_seccion"),
                            resultSet.getString("nombre")
                    );
                }
            }
        }

        return section;
    }

    /**
     * Consulta los pasillos activos de una sección.
     *
     * Retorna el ID del pasillo y su código.
     */
    public Map<Integer, String> findAislesBySection(int sectionId)
            throws SQLException {

        if (sectionId <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar una sección válida.");
        }

        String sql = "SELECT id_pasillo, codigo "
                + "FROM pasillos_bodega "
                + "WHERE id_seccion = ? "
                + "AND activo = 1 "
                + "ORDER BY codigo ASC";

        Map<Integer, String> aisles = new LinkedHashMap<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sectionId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    aisles.put(
                            resultSet.getInt("id_pasillo"),
                            resultSet.getString("codigo")
                    );
                }
            }
        }

        return aisles;
    }

    /**
     * Consulta los estantes activos de un pasillo.
     *
     * Incluye capacidad, posiciones ocupadas y posiciones disponibles.
     * Los estantes con mayor disponibilidad aparecen primero.
     */
    public List<Map<String, Object>> findShelvesByAisle(int aisleId)
            throws SQLException {

        if (aisleId <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un pasillo válido.");
        }

        String sql = "SELECT e.id_estante, "
                + "e.codigo, "
                + "e.nombre, "
                + "e.capacidad_posiciones, "
                + "COALESCE(SUM(l.posiciones_ocupadas), 0) "
                + "AS posiciones_ocupadas, "
                + "(e.capacidad_posiciones - "
                + "COALESCE(SUM(l.posiciones_ocupadas), 0)) "
                + "AS posiciones_disponibles "
                + "FROM estantes_bodega e "
                + "LEFT JOIN lotes_inventario l "
                + "ON e.id_estante = l.id_estante "
                + "AND l.cantidad > 0 "
                + "WHERE e.id_pasillo = ? "
                + "AND e.activo = 1 "
                + "GROUP BY e.id_estante, e.codigo, e.nombre, "
                + "e.capacidad_posiciones "
                + "HAVING posiciones_disponibles > 0 "
                + "ORDER BY posiciones_disponibles DESC, e.codigo ASC";

        List<Map<String, Object>> shelves = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getInstance().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, aisleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {

                    Map<String, Object> shelf = new LinkedHashMap<>();

                    shelf.put("id_estante",
                            resultSet.getInt("id_estante"));

                    shelf.put("codigo",
                            resultSet.getString("codigo"));

                    shelf.put("nombre",
                            resultSet.getString("nombre"));

                    shelf.put("capacidad_posiciones",
                            resultSet.getInt("capacidad_posiciones"));

                    shelf.put("posiciones_ocupadas",
                            resultSet.getInt("posiciones_ocupadas"));

                    shelf.put("posiciones_disponibles",
                            resultSet.getInt("posiciones_disponibles"));

                    shelves.add(shelf);
                }
            }
        }

        return shelves;
    }

    // GENERAR CODIGO UNICO DE LOTE
    private String generateLotNumber() {

        String year = String.valueOf(LocalDate.now().getYear());
        String uniqueCode = UUID.randomUUID().toString()
                .substring(0, 8)
                .toUpperCase();

        return "LOT-" + year + "-" + uniqueCode;
    }

    // VALIDAR DATOS DEL LOTE
    private void validate(Lot lot) {

        if (lot == null) {
            throw new IllegalArgumentException("El lote no puede ser null.");
        }

        if (lot.getLotNumber() == null || lot.getLotNumber().isBlank()
                || lot.getLotNumber().length() > 50) {
            throw new IllegalArgumentException(
                    "El numero de lote es obligatorio y no debe superar 50 caracteres.");
        }

        if (lot.getProductId() <= 0 || lot.getSupplierId() <= 0) {
            throw new IllegalArgumentException(
                    "El producto y el proveedor deben tener IDs validos.");
        }

        if (lot.getEntryDate() == null) {
            throw new IllegalArgumentException(
                    "La fecha de ingreso es obligatoria.");
        }

        if (lot.getExpirationDate() == null) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento es obligatoria.");
        }

        if (lot.getExpirationDate().isBefore(lot.getEntryDate().toLocalDate())) {
            throw new IllegalArgumentException(
                    "La fecha de vencimiento no puede ser anterior a la fecha de ingreso.");
        }

        if (lot.getStatus() == null) {
            throw new IllegalArgumentException(
                    "El estado del lote es obligatorio.");
        }

        if (lot.getInitialQuantity() == null || lot.getQuantity() == null
                || lot.getInitialQuantity().signum() <= 0
                || lot.getQuantity().signum() < 0
                || lot.getQuantity().compareTo(lot.getInitialQuantity()) > 0) {
            throw new IllegalArgumentException(
                    "Las cantidades del lote no son validas.");
        }

        if (lot.getQuantity().compareTo(lot.getInitialQuantity()) != 0) {
            throw new IllegalArgumentException(
                    "La cantidad actual debe ser igual a la cantidad inicial al registrar un lote nuevo.");
        }

        validateDecimal(lot.getInitialQuantity(), "La cantidad inicial");
        validateDecimal(lot.getQuantity(), "La cantidad actual");

        if (lot.getPurchasePrice() == null || lot.getSalePrice() == null
                || lot.getPurchasePrice().signum() < 0
                || lot.getSalePrice().signum() < 0) {
            throw new IllegalArgumentException(
                    "Los precios no pueden ser null ni negativos.");
        }

        validateDecimal(lot.getPurchasePrice(), "El precio de compra");
        validateDecimal(lot.getSalePrice(), "El precio de venta");

        if (lot.getSalePrice().compareTo(lot.getPurchasePrice()) < 0) {
            throw new IllegalArgumentException(
                    "El precio de venta no puede ser menor que el precio de compra.");
        }

        if (lot.getAisle() != null && lot.getAisle().length() > 50) {
            throw new IllegalArgumentException(
                    "El pasillo no debe superar 50 caracteres.");
        }

        if (lot.getShelf() != null && lot.getShelf().length() > 50) {
            throw new IllegalArgumentException(
                    "El estante no debe superar 50 caracteres.");
        }

        if (lot.getShelfId() <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un estante válido.");
        }

        if (lot.getOccupiedPositions() != 1) {
            throw new IllegalArgumentException(
                    "Un lote nuevo debe ocupar una posición.");
        }
    }

    // VALIDAR VALORES DECIMAL(10,2)
    private void validateDecimal(BigDecimal value, String fieldName) {

        if (value == null) {
            throw new IllegalArgumentException(
                    fieldName + " no puede ser null.");
        }

        if (value.stripTrailingZeros().scale() > 2
                || value.abs().compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException(
                    fieldName + " debe tener máximo 8 enteros y 2 decimales.");
        }
    }

    // CONVERTIR FILA DE BASE DE DATOS A OBJETO LOT
    private Lot mapRow(ResultSet resultSet) throws SQLException {

        Lot lot = new Lot();

        lot.setId(resultSet.getInt("id_lote"));
        lot.setLotNumber(resultSet.getString("numero_lote"));
        lot.setProductId(resultSet.getInt("id_producto"));
        lot.setSupplierId(resultSet.getInt("id_proveedor"));

        Timestamp entryTimestamp = resultSet.getTimestamp("fecha_ingreso");
        if (entryTimestamp != null) {
            lot.setEntryDate(entryTimestamp.toLocalDateTime());
        }

        Date expiration = resultSet.getDate("fecha_vencimiento");
        if (expiration != null) {
            lot.setExpirationDate(expiration.toLocalDate());
        }

        lot.setInitialQuantity(resultSet.getBigDecimal("cantidad_inicial"));
        lot.setQuantity(resultSet.getBigDecimal("cantidad"));
        lot.setPurchasePrice(resultSet.getBigDecimal("precio_compra"));
        lot.setSalePrice(resultSet.getBigDecimal("precio_venta"));
        lot.setAisle(resultSet.getString("pasillo"));
        lot.setShelf(resultSet.getString("estante"));

        lot.setShelfId(resultSet.getInt("id_estante"));
        lot.setOccupiedPositions(
                resultSet.getInt("posiciones_ocupadas"));

        lot.setStatus(LotStatus.fromId(resultSet.getInt("id_estado")));

        return lot;
    }
}