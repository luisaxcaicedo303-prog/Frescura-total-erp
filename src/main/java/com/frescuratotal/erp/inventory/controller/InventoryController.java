
package com.frescuratotal.erp.inventory.controller;

/**
 *
 * @author LUISA CAICEDO
 */
import com.frescuratotal.erp.users.model.User;
import com.frescuratotal.erp.inventory.model.InspectionResult;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotSale;
import com.frescuratotal.erp.inventory.model.ShelfAvailability;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.QuarantineRecord;
import com.frescuratotal.erp.inventory.model.WasteRecord;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import com.frescuratotal.erp.inventory.service.QualityInspectionService;
import com.frescuratotal.erp.inventory.service.WasteRecordService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

public class InventoryController {

    private static final int PRODUCT_PAGE_SIZE = 10;

    private final InventoryService inventoryService;
    private final QualityInspectionService qualityService;
    private final WasteRecordService wasteService;
    private final LotExpirationService expirationService;
    private final InventoryConsoleView view;
    private final User user;

    private Map<Integer, String> productNames = new HashMap<>();

    /**
     * Se lanza cuando el usuario decide regresar al menu anterior.
     */
    private static class OperationCancelledException extends RuntimeException {
        public OperationCancelledException() {
            super("Operacion cancelada.");
        }
    }

    public InventoryController() {
        this(new InventoryService(), new QualityInspectionService(),
                new WasteRecordService(), new LotExpirationService(),
                new InventoryConsoleView(), null);
    }

    public InventoryController(InventoryConsoleView view) {
        this(new InventoryService(), new QualityInspectionService(),
                new WasteRecordService(), new LotExpirationService(),
                view, null);
    }

    public InventoryController(InventoryConsoleView view, User user) {
        this(new InventoryService(), new QualityInspectionService(),
                new WasteRecordService(), new LotExpirationService(),
                view, user);
    }

    public InventoryController(InventoryService inventoryService,
                               QualityInspectionService qualityService,
                               WasteRecordService wasteService,
                               LotExpirationService expirationService,
                               InventoryConsoleView view) {
        this(inventoryService, qualityService, wasteService,
                expirationService, view, null);
    }

    public InventoryController(InventoryService inventoryService,
                               QualityInspectionService qualityService,
                               WasteRecordService wasteService,
                               LotExpirationService expirationService,
                               InventoryConsoleView view,
                               User user) {
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.qualityService = Objects.requireNonNull(qualityService);
        this.wasteService = Objects.requireNonNull(wasteService);
        this.expirationService = Objects.requireNonNull(expirationService);
        this.view = Objects.requireNonNull(view);
        this.user = user;
    }

    // ------------------------------------------------------------
    // CICLO DEL PROGRAMA
    // ------------------------------------------------------------

    public void start() {
        if (user == null) {
            view.showError("No hay un usuario autenticado. Inicie sesion primero.");
            return;
        }

        if (!user.isAdmin() && !user.isOperator() && !user.isInspector()) {
            view.showError("Su rol no tiene acceso al modulo de Inventarios y Calidad.");
            return;
        }

        view.showMessage("Bienvenido al ERP de Frescura Total.");
        view.showMessage("Usuario: " + user.getName()
                + " | Rol: " + user.getRoleName());

        boolean running = true;

        while (running) {
            try {
                running = handleMainOption(view.showMainMenu(this::canAccessOption));
            } catch (NoSuchElementException e) {
                running = false;
            } catch (IllegalArgumentException | IllegalStateException e) {
                view.showError(e.getMessage());
            } catch (SQLException e) {
                view.showError("Error de base de datos: " + e.getMessage());
            }
        }

        view.showMessage("Hasta luego.");
    }

    private boolean handleMainOption(int option) throws SQLException {
        if (!canAccessOption(option)) {
            view.showError("Su rol no tiene permiso para realizar esta operacion.");
            return true;
        }

        if (option == 0) {
            return false;
        }

        String panelTitle = operationTitle(option);
        view.beginPanel(panelTitle);

        try {
            switch (option) {
                case 1:
                    receiveLot();
                    break;
                case 2:
                    consultLots();
                    break;
                case 3:
                    traceLot();
                    break;
                case 4:
                    sendToQuarantine();
                    break;
                case 5:
                    inspectLot();
                    break;
                case 6:
                    registerWaste();
                    break;
                case 7:
                    expiredPendingWriteOff();
                    break;
                case 8:
                    runDailyProcess();
                    break;
                case 9:
                    consultWasteRecords();
                    break;
                default:
                    view.showError("Opcion no valida.");
            }
        } catch (OperationCancelledException e) {
            view.showMessage("Operacion cancelada. Regresando al menu de Inventarios y Calidad.");
        } finally {
            view.endPanel();
        }

        return true;
    }

    private String operationTitle(int option) {
        switch (option) {
            case 1: return "RECEPCION DE LOTE";
            case 2: return "CONSULTA DE INVENTARIOS";
            case 3: return "TRAZABILIDAD DE UN LOTE";
            case 4: return "ENVIAR LOTE A CUARENTENA";
            case 5: return "INSPECCION DE CALIDAD";
            case 6: return "REGISTRAR MERMA";
            case 7: return "LOTES VENCIDOS PENDIENTES DE BAJA";
            case 8: return "PROCESO DIARIO DE VENCIMIENTOS";
            case 9: return "CONSULTA DE MERMAS";
            default: return "INVENTARIOS Y CALIDAD";
        }
    }

    private boolean canAccessOption(int option) {
        if (user == null) return false;

        if (user.isAdmin()) {
            return option >= 0 && option <= 9 && option != 5;
        }
        if (user.isOperator()) {
            return option == 0 || option == 1 || option == 2 || option == 3
                    || option == 4 || option == 6 || option == 7 || option == 9;
        }
        if (user.isInspector()) {
            return option == 0 || option == 2 || option == 3 || option == 5 || option == 9;
        }
        return false;
    }

    // ------------------------------------------------------------
    // 1. RECEPCION DE LOTE
    // ------------------------------------------------------------

    private void receiveLot() throws SQLException {
        view.showTitle("RECEPCION DE LOTE");
        showReturnOption();

        int productId = askProductId();
        Map<Integer, String> suppliers = inventoryService.findSuppliersByProduct(productId);

        loadProductNames();
        view.showMessage("Producto seleccionado: "
                + productNames.getOrDefault(productId, "#" + productId));

        if (suppliers.isEmpty()) {
            view.showError("Ningun proveedor activo suministra este producto.");
            return;
        }

        String category = inventoryService.findProductCategory(productId);
        if (category == null || category.trim().isEmpty()) {
            view.showError("El producto no tiene una categoria registrada.");
            return;
        }

        view.showMessage("Categoria del producto: " + category);
        Map<Integer, String> sections = inventoryService.findSectionByCategory(category);

        if (sections.isEmpty()) {
            view.showError("No existe una seccion activa de bodega para la categoria: " + category);
            return;
        }

        view.showSections(sections);
        int sectionId = selectMapId(sections, "ID de la seccion");

        Map<Integer, String> aisles = inventoryService.findAislesBySection(sectionId);
        if (aisles.isEmpty()) {
            view.showError("La seccion seleccionada no tiene pasillos activos.");
            return;
        }

        view.showAisles(aisles);
        int aisleId = selectMapId(aisles, "ID del pasillo");

        List<ShelfAvailability> shelves = inventoryService.findShelvesByAisle(aisleId);
        if (shelves.isEmpty()) {
            view.showError("El pasillo seleccionado no tiene estantes con posiciones disponibles.");
            return;
        }

        view.showShelves(shelves);
        int shelfId = selectShelfId(shelves);

        view.showSuppliers(suppliers);
        int supplierId = selectMapId(suppliers, "ID del proveedor");

        BigDecimal quantity = readDecimalCancelable("Cantidad recibida");
        BigDecimal purchasePrice = readDecimalCancelable("Precio de compra por unidad");
        BigDecimal salePrice = readDecimalCancelable("Precio de venta por unidad");

        while (salePrice.compareTo(purchasePrice) < 0) {
            view.showError("El precio de venta no puede ser menor que el precio de compra ("
                    + purchasePrice.stripTrailingZeros().toPlainString() + ").");
            salePrice = readDecimalCancelable("Precio de venta por unidad");
        }

        LocalDate expiration = readDateCancelable("Fecha de vencimiento (AAAA-MM-DD)");
        view.showMessage("Revise los datos ingresados antes de registrar el lote.");

        if (!confirmAction("Desea registrar este lote?")) return;

        Lot lot = new Lot();
        lot.setProductId(productId);
        lot.setSupplierId(supplierId);
        lot.setInitialQuantity(quantity);
        lot.setQuantity(quantity);
        lot.setPurchasePrice(purchasePrice);
        lot.setSalePrice(salePrice);
        lot.setExpirationDate(expiration);
        lot.setShelfId(shelfId);

        inventoryService.receiveLot(lot);

        view.showSuccess("Lote registrado: " + lot.getLotNumber()
                + " (ID " + lot.getId() + "), estado inicial: "
                + view.statusLabel(lot.getStatus()) + ".");
    }

    /**
     * Busca por nombre completo o parcial y permite recorrer resultados.
     * Solo se muestran diez productos por pagina.
     */
    private int askProductId() throws SQLException {
        loadProductNames();

        if (productNames == null || productNames.isEmpty()) {
            view.showError("No hay productos registrados. Registre primero el producto.");
            throw new OperationCancelledException();
        }

        while (true) {
            String search = readRequiredTextCancelable(
                    "Escriba el nombre o una parte del producto");

            final String normalized = search.toLowerCase().trim();

            List<Map.Entry<Integer, String>> matches = productNames.entrySet().stream()
                    .filter(entry -> entry.getValue() != null
                    && entry.getValue().toLowerCase().contains(normalized))
                    .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                    .collect(Collectors.toList());

            if (matches.isEmpty()) {
                view.showError("No hay coincidencias. El producto debe registrarse primero.");
                if (confirmAction("Desea realizar otra busqueda?")) {
                    continue;
                }
                throw new OperationCancelledException();
            }

            int page = 0;

            while (true) {
                int from = page * PRODUCT_PAGE_SIZE;
                int to = Math.min(from + PRODUCT_PAGE_SIZE, matches.size());

                Map<Integer, String> pageProducts = new LinkedHashMap<>();
                for (int i = from; i < to; i++) {
                    Map.Entry<Integer, String> item = matches.get(i);
                    pageProducts.put(item.getKey(), item.getValue());
                }

                boolean hasPrevious = page > 0;
                boolean hasNext = to < matches.size();

                view.showProductSearchResults(
                        pageProducts, page, hasPrevious, hasNext);

                String selection = view.readLine(
                        "ID del producto, N siguiente, A anterior o 0 volver").trim();

                if ("0".equals(selection)) {
                    throw new OperationCancelledException();
                }
                if ("N".equalsIgnoreCase(selection)) {
                    if (hasNext) page++;
                    else view.showError("No hay una pagina siguiente.");
                    continue;
                }
                if ("A".equalsIgnoreCase(selection)) {
                    if (hasPrevious) page--;
                    else view.showError("Ya se encuentra en la primera pagina.");
                    continue;
                }

                try {
                    int id = Integer.parseInt(selection);
                    if (pageProducts.containsKey(id)) return id;
                    view.showError("Seleccione un ID que aparezca en la pagina actual.");
                } catch (NumberFormatException e) {
                    view.showError("Escriba un ID valido, N, A o 0.");
                }
            }
        }
    }

    private int selectMapId(Map<Integer, String> options, String prompt) {
        while (true) {
            int id = readIntCancelable(prompt);
            if (options.containsKey(id)) return id;
            view.showError("El ID seleccionado no pertenece a la lista.");
        }
    }

    private int selectShelfId(List<ShelfAvailability> shelves) {
        List<Integer> availableIds = new ArrayList<>();
        for (ShelfAvailability shelf : shelves) {
            availableIds.add(shelf.getId());
        }

        while (true) {
            int id = readIntCancelable("ID del estante");
            if (availableIds.contains(id)) return id;
            view.showError("El estante seleccionado no esta disponible en este pasillo.");
        }
    }

    // ------------------------------------------------------------
    // 2. CONSULTAS
    // ------------------------------------------------------------

    private void consultLots() throws SQLException {
        // Se sale con return (opcion 0, cancelar o terminar la consulta).
        while (true) {
            int option = view.showConsultMenu();
            if (option == 0) return;

            try {
                loadProductNames();

                if (option == 5 && !user.isAdmin() && !user.isInspector()) {
                    view.showError("No tiene permiso para consultar lotes pendientes de inspeccion.");
                    continue;
                }

                switch (option) {
                    case 1:
                        view.showLots("TODOS LOS LOTES", inventoryService.findAllLots(), productNames);
                        break;
                    case 2:
                        view.showLots("LOTES CON EXISTENCIAS",
                                inventoryService.findLotsWithRemainingQuantity(), productNames);
                        break;
                    case 3:
                        view.showLots("LOTES PROXIMOS A VENCER",
                                inventoryService.findLotsNearExpiration(), productNames);
                        break;
                    case 4:
                        String aisle = readRequiredTextCancelable("Pasillo (ejemplo: P-1)");
                        String shelf = readRequiredTextCancelable("Estante (ejemplo: E-1)");
                        List<Lot> lotsAtLocation = inventoryService.findLotsByLocation(aisle, shelf);
                        view.showLots("LOTES EN " + aisle + " / " + shelf, lotsAtLocation, productNames);

                        Map<Integer, String> suppliersAtLocation =
                                inventoryService.findSupplierNamesByLocation(aisle, shelf);
                        for (Lot lotAtLocation : lotsAtLocation) {
                            view.showMessage("Lote " + lotAtLocation.getLotNumber()
                                    + " -> proveedor: "
                                    + suppliersAtLocation.getOrDefault(lotAtLocation.getId(), "-"));
                        }
                        break;
                    case 5:
                        view.showLots("LOTES EN CUARENTENA PENDIENTES",
                                qualityService.findLotsPendingInspection(), productNames);
                        break;
                    case 6:
                        String productName = readRequiredTextCancelable(
                                "Nombre del producto (ejemplo: manzana)");
                        view.showLots("LOTES CON EXISTENCIAS DE " + productName,
                                inventoryService.findLotsByProductName(productName), productNames);
                        break;
                    default:
                        view.showError("Opcion no valida.");
                }

                view.showMessage("Presione Enter para continuar o escriba 0 para volver al menu de Inventarios y Calidad.");
                if ("0".equals(view.readLine("Continuar"))) return;

            } catch (OperationCancelledException e) {
                view.showMessage("Consulta cancelada. Regresando al menu de Inventarios y Calidad.");
                return;
            }
        }
    }

    // ------------------------------------------------------------
    // 3. TRAZABILIDAD
    // ------------------------------------------------------------

    private void traceLot() throws SQLException {
        view.showTitle("TRAZABILIDAD DE UN LOTE");
        showReturnOption();

        String identifier = readRequiredTextCancelable(
                "ID o numero de lote (ejemplo: 43 o LOT-2026-0043)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);
        int lotId = lot.getId();

        loadProductNames();
        view.showLotDetail(lot, productNames);

        if (lot.getStatus() == LotStatus.IN_QUARANTINE) {
            QuarantineRecord quarantine = inventoryService.findActiveQuarantineByLot(lotId);
            view.showTitle("DETALLE DE CUARENTENA");

            if (quarantine != null) {
                view.showMessage("Motivo: " + quarantine.getReason());
                view.showMessage("Registrado por: " + quarantine.getUser());

                if (quarantine.getRegisteredAt() != null) {
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                    view.showMessage("Fecha de registro: "
                            + quarantine.getRegisteredAt().format(formatter));
                }
                view.showMessage("Estado de la solicitud: Pendiente de inspeccion.");
            } else {
                view.showMessage("No se encontro un registro activo de cuarentena para este lote.");
            }
        }

        String supplier = inventoryService.findSupplierByLot(lotId);
        view.showMessage("Proveedor: " + (supplier == null ? "-" : supplier));

        List<String> customers = new ArrayList<>();
        for (LotSale sale : inventoryService.findSalesByLot(lotId)) {
            customers.add(formatSale(sale));
        }
        view.showTextList("Ventas de este lote (cliente | venta | fecha | cantidad | estado):",
                customers, "Ningun cliente ha recibido este lote.");
    }

    // arma el texto de una venta para mostrarlo en pantalla
    private String formatSale(LotSale sale) {
        return sale.getCustomerName() + " (" + sale.getCustomerDocument() + ")"
                + " | Venta " + sale.getSaleNumber()
                + " | " + (sale.getSaleDate() == null ? "-" : sale.getSaleDate())
                + " | Cantidad: "
                + sale.getQuantity().stripTrailingZeros().toPlainString()
                + " | Estado: " + sale.getSaleStatus();
    }

    // ------------------------------------------------------------
    // CONSULTA DE MERMAS
    // ------------------------------------------------------------

    private void consultWasteRecords() throws SQLException {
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
        view.showWasteRecords(records, lotNumbers);
    }

    // ------------------------------------------------------------
    // 4. CUARENTENA
    // ------------------------------------------------------------

    private void sendToQuarantine() throws SQLException {
        view.showTitle("ENVIAR LOTE A CUARENTENA");
        showReturnOption();

        String identifier = readRequiredTextCancelable(
                "ID o numero de lote (ejemplo: 14 o LOT-2026-0014)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);
        int lotId = lot.getId();

        view.showMessage("Lote seleccionado: " + lot.getLotNumber() + " | ID: " + lotId);
        String reason = readRequiredTextCancelable(
                "Motivo (empaque danado, olor extrano, etc.)");

        if (!confirmAction("Desea enviar este lote a cuarentena?")) return;

        int recordId = qualityService.sendToQuarantine(lotId, reason, user.getName());
        view.showSuccess("Lote " + lot.getLotNumber() + " (ID " + lotId
                + ") enviado a cuarentena (registro " + recordId
                + "). Queda bloqueado para la venta hasta la decision del inspector.");
    }

    // ------------------------------------------------------------
    // 5. INSPECCION DE CALIDAD
    // ------------------------------------------------------------

    private void inspectLot() throws SQLException {
        view.showTitle("INSPECCION DE CALIDAD");
        showReturnOption();

        List<Lot> pending = qualityService.findLotsPendingInspection();
        loadProductNames();
        view.showLots("LOTES PENDIENTES DE INSPECCION", pending, productNames);
        if (pending.isEmpty()) return;

        // Se repite la pregunta hasta que el ID sea de un lote pendiente (0 cancela).
        int lotId;
        while (true) {
            lotId = readIntCancelable("ID del lote a inspeccionar");
            final int candidateId = lotId;

            if (pending.stream().anyMatch(lot -> lot.getId() == candidateId)) {
                break;
            }

            view.showError("El lote seleccionado no esta pendiente de inspeccion.");
        }

        // Se repite la pregunta hasta que escriba 1 o 2 (0 cancela la operacion).
        int resultOption;
        while (true) {
            resultOption = readIntCancelable("Resultado (1 = Aprobado, 2 = Rechazado)");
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
            rejectionReason = readRequiredTextCancelable("Motivo del rechazo");
        }

        String notes = readOptionalTextCancelable("Notas de la inspeccion");
        if (!confirmAction("Desea guardar el resultado de esta inspeccion?")) return;

        int inspectorId = user.getId();
        qualityService.resolveInspection(lotId, result, inspectorId, rejectionReason, notes);

        if (result == InspectionResult.APPROVED) {
            Lot lot = inventoryService.findLotById(lotId);
            view.showSuccess("Lote aprobado. Vuelve a la venta con estado: "
                    + view.statusLabel(lot.getStatus()) + ".");
        } else {
            view.showSuccess("Lote rechazado. Sus existencias pasaron a merma y queda bloqueado.");
        }
    }

    // ------------------------------------------------------------
    // 6. MERMA
    // ------------------------------------------------------------

    private void registerWaste() throws SQLException {
        view.showTitle("REGISTRAR MERMA");
        showReturnOption();

        String identifier = readRequiredTextCancelable(
                "ID o numero de lote (ejemplo: 23 o LOT-2026-0023)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);

        view.showMessage("Lote seleccionado: " + lot.getLotNumber() + " | ID: " + lot.getId());
        BigDecimal quantity = readDecimalCancelable("Cantidad perdida");
        String reason = readRequiredTextCancelable("Motivo (vencido, danado, etc.)");

        if (!confirmAction("Desea registrar esta merma?")) return;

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

    private void expiredPendingWriteOff() throws SQLException {
        view.showTitle("LOTES VENCIDOS PENDIENTES DE BAJA");

        List<Lot> expired = inventoryService.findExpiredLotsWithStock();
        loadProductNames();
        view.showLots("VENCIDOS CON EXISTENCIAS", expired, productNames);
        if (expired.isEmpty()) return;

        showReturnOption();
        String identifier = readRequiredTextCancelable(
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

        if (!confirmAction("Confirma la baja de este lote vencido?")) return;

        wasteService.writeOffExpiredLot(lotId, user.getName());
        view.showSuccess("Lote " + lotId + " dado de baja: toda su existencia quedo como merma.");
    }

    // ------------------------------------------------------------
    // 8. PROCESO DIARIO
    // ------------------------------------------------------------

    private void runDailyProcess() throws SQLException {
        view.showTitle("PROCESO DIARIO DE VENCIMIENTOS");
        showReturnOption();

        if (!confirmAction("Desea ejecutar el proceso diario de vencimientos?")) return;

        List<Lot> changed = expirationService.updateStatuses();
        if (changed.isEmpty()) {
            view.showMessage("Proceso diario de vencimientos: ningun lote cambio de estado.");
            return;
        }

        loadProductNames();
        view.showLots("PROCESO DIARIO: LOTES QUE CAMBIARON DE ESTADO", changed, productNames);
    }

    // ------------------------------------------------------------
    // LECTURAS CANCELABLES
    // ------------------------------------------------------------

    private void showReturnOption() {
        view.showMessage("0. Volver al menu de Inventarios y Calidad.");
        view.showMessage("Escriba 0 en la siguiente entrada para regresar.");
        view.showMessage("");
    }

    private String readRequiredTextCancelable(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();
            if (!value.isEmpty()) return value;
            view.showError("Este dato es obligatorio.");
        }
    }

    private String readOptionalTextCancelable(String prompt) {
        String value = view.readLine(prompt + " (Enter para omitir, 0 para volver)");
        if ("0".equals(value)) throw new OperationCancelledException();
        return value.isEmpty() ? null : value;
    }

    private int readIntCancelable(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero entero valido.");
            }
        }
    }

    private BigDecimal readDecimalCancelable(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                BigDecimal number = new BigDecimal(value.replace(',', '.'));
                if (number.compareTo(BigDecimal.ZERO) <= 0) {
                    view.showError("El valor debe ser mayor que cero.");
                    continue;
                }
                return number;
            } catch (NumberFormatException e) {
                view.showError("Escriba un numero valido (ejemplo: 25.5).");
            }
        }
    }

    private LocalDate readDateCancelable(String prompt) {
        while (true) {
            String value = view.readLine(prompt + " (0 para volver)");
            if ("0".equals(value)) throw new OperationCancelledException();

            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                view.showError("Fecha invalida. Use el formato AAAA-MM-DD (ejemplo: 2026-12-31).");
            }
        }
    }

    /**
     * Solicita confirmacion antes de ejecutar una operacion que modifica datos.
     */
    private boolean confirmAction(String message) {
        while (true) {
            int option = readIntCancelable(message + " (1 = Si, 2 = No)");
            if (option == 1) return true;
            if (option == 2) {
                view.showMessage("Operacion no realizada.");
                return false;
            }
            view.showError("Seleccione 1 para confirmar o 2 para cancelar.");
        }
    }

    // ------------------------------------------------------------
    // AYUDA
    // ------------------------------------------------------------

    private void loadProductNames() throws SQLException {
        productNames = inventoryService.findProductNames();
    }
}