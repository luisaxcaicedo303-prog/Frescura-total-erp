
package com.frescuratotal.erp.inventory.service;

import com.frescuratotal.erp.common.DatabaseConnection;
import com.frescuratotal.erp.users.model.User;
import com.frescuratotal.erp.users.dao.UserDAO;
import com.frescuratotal.erp.inventory.dao.LotDAO;
import com.frescuratotal.erp.inventory.dao.QualityInspectionDAO;
import com.frescuratotal.erp.inventory.dao.QuarantineRecordDAO;
import com.frescuratotal.erp.inventory.dao.WasteRecordDAO;
import com.frescuratotal.erp.inventory.model.InspectionResult;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.QualityInspection;
import com.frescuratotal.erp.inventory.model.QuarantineRecord;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import com.frescuratotal.erp.common.AppLogger;

/**
 * PROCESO: Maneja las reglas de calidad: enviar un lote a cuarentena y
 * registrar la decision del inspector. Si aprueba, el lote vuelve a la
 * venta; si rechaza, lo que queda pasa a merma. Cada operacion se guarda
 * completa o no se guarda.
 *
 * @author LUISA CAICEDO
 */
public class QualityInspectionService {

    private static final Logger LOG =
            AppLogger.get(QualityInspectionService.class);

    private final LotDAO lotDAO;
    private final QuarantineRecordDAO quarantineRecordDAO;
    private final QualityInspectionDAO qualityInspectionDAO;
    private final WasteRecordDAO wasteRecordDAO;
    private final UserDAO userDAO;

    // Uso normal: crea por si mismo lo que necesita.
    public QualityInspectionService() {
        this(new LotDAO(), new QuarantineRecordDAO(),
                new QualityInspectionDAO(), new WasteRecordDAO(),
                new UserDAO());
    }

    // Lo que necesita llega desde afuera para facilitar las pruebas.
    public QualityInspectionService(
            LotDAO lotDAO,
            QuarantineRecordDAO quarantineRecordDAO,
            QualityInspectionDAO qualityInspectionDAO,
            WasteRecordDAO wasteRecordDAO,
            UserDAO userDAO) {

        this.lotDAO = Objects.requireNonNull(
                lotDAO, "El LotDAO no puede ser null.");

        this.quarantineRecordDAO = Objects.requireNonNull(
                quarantineRecordDAO,
                "El QuarantineRecordDAO no puede ser null.");

        this.qualityInspectionDAO = Objects.requireNonNull(
                qualityInspectionDAO,
                "El QualityInspectionDAO no puede ser null.");

        this.wasteRecordDAO = Objects.requireNonNull(
                wasteRecordDAO,
                "El WasteRecordDAO no puede ser null.");

        this.userDAO = Objects.requireNonNull(
                userDAO, "El UserDAO no puede ser null.");
    }

    // Un operario detecta una anomalia y manda todo el lote a cuarentena.
    public int sendToQuarantine(
            int lotId,
            String reason,
            String registeredBy) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser válido.");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "El motivo de la cuarentena es obligatorio.");
        }

        if (registeredBy == null || registeredBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar quién registra la cuarentena.");
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Reserva el lote para que nadie mas lo cambie durante la operacion.
                Lot lot = lotDAO.findByIdForUpdate(connection, lotId);

                if (lot == null) {
                    throw new IllegalArgumentException(
                            "No existe el lote con ID " + lotId + ".");
                }

                if (lot.getStatus() == LotStatus.IN_QUARANTINE) {
                    throw new IllegalStateException(
                            "El lote ya está en cuarentena.");
                }

                if (lot.getStatus() == LotStatus.REJECTED) {
                    throw new IllegalStateException(
                            "El lote ya fue rechazado por calidad.");
                }

                if (lot.getStatus() == LotStatus.EXPIRED || lot.isExpired()) {
                    throw new IllegalStateException(
                            "El lote está vencido: debe darse de baja como merma, no en cuarentena.");
                }

                if (lot.getQuantity() == null
                        || lot.getQuantity().signum() <= 0) {
                    throw new IllegalStateException(
                            "El lote no tiene existencias.");
                }

                QuarantineRecord record = new QuarantineRecord();
                record.setLotId(lotId);
                record.setReason(reason.trim());
                record.setUser(registeredBy.trim());

                int recordId = quarantineRecordDAO.insert(
                        connection, record);

                if (!lotDAO.updateStatus(
                        connection, lotId, LotStatus.IN_QUARANTINE)) {

                    throw new SQLException(
                            "No se pudo actualizar el estado del lote a cuarentena.");
                }

                connection.commit();
                LOG.info("Lote " + lotId + " enviado a cuarentena por "
                        + registeredBy.trim());
                return recordId;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // El inspector decide el destino de un lote en cuarentena.
    public QualityInspection resolveInspection(
            int lotId,
            InspectionResult result,
            int inspectorUserId,
            String rejectionReason,
            String notes) throws SQLException {

        if (lotId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del lote debe ser válido.");
        }

        if (inspectorUserId <= 0) {
            throw new IllegalArgumentException(
                    "El ID del inspector debe ser válido.");
        }

        Objects.requireNonNull(
                result, "El resultado de la inspección no puede ser null.");

        if (result == InspectionResult.REJECTED
                && (rejectionReason == null
                || rejectionReason.isBlank())) {

            throw new IllegalArgumentException(
                    "El motivo del rechazo es obligatorio cuando el lote es rechazado.");
        }

        try (Connection connection =
                DatabaseConnection.getInstance().getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Verifica que el usuario este activo y tenga rol de Inspector.
                User inspector = userDAO.findActiveById(
                        connection, inspectorUserId);

                if (inspector == null) {
                    throw new IllegalArgumentException(
                            "No existe un usuario activo con ID "
                            + inspectorUserId + ".");
                }

                if (!inspector.isInspector()) {
                    throw new IllegalStateException(
                            "El usuario " + inspector.getName()
                            + " no tiene rol de Inspector.");
                }

                // Reserva el lote para que nadie mas lo cambie al mismo tiempo.
                Lot lot = lotDAO.findByIdForUpdate(connection, lotId);

                if (lot == null) {
                    throw new IllegalArgumentException(
                            "No existe el lote con ID " + lotId + ".");
                }

                if (lot.getStatus() != LotStatus.IN_QUARANTINE) {
                    throw new IllegalStateException(
                            "El lote no está en cuarentena.");
                }

                // Busca y reserva el registro pendiente en la misma operacion completa.
                QuarantineRecord activeRecord =
                        quarantineRecordDAO.findActiveByLotIdForUpdate(
                                connection, lotId);

                if (activeRecord == null) {
                    throw new IllegalStateException(
                            "El lote no tiene una cuarentena pendiente de inspección.");
                }

                QualityInspection inspection = new QualityInspection();
                inspection.setLotId(lotId);
                inspection.setResult(result);
                inspection.setInspectorName(inspector.getName());
                inspection.setUserId(inspector.getId());
                inspection.setNotes(
                        notes == null || notes.isBlank()
                        ? null : notes.trim());

                if (result == InspectionResult.REJECTED) {
                    inspection.setRejectionReason(
                            rejectionReason.trim());
                }

                int inspectionId = qualityInspectionDAO.insert(
                        connection, inspection);

                if (result == InspectionResult.APPROVED) {

                    if (!lotDAO.updateStatus(
                            connection, lotId, statusAfterApproval(lot))) {

                        throw new SQLException(
                                "No se pudo actualizar el estado del lote aprobado.");
                    }

                } else {
                    // El rechazo convierte la existencia restante en merma.
                    BigDecimal remaining = lot.getQuantity();

                    if (remaining != null && remaining.signum() > 0) {
                        WasteRecord waste = new WasteRecord();
                        waste.setLotId(lotId);
                        waste.setInspectionId(inspectionId);
                        waste.setQuantityLost(remaining);
                        waste.setReason(
                                "Lote rechazado en inspección: "
                                + rejectionReason.trim());
                        waste.setUser(inspector.getName());

                        wasteRecordDAO.insert(connection, waste);
                    }

                    if (!lotDAO.setQuantityZero(connection, lotId)) {
                        throw new SQLException(
                                "No se pudo dejar la cantidad del lote en cero.");
                    }

                    // El lote queda rechazado definitivamente.
                    if (!lotDAO.updateStatus(
                            connection, lotId, LotStatus.REJECTED)) {

                        throw new SQLException(
                                "No se pudo actualizar el estado del lote rechazado.");
                    }
                }

                String resolutionNotes = result.getDbValue()
                        + (notes == null || notes.isBlank()
                        ? "" : ": " + notes.trim());

                if (!quarantineRecordDAO.resolve(
                        connection,
                        activeRecord.getId(),
                        resolutionNotes)) {

                    throw new IllegalStateException(
                            "No se pudo cerrar el registro de cuarentena (otro usuario ya lo resolvió).");
                }

                connection.commit();
                LOG.info("Lote " + lotId + " inspeccionado por "
                        + inspector.getName() + ": " + result);
                return inspection;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // Obtiene directamente los lotes que tienen una inspeccion pendiente.
    public List<Lot> findLotsPendingInspection() throws SQLException {
        return lotDAO.findPendingInspection();
    }

    // Despues de aprobar una inspeccion, calcula el estado del lote segun su fecha
    // de vencimiento.
    private LotStatus statusAfterApproval(Lot lot) {

        if (lot.isExpired()) {
            return LotStatus.EXPIRED;
        }

        if (lot.isNearExpiry()) {
            return LotStatus.NEAR_EXPIRY;
        }

        return LotStatus.AVAILABLE;
    }
}
