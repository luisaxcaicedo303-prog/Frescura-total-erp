package com.frescuratotal.erp.inventory.controller;

import com.frescuratotal.erp.common.OperationCancelledException;
import com.frescuratotal.erp.inventory.model.Lot;
import com.frescuratotal.erp.inventory.model.LotSale;
import com.frescuratotal.erp.inventory.model.LotStatus;
import com.frescuratotal.erp.inventory.model.QuarantineRecord;
import com.frescuratotal.erp.inventory.model.ShelfAvailability;
import com.frescuratotal.erp.inventory.service.InventoryService;
import com.frescuratotal.erp.inventory.service.LotExpirationService;
import com.frescuratotal.erp.inventory.service.QualityInspectionService;
import com.frescuratotal.erp.inventory.view.InventoryConsoleView;
import com.frescuratotal.erp.inventory.view.LotView;
import com.frescuratotal.erp.inventory.view.ReceivingView;
import com.frescuratotal.erp.users.model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * PROCESO: Maneja los procesos de lotes: recibir mercancia, consultar
 * lotes, rastrear un lote (su proveedor y sus clientes) y ejecutar la
 * revision de vencimientos.
 *
 * @author LUISA CAICEDO
 */
public class LotController {

    private static final int PRODUCT_PAGE_SIZE = 10;

    private final InventoryService inventoryService;
    private final QualityInspectionService qualityService;
    private final LotExpirationService expirationService;
    private final InventoryConsoleView view;
    private final LotView lotView;
    private final ReceivingView receivingView;
    private final ConsoleInput input;
    private final User user;

    private Map<Integer, String> productNames = new HashMap<>();

    public LotController(InventoryService inventoryService,
                         QualityInspectionService qualityService,
                         LotExpirationService expirationService,
                         InventoryConsoleView view,
                         ConsoleInput input,
                         User user) {
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.qualityService = Objects.requireNonNull(qualityService);
        this.expirationService = Objects.requireNonNull(expirationService);
        this.view = Objects.requireNonNull(view);
        this.lotView = new LotView(view);
        this.receivingView = new ReceivingView(view);
        this.input = Objects.requireNonNull(input);
        this.user = user;
    }

    // ------------------------------------------------------------
    // 1. RECEPCION DE LOTE
    // ------------------------------------------------------------

    public void receiveLot() throws SQLException {
        view.showTitle("RECEPCION DE LOTE");
        input.showReturnOption();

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

        receivingView.showSections(sections);
        int sectionId = selectMapId(sections, "ID de la seccion");

        Map<Integer, String> aisles = inventoryService.findAislesBySection(sectionId);
        if (aisles.isEmpty()) {
            view.showError("La seccion seleccionada no tiene pasillos activos.");
            return;
        }

        receivingView.showAisles(aisles);
        int aisleId = selectMapId(aisles, "ID del pasillo");

        List<ShelfAvailability> shelves = inventoryService.findShelvesByAisle(aisleId);
        if (shelves.isEmpty()) {
            view.showError("El pasillo seleccionado no tiene estantes con posiciones disponibles.");
            return;
        }

        receivingView.showShelves(shelves);
        int shelfId = selectShelfId(shelves);

        receivingView.showSuppliers(suppliers);
        int supplierId = selectMapId(suppliers, "ID del proveedor");

        BigDecimal quantity = input.readDecimal("Cantidad recibida");
        BigDecimal purchasePrice = input.readDecimal("Precio de compra por unidad");
        BigDecimal salePrice = input.readDecimal("Precio de venta por unidad");

        while (salePrice.compareTo(purchasePrice) < 0) {
            view.showError("El precio de venta no puede ser menor que el precio de compra ("
                    + purchasePrice.stripTrailingZeros().toPlainString() + ").");
            salePrice = input.readDecimal("Precio de venta por unidad");
        }

        LocalDate expiration = input.readDate("Fecha de vencimiento (AAAA-MM-DD)");
        view.showMessage("Revise los datos ingresados antes de registrar el lote.");

        if (!input.confirm("Desea registrar este lote?")) return;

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
                + lotView.statusLabel(lot.getStatus()) + ".");
    }

    // Busca por nombre completo o parcial y permite recorrer resultados. Solo se
    // muestran diez productos por pagina.
    private int askProductId() throws SQLException {
        loadProductNames();

        if (productNames == null || productNames.isEmpty()) {
            view.showError("No hay productos registrados. Registre primero el producto.");
            throw new OperationCancelledException();
        }

        while (true) {
            String search = input.readRequiredText(
                    "Escriba el nombre o una parte del producto");

            final String normalized = search.toLowerCase().trim();

            List<Map.Entry<Integer, String>> matches = productNames.entrySet().stream()
                    .filter(entry -> entry.getValue() != null
                    && entry.getValue().toLowerCase().contains(normalized))
                    .sorted(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER))
                    .collect(Collectors.toList());

            if (matches.isEmpty()) {
                view.showError("No hay coincidencias. El producto debe registrarse primero.");
                if (input.confirm("Desea realizar otra busqueda?")) {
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

                receivingView.showProductSearchResults(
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
            int id = input.readInt(prompt);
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
            int id = input.readInt("ID del estante");
            if (availableIds.contains(id)) return id;
            view.showError("El estante seleccionado no esta disponible en este pasillo.");
        }
    }

    // ------------------------------------------------------------
    // 2. CONSULTAS
    // ------------------------------------------------------------

    public void consultLots() throws SQLException {
        // Se sale con return (opcion 0, cancelar o terminar la consulta).
        while (true) {
            int option = lotView.showConsultMenu();
            if (option == 0) return;

            try {
                loadProductNames();

                if (option == 5 && !user.isAdmin() && !user.isInspector()) {
                    view.showError("No tiene permiso para consultar lotes pendientes de inspeccion.");
                    continue;
                }

                switch (option) {
                    case 1:
                        lotView.showLots("TODOS LOS LOTES", inventoryService.findAllLots(), productNames);
                        break;
                    case 2:
                        lotView.showLots("LOTES CON EXISTENCIAS",
                                inventoryService.findLotsWithRemainingQuantity(), productNames);
                        break;
                    case 3:
                        lotView.showLots("LOTES PROXIMOS A VENCER",
                                inventoryService.findLotsNearExpiration(), productNames);
                        break;
                    case 4:
                        String aisle = input.readRequiredText("Pasillo (ejemplo: P-1)");
                        String shelf = input.readRequiredText("Estante (ejemplo: E-1)");
                        List<Lot> lotsAtLocation = inventoryService.findLotsByLocation(aisle, shelf);
                        lotView.showLots("LOTES EN " + aisle + " / " + shelf, lotsAtLocation, productNames);

                        Map<Integer, String> suppliersAtLocation =
                                inventoryService.findSupplierNamesByLocation(aisle, shelf);
                        for (Lot lotAtLocation : lotsAtLocation) {
                            view.showMessage("Lote " + lotAtLocation.getLotNumber()
                                    + " -> proveedor: "
                                    + suppliersAtLocation.getOrDefault(lotAtLocation.getId(), "-"));
                        }
                        break;
                    case 5:
                        lotView.showLots("LOTES EN CUARENTENA PENDIENTES",
                                qualityService.findLotsPendingInspection(), productNames);
                        break;
                    case 6:
                        String productName = input.readRequiredText(
                                "Nombre del producto (ejemplo: manzana)");
                        lotView.showLots("LOTES CON EXISTENCIAS DE " + productName,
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

    public void traceLot() throws SQLException {
        view.showTitle("TRAZABILIDAD DE UN LOTE");
        input.showReturnOption();

        String identifier = input.readRequiredText(
                "ID o numero de lote (ejemplo: 43 o LOT-2026-A1B2C3D4)");
        Lot lot = inventoryService.findLotByIdentifier(identifier);
        int lotId = lot.getId();

        loadProductNames();
        lotView.showLotDetail(lot, productNames);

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
        lotView.showTextList("Ventas de este lote (cliente | venta | fecha | cantidad | estado):",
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
    // 8. PROCESO DIARIO
    // ------------------------------------------------------------

    public void runDailyProcess() throws SQLException {
        view.showTitle("PROCESO DIARIO DE VENCIMIENTOS");
        input.showReturnOption();

        if (!input.confirm("Desea ejecutar el proceso diario de vencimientos?")) return;

        List<Lot> changed = expirationService.updateStatuses();
        if (changed.isEmpty()) {
            view.showMessage("Proceso diario de vencimientos: ningun lote cambio de estado.");
            return;
        }

        loadProductNames();
        lotView.showLots("PROCESO DIARIO: LOTES QUE CAMBIARON DE ESTADO", changed, productNames);
    }

    private void loadProductNames() throws SQLException {
        productNames = inventoryService.findProductNames();
    }
}
