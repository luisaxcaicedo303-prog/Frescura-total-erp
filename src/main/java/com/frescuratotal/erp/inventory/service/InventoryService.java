
package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.ProductDAO;
import com.frescuratotal.erp.inventory.dao.LotTraceabilityDAO;
import com.frescuratotal.erp.inventory.dao.QuarantineRecordDAO;
import com.frescuratotal.erp.inventory.dao.WarehouseLocationDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotSale;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.Product;
import com.frescuratotal.erp.inventory.model.QuarantineRecord;
import com.frescuratotal.erp.inventory.model.ShelfAvailability;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;
import com.frescuratotal.erp.common.AppLogger;

/**
 * PROCESO: Reune las reglas principales del inventario: recibir mercancia
 * validando los datos y consultar lotes, ubicaciones y trazabilidad.
 *
 * @author LUISA CAICEDO
 */
public class InventoryService {

    private static final Logger LOG =
            AppLogger.get(InventoryService.class);

    private final LotDAO lotDAO;
    private final ProductDAO productDAO;
    private final QuarantineRecordDAO quarantineDAO;
    private final WarehouseLocationDAO locationDAO;
    private final LotTraceabilityDAO traceabilityDAO;

    public InventoryService() {
        this(new LotDAO(), new ProductDAO(), new QuarantineRecordDAO(),
                new WarehouseLocationDAO());
    }

    public InventoryService(LotDAO lotDAO, ProductDAO productDAO) {
        this(lotDAO, productDAO, new QuarantineRecordDAO(),
                new WarehouseLocationDAO());
    }

    public InventoryService(LotDAO lotDAO, ProductDAO productDAO,
            QuarantineRecordDAO quarantineDAO) {
        this(lotDAO, productDAO, quarantineDAO, new WarehouseLocationDAO());
    }

    public InventoryService(LotDAO lotDAO, ProductDAO productDAO,
            QuarantineRecordDAO quarantineDAO,
            WarehouseLocationDAO locationDAO) {
        this(lotDAO, productDAO, quarantineDAO, locationDAO,
                new LotTraceabilityDAO());
    }

    public InventoryService(LotDAO lotDAO, ProductDAO productDAO,
            QuarantineRecordDAO quarantineDAO,
            WarehouseLocationDAO locationDAO,
            LotTraceabilityDAO traceabilityDAO) {

        this.lotDAO = Objects.requireNonNull(lotDAO);
        this.productDAO = Objects.requireNonNull(productDAO);
        this.quarantineDAO = Objects.requireNonNull(quarantineDAO);
        this.locationDAO = Objects.requireNonNull(locationDAO);
        this.traceabilityDAO = Objects.requireNonNull(traceabilityDAO);
    }

    // Registra la recepcion de un lote de mercancia.
    public void receiveLot(Lot lot) throws SQLException {

        if (lot == null) {
            throw new IllegalArgumentException(
                    "El lote no puede ser nulo."
            );
        }

        if (lot.getProductId() <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un producto válido."
            );
        }

        if (lot.getSupplierId() <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un proveedor válido."
            );
        }

        if (productDAO.findById(lot.getProductId()) == null) {
            throw new IllegalArgumentException(
                    "El producto indicado no existe."
            );
        }

        if (!productDAO.existsActiveSupplierProduct(
                lot.getSupplierId(),
                lot.getProductId())) {

            throw new IllegalArgumentException(
                    "El proveedor no existe, está inactivo "
                    + "o no está asociado al producto seleccionado."
            );
        }

        if (lot.getExpirationDate() == null) {
            throw new IllegalArgumentException(
                    "El lote debe tener una fecha de vencimiento."
            );
        }

        lot.setStatus(calculateInitialStatus(lot));

        lotDAO.insert(lot);
        LOG.info("Lote recibido: " + lot.getLotNumber()
                + " del proveedor " + lot.getSupplierId());
    }

    // Determina el estado inicial segun la fecha de vencimiento.
    public LotStatus calculateInitialStatus(Lot lot) {

        if (lot == null) {
            throw new IllegalArgumentException(
                    "El lote no puede ser nulo."
            );
        }

        if (lot.getExpirationDate() == null) {
            throw new IllegalArgumentException(
                    "El lote debe tener una fecha de vencimiento."
            );
        }

        if (lot.isExpired()) {
            return LotStatus.EXPIRED;
        }

        if (lot.isNearExpiry()) {
            return LotStatus.NEAR_EXPIRY;
        }

        return LotStatus.AVAILABLE;
    }

    // Consulta el proveedor asociado a un lote.
    public String findSupplierByLot(int lotId) throws SQLException {
        return traceabilityDAO.findSupplierByLot(lotId);
    }

    // Consulta los clientes que recibieron productos provenientes de un lote.
    public List<LotSale> findSalesByLot(int lotId) throws SQLException {
        return traceabilityDAO.findSalesByLot(lotId);
    }

    // Consulta los lotes que todavia tienen existencias.
    public List<Lot> findLotsWithRemainingQuantity() throws SQLException {
        return lotDAO.findLotsWithRemainingQuantity();
    }

    // Consulta los lotes proximos a vencer.
    public List<Lot> findLotsNearExpiration() throws SQLException {
        return lotDAO.findLotsNearExpiration();
    }

    // Consulta los lotes almacenados en una ubicacion especifica.
    public List<Lot> findLotsByLocation(
            String aisle,
            String shelf) throws SQLException {

        if (aisle == null || aisle.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe indicar un pasillo válido."
            );
        }

        if (shelf == null || shelf.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe indicar un estante válido."
            );
        }

        return lotDAO.findByLocation(
                aisle.trim(),
                shelf.trim()
        );
    }

    // Proveedor de cada lote con existencias en una ubicacion, obtenido con una sola
    // consulta.
    public Map<Integer, String> findSupplierNamesByLocation(
            String aisle,
            String shelf) throws SQLException {

        return traceabilityDAO.findSupplierNamesByLocation(aisle, shelf);
    }

    // Consulta los lotes con existencias de los productos cuyo nombre contiene el
    // texto indicado.
    public List<Lot> findLotsByProductName(String productName)
            throws SQLException {

        if (productName == null || productName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe indicar el nombre del producto."
            );
        }

        return lotDAO.findWithStockByProductName(productName.trim());
    }

    // ---------- consultas que usa el menu de consola ----------

    public List<Lot> findAllLots() throws SQLException {
        return lotDAO.findAll();
    }

    public Lot findLotById(int lotId) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido."
            );
        }

        Lot lot = lotDAO.findById(lotId);

        if (lot == null) {
            throw new IllegalArgumentException(
                    "No existe el lote con id " + lotId + "."
            );
        }

        return lot;
    }

    // Busca un lote usando su ID o su numero de lote.
    public Lot findLotByIdentifier(String identifier) throws SQLException {

        if (identifier == null || identifier.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe indicar el ID o numero del lote."
            );
        }

        String value = identifier.trim();
        Lot lot;

        try {
            int lotId = Integer.parseInt(value);

            if (lotId <= 0) {
                throw new IllegalArgumentException(
                        "El ID del lote debe ser mayor que cero."
                );
            }

            lot = lotDAO.findById(lotId);

        } catch (NumberFormatException e) {
            lot = lotDAO.findByLotNumber(value);
        }

        if (lot == null) {
            throw new IllegalArgumentException(
                    "No existe un lote con el identificador: " + value
            );
        }

        return lot;
    }

    // Consulta el registro activo de cuarentena de un lote.
    public QuarantineRecord findActiveQuarantineByLot(int lotId)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido."
            );
        }

        return quarantineDAO.findActiveByLotId(lotId);
    }

    public List<Lot> findExpiredLotsWithStock() throws SQLException {

        List<Lot> result = new ArrayList<>();

        for (Lot lot : lotDAO.findByStatus(LotStatus.EXPIRED)) {
            if (lot.getQuantity() != null
                    && lot.getQuantity().signum() > 0) {
                result.add(lot);
            }
        }

        return result;
    }

    // Proveedores activos que suministran un producto (id -> nombre).
    public Map<Integer, String> findSuppliersByProduct(int productId)
            throws SQLException {

        if (productId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del producto debe ser valido."
            );
        }

        if (productDAO.findById(productId) == null) {
            throw new IllegalArgumentException(
                    "El producto indicado no existe."
            );
        }

        return productDAO.findActiveSuppliersByProduct(productId);
    }

    // Consulta la categoria de un producto para recomendar su seccion de
    // almacenamiento.
    public String findProductCategory(int productId) throws SQLException {

        if (productId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del producto debe ser valido."
            );
        }

        if (productDAO.findById(productId) == null) {
            throw new IllegalArgumentException(
                    "El producto indicado no existe."
            );
        }

        return productDAO.findCategoryNameByProduct(productId);
    }

    // =========================================================
    // CONSULTAS DE UBICACION DE BODEGA
    // =========================================================

    // seccion de bodega que corresponde a la categoria del producto
    public Map<Integer, String> findSectionByCategory(
            String categoryName) throws SQLException {

        if (categoryName == null || categoryName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La categoria del producto es obligatoria."
            );
        }

        return locationDAO.findSectionByCategory(categoryName.trim());
    }

    // pasillos activos de una seccion
    public Map<Integer, String> findAislesBySection(
            int sectionId) throws SQLException {

        if (sectionId <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una seccion valida."
            );
        }

        return locationDAO.findAislesBySection(sectionId);
    }

    // estantes con espacio libre de un pasillo
    public List<ShelfAvailability> findShelvesByAisle(
            int aisleId) throws SQLException {

        if (aisleId <= 0) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un pasillo valido."
            );
        }

        return locationDAO.findShelvesByAisle(aisleId);
    }

    // ID y nombre de cada producto.
    public Map<Integer, String> findProductNames() throws SQLException {

        Map<Integer, String> names = new HashMap<>();

        for (Product product : productDAO.findAll()) {
            names.put(product.getId(), product.getName());
        }

        return names;
    }
}
