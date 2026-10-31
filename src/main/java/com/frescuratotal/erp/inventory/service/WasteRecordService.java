
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.frescuratotal.erp.inventory.service;
/**
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.WasteRecordDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.WasteRecord;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Gestiona el registro manual de mermas de inventario.
 */
public class WasteRecordService {

    private final LotDAO lotDAO;
    private final WasteRecordDAO wasteRecordDAO;

    public WasteRecordService() {
        this(new LotDAO(), new WasteRecordDAO());
    }

    public WasteRecordService(
            LotDAO lotDAO,
            WasteRecordDAO wasteRecordDAO) {

        this.lotDAO = Objects.requireNonNull(lotDAO);
        this.wasteRecordDAO = Objects.requireNonNull(wasteRecordDAO);
    }

    /**
     * Registra una merma y descuenta las existencias
     * dentro de una única transacción.
     */
    public WasteRecord registerWaste(
            int lotId,
            BigDecimal quantity,
            String reason,
            String registeredBy) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException("Lote inválido.");
        }

        if (quantity == null
                || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad de merma debe ser mayor que cero.");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar el motivo de la merma.");
        }

        if (registeredBy == null || registeredBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar quién registra la merma.");
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Bloquear el lote durante la operación.
                Lot lot = lotDAO.findByIdForUpdate(connection, lotId);

                if (lot == null) {
                    throw new IllegalArgumentException(
                            "El lote no existe.");
                }

                if (lot.getQuantity() == null
                        || lot.getQuantity().compareTo(quantity) < 0) {
                    throw new IllegalArgumentException(
                            "La merma supera las existencias del lote.");
                }

                LotStatus status = lot.getStatus();

                if (status == null
                        || status == LotStatus.IN_QUARANTINE
                        || status == LotStatus.REJECTED) {
                    throw new IllegalArgumentException(
                            "No se puede registrar una merma "
                            + "en un lote en cuarentena o rechazado.");
                }

                // Preparar el registro de merma.
                WasteRecord record = new WasteRecord();
                record.setLotId(lotId);
                record.setQuantityLost(quantity);
                record.setReason(reason.trim());
                record.setUser(registeredBy.trim());

                // Registrar la merma.
                wasteRecordDAO.insert(connection, record);

                // Descontar existencias, incluso si el lote está vencido.
                boolean updated = lotDAO.decreaseQuantityForWaste(
                        connection, lotId, quantity);

                if (!updated) {
                    throw new SQLException(
                            "No fue posible descontar la merma. "
                            + "Verifique las existencias y el estado del lote.");
                }

                connection.commit();

                return record;

            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }
}

