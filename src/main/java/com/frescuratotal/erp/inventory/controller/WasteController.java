package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.WasteRecordService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.inventory.view.LotView;
import com.frescuratotal.erp.inventory.view.WasteView;
import com.frescuratotal.erp.users.model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * PROCESO: Maneja los procesos de mermas: registrar productos perdidos,
 * dar de baja los lotes vencidos y consultar el historial de mermas.
 *
 * @author LUISA CAICEDO
 */
public class WasteController {

    private final InventoryService inventoryService;
    private final WasteRecordService wasteService;
    private final InventoryConsoleView view;
    private final LotView lotView;
    private final WasteView wasteView;
    private final ConsoleInput input;
    private final User user;

    private Map<Integer, String> productNames = new HashMap<>();

    public WasteController(InventoryService inventoryService,
                           WasteRecordService wasteService,
                           InventoryConsoleView view,
                           ConsoleInput input,
                           User user) {
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.wasteService = Objects.requireNonNull(wasteService);
        this.view = Objects.requireNonNull(view);
        this.lotView = new LotView(view);
        this.wasteView = new WasteView(view);
        this.input = Objects.requireNonNull(input);
        this.user = user;
    }

    // ------------------------------------------------------------
    // 6. MERMA
    // ------------------------------------------------------------

    public void registerWaste() throws SQLException {
        view.showTitle("REGISTRAR MERMA");
        input.showReturnOption();

        String identifier = input.readRequiredText(
                "ID o numero de lote (ejemplo: 23 o LOT-2026-0023)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);

        view.showMessage("Lote seleccionado: " + lot.getLotNumber() + " | ID: " + lot.getId());
        BigDecimal quantity = input.readDecimal("Cantidad perdida");
        String reason = input.readRequiredText("Motivo (vencido, danado, etc.)");

        if (!input.confirm("Desea registrar esta merma?")) return;

        WasteRecord waste = wasteService.registerWaste(
                lot.getId(), quantity, reason, user.getName());

        view.showSuccess("Merma registrada: "
                + waste.getQuantityLost().stripTrailingZeros().toPlainString()
                + " unidad(es) del lote " + lot.getLotNumber()
                + " (ID " + lot.getId() + ").");
    }

    // ------------------------------------------------------------
    // 7. LOTES VENCIDOS
    // ------------------------------------------------------------

    public void expiredPendingWriteOff() throws SQLException {
        view.showTitle("LOTES VENCIDOS PENDIENTES DE BAJA");

        List<Lot> expired = inventoryService.findExpiredLotsWithStock();
        loadProductNames();
        lotView.showLots("VENCIDOS CON EXISTENCIAS", expired, productNames);
        if (expired.isEmpty()) return;

        input.showReturnOption();
        String identifier = input.readRequiredText(
                "ID o numero del lote a dar de baja (ejemplo: 9 o LOT-2026-0009)");
        int lotId = inventoryService.findLotByIdentifier(identifier).getId();

        Lot selected = null;
        for (Lot lot : expired) {
            if (lot.getId() == lotId) {
                selected = lot;
                break;
            }
        }

        if (selected == null) {
            view.showError("Ese lote no esta en la lista de vencidos pendientes.");
            return;
        }

        view.showMessage("Lote seleccionado: " + selected.getLotNumber());
        view.showMessage("Producto: " + productNames.getOrDefault(selected.getProductId(), "-"));
        view.showMessage("Existencias que se daran de baja: " + selected.getQuantity());

        if (!input.confirm("Confirma la baja de este lote vencido?")) return;

        wasteService.writeOffExpiredLot(lotId, user.getName());
        view.showSuccess("Lote " + lotId + " dado de baja: toda su existencia quedo como merma.");
    }

    // ------------------------------------------------------------
    // 9. CONSULTA DE MERMAS
    // ------------------------------------------------------------

    public void consultWasteRecords() throws SQLException {
        view.showTitle("CONSULTA DE MERMAS");

        String filter = view.readLine(
                "ID o numero de lote a consultar (Enter para ver todas, 0 para volver)").trim();
        if ("0".equals(filter)) return;

        List<WasteRecord> records;
        if (filter.isEmpty()) {
            records = wasteService.findAllWasteRecords();
        } else {
            int lotId = inventoryService.findLotByIdentifier(filter).getId();
            records = wasteService.findWasteRecordsByLot(lotId);
        }

        Map<Integer, String> lotNumbers = new HashMap<>();
        for (Lot lot : inventoryService.findAllLots()) {
            lotNumbers.put(lot.getId(), lot.getLotNumber());
        }
        wasteView.showWasteRecords(records, lotNumbers);
    }

    private void loadProductNames() throws SQLException {
        productNames = inventoryService.findProductNames();
    }
}
