package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.inventory.model.InspectionResult;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.QualityInspectionService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.inventory.view.LotView;
import com.frescuratotal.erp.users.model.User;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * PROCESO: Maneja los procesos de calidad: mandar un lote a cuarentena y
 * dejar que el inspector decida si se aprueba o se rechaza.
 *
 * @author LUISA CAICEDO
 */
public class QualityController {

    private final InventoryService inventoryService;
    private final QualityInspectionService qualityService;
    private final InventoryConsoleView view;
    private final LotView lotView;
    private final ConsoleInput input;
    private final User user;

    private Map<Integer, String> productNames = new HashMap<>();

    public QualityController(InventoryService inventoryService,
                             QualityInspectionService qualityService,
                             InventoryConsoleView view,
                             ConsoleInput input,
                             User user) {
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.qualityService = Objects.requireNonNull(qualityService);
        this.view = Objects.requireNonNull(view);
        this.lotView = new LotView(view);
        this.input = Objects.requireNonNull(input);
        this.user = user;
    }

    // ------------------------------------------------------------
    // 4. CUARENTENA
    // ------------------------------------------------------------

    public void sendToQuarantine() throws SQLException {
        view.showTitle("ENVIAR LOTE A CUARENTENA");
        input.showReturnOption();

        String identifier = input.readRequiredText(
                "ID o numero de lote (ejemplo: 14 o LOT-2026-0014)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);
        int lotId = lot.getId();

        view.showMessage("Lote seleccionado: " + lot.getLotNumber() + " | ID: " + lotId);
        String reason = input.readRequiredText(
                "Motivo (empaque danado, olor extrano, etc.)");

        if (!input.confirm("Desea enviar este lote a cuarentena?")) return;

        int recordId = qualityService.sendToQuarantine(lotId, reason, user.getName());
        view.showSuccess("Lote " + lot.getLotNumber() + " (ID " + lotId
                + ") enviado a cuarentena (registro " + recordId
                + "). Queda bloqueado para la venta hasta la decision del inspector.");
    }

    // ------------------------------------------------------------
    // 5. INSPECCION DE CALIDAD
    // ------------------------------------------------------------

    public void inspectLot() throws SQLException {
        view.showTitle("INSPECCION DE CALIDAD");
        input.showReturnOption();

        List<Lot> pending = qualityService.findLotsPendingInspection();
        loadProductNames();
        lotView.showLots("LOTES PENDIENTES DE INSPECCION", pending, productNames);
        if (pending.isEmpty()) return;

        // Se repite la pregunta hasta que el ID sea de un lote pendiente (0 cancela).
        int lotId;
        while (true) {
            lotId = input.readInt("ID del lote a inspeccionar");
            final int candidateId = lotId;

            if (pending.stream().anyMatch(lot -> lot.getId() == candidateId)) {
                break;
            }

            view.showError("El lote seleccionado no esta pendiente de inspeccion.");
        }

        // Se repite la pregunta hasta que escriba 1 o 2 (0 cancela la operacion).
        int resultOption;
        while (true) {
            resultOption = input.readInt("Resultado (1 = Aprobado, 2 = Rechazado)");
            if (resultOption == 1 || resultOption == 2) {
                break;
            }
            view.showError("Resultado no valido: escriba 1 o 2.");
        }

        InspectionResult result;
        String rejectionReason = null;

        if (resultOption == 1) {
            result = InspectionResult.APPROVED;
        } else {
            result = InspectionResult.REJECTED;
            rejectionReason = input.readRequiredText("Motivo del rechazo");
        }

        String notes = input.readOptionalText("Notas de la inspeccion");
        if (!input.confirm("Desea guardar el resultado de esta inspeccion?")) return;

        int inspectorId = user.getId();
        qualityService.resolveInspection(lotId, result, inspectorId, rejectionReason, notes);

        if (result == InspectionResult.APPROVED) {
            Lot lot = inventoryService.findLotById(lotId);
            view.showSuccess("Lote aprobado. Vuelve a la venta con estado: "
                    + lotView.statusLabel(lot.getStatus()) + ".");
        } else {
            view.showSuccess("Lote rechazado. Sus existencias pasaron a merma y queda bloqueado.");
        }
    }

    private void loadProductNames() throws SQLException {
        productNames = inventoryService.findProductNames();
    }
}
