

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.service;

/**
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.ProductDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Servicio encargado de coordinar las operaciones principales
 * del inventario, las reglas de recepción de mercancía
 * y las consultas de trazabilidad.
 */
public class InventoryService {

    private final LotDAO lotDAO;
    private final ProductDAO productDAO;

    public InventoryService() {
        this(new LotDAO(), new ProductDAO());
    }

    public InventoryService(LotDAO lotDAO, ProductDAO productDAO) {
        this.lotDAO = Objects.requireNonNull(lotDAO);
        this.productDAO = Objects.requireNonNull(productDAO);
    }

    /**
     * Registra la recepción de un lote de mercancía.
     *
     * Valida la existencia del producto y comprueba que
     * el proveedor esté activo y asociado al producto.
     *
     * @param lot lote recibido
     * @throws SQLException si ocurre un error de base de datos
     * @throws IllegalArgumentException si los datos son inválidos
     */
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

        // Verificar que el producto exista.
        if (productDAO.findById(lot.getProductId()) == null) {
            throw new IllegalArgumentException(
                    "El producto indicado no existe."
            );
        }

        // Verificar que el proveedor esté activo
        // y relacionado con el producto.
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

        // Determinar el estado inicial del lote.
        lot.setStatus(calculateInitialStatus(lot));

        // Registrar el lote.
        lotDAO.insert(lot);
    }

    /**
     * Determina el estado inicial según la fecha de vencimiento.
     *
     * @param lot lote que se desea evaluar
     * @return estado correspondiente
     */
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

    /**
     * Consulta el proveedor asociado a un lote.
     *
     * @param lotId identificador del lote
     * @return nombre del proveedor
     * @throws SQLException si ocurre un error de base de datos
     */
    public String findSupplierByLot(int lotId) throws SQLException {
        return lotDAO.findSupplierByLot(lotId);
    }

    /**
     * Consulta los clientes que recibieron productos
     * provenientes de un lote.
     *
     * @param lotId identificador del lote
     * @return lista de clientes relacionados con el lote
     * @throws SQLException si ocurre un error de base de datos
     */
    public List<String> findCustomersByLot(int lotId) throws SQLException {
        return lotDAO.findCustomersByLot(lotId);
    }

    /**
     * Consulta los lotes que todavía tienen existencias.
     *
     * Incluye lotes disponibles, próximos a vencer,
     * vencidos o en otros estados que conserven cantidad.
     *
     * @return lista de lotes con cantidad restante
     * @throws SQLException si ocurre un error de base de datos
     */
    public List<Lot> findLotsWithRemainingQuantity() throws SQLException {
        return lotDAO.findLotsWithRemainingQuantity();
    }

    /**
     * Consulta los lotes cuya fecha de vencimiento
     * está dentro de los próximos siete días.
     *
     * @return lista de lotes próximos a vencer
     * @throws SQLException si ocurre un error de base de datos
     */
    public List<Lot> findLotsNearExpiration() throws SQLException {
        return lotDAO.findLotsNearExpiration();
    }

    /**
     * Consulta los lotes almacenados en una ubicación específica.
     *
     * @param aisle pasillo
     * @param shelf estante
     * @return lista de lotes encontrados
     * @throws SQLException si ocurre un error de base de datos
     */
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
}
