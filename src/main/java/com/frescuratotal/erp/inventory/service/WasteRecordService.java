
package com.frescuratotal.erp.inventory.service;
import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.WasteRecordDAO;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.WasteRecord;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import com.frescuratotal.erp.common.AppLogger;

/**
 * PROCESO: Maneja las reglas de las mermas: registrar productos perdidos y
 * dar de baja lotes vencidos, descontando la cantidad del inventario.
 *
 * @author LUISA CAICEDO
 */
public class WasteRecordService {

    private static final Logger LOG =
            AppLogger.get(WasteRecordService.class);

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

    // Consulta todas las mermas, de la mas reciente a la mas antigua.
    public List<WasteRecord> findAllWasteRecords() throws SQLException {
        return wasteRecordDAO.findAll();
    }

    // Consulta las mermas de un lote.
    public List<WasteRecord> findWasteRecordsByLot(int lotId)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser valido.");
        }

        return wasteRecordDAO.findByLotId(lotId);
    }

    // Da de baja todo el lote vencido. Reserva el lote mientras trabaja,
    // asi siempre usa la cantidad actual y no una leida antes.
    public WasteRecord writeOffExpiredLot(int lotId, String registeredBy)
            throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException("Lote inválido.");
        }

        if (registeredBy == null || registeredBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar quién registra la merma.");
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                Lot lot = lotDAO.findByIdForUpdate(connection, lotId);

                if (lot == null) {
                    throw new IllegalArgumentException("El lote no existe.");
                }

                if (lot.getStatus() == LotStatus.IN_QUARANTINE
                        || lot.getStatus() == LotStatus.REJECTED) {
                    throw new IllegalArgumentException(
                            "No se puede dar de baja un lote en cuarentena o rechazado.");
                }

                if (lot.getStatus() != LotStatus.EXPIRED && !lot.isExpired()) {
                    throw new IllegalArgumentException(
                            "Solo se puede dar de baja un lote vencido.");
                }

                BigDecimal quantity = lot.getQuantity();

                if (quantity == null || quantity.signum() <= 0) {
                    throw new IllegalArgumentException(
                            "El lote no tiene existencias para dar de baja.");
                }

                WasteRecord record = recordWaste(connection, lotId,
                        quantity, "Producto vencido", registeredBy.trim());

                connection.commit();
                LOG.info("Merma registrada en lote " + lotId + ": "
                        + quantity + " (" + registeredBy.trim() + ")");

                return record;

            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    // Registra una merma y descuenta las existencias dentro de una unica
    // operacion completa.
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
                // Bloquear el lote durante la operacion.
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

                WasteRecord record = recordWaste(connection, lotId,
                        quantity, reason.trim(), registeredBy.trim());

                connection.commit();
                LOG.info("Merma registrada en lote " + lotId + ": "
                        + quantity + " (" + registeredBy.trim() + ")");

                return record;

            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    // Inserta el registro de merma y descuenta las existencias. Debe llamarse dentro
    // de una operacion completa ya iniciada y con el lote ya reservado.
    private WasteRecord recordWaste(
            Connection connection,
            int lotId,
            BigDecimal quantity,
            String reason,
            String registeredBy) throws SQLException {

        WasteRecord record = new WasteRecord();
        record.setLotId(lotId);
        record.setQuantityLost(quantity);
        record.setReason(reason);
        record.setUser(registeredBy);

        wasteRecordDAO.insert(connection, record);

        boolean updated = lotDAO.decreaseQuantityForWaste(
                connection, lotId, quantity);

        if (!updated) {
            throw new SQLException(
                    "No fue posible descontar la merma. "
                    + "Verifique las existencias y el estado del lote.");
        }

        return record;
    }
}
