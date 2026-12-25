package com.caceres.embutidos.service.impl;

import com.caceres.embutidos.config.BusinessTime;

import com.caceres.embutidos.entity.PurchasePresentation;
import com.caceres.embutidos.exception.BusinessException;
import java.math.RoundingMode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.caceres.embutidos.dto.PurchaseLineRequest;
import com.caceres.embutidos.dto.PurchaseLineResponse;
import com.caceres.embutidos.dto.PurchaseRequest;
import com.caceres.embutidos.dto.PurchaseResponse;
import com.caceres.embutidos.entity.Product;
import com.caceres.embutidos.entity.ProductBatch;
import com.caceres.embutidos.entity.Purchase;
import com.caceres.embutidos.entity.PurchaseDetail;
import com.caceres.embutidos.entity.StockMovement;
import com.caceres.embutidos.entity.StockMovementType;
import com.caceres.embutidos.entity.Supplier;
import com.caceres.embutidos.entity.User;
import com.caceres.embutidos.exception.ResourceNotFoundException;
import com.caceres.embutidos.repository.ProductBatchRepository;
import com.caceres.embutidos.repository.ProductRepository;
import com.caceres.embutidos.repository.PurchaseDetailRepository;
import com.caceres.embutidos.repository.PurchaseRepository;
import com.caceres.embutidos.repository.StockMovementRepository;
import com.caceres.embutidos.repository.SupplierRepository;
import com.caceres.embutidos.repository.UserRepository;
import com.caceres.embutidos.service.PurchaseService;
import com.caceres.embutidos.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class PurchaseServiceImpl implements PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final PurchaseDetailRepository purchaseDetailRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductBatchRepository productBatchRepository;
    private final StockMovementRepository stockMovementRepository;
    private final NotificationService notificationService;

    private final BusinessTime time;

    public PurchaseServiceImpl(
            BusinessTime time,
            PurchaseRepository purchaseRepository,
            PurchaseDetailRepository purchaseDetailRepository,
            SupplierRepository supplierRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            ProductBatchRepository productBatchRepository,
            StockMovementRepository stockMovementRepository,
            NotificationService notificationService
    ) {
        this.time = time;
        this.purchaseRepository = purchaseRepository;
        this.purchaseDetailRepository = purchaseDetailRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.productBatchRepository = productBatchRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public PurchaseResponse createPurchase(PurchaseRequest request) {
        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.supplierId()));
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.userId()));

        // Lock once per product in a stable order, including purchases with repeated batches.
        Map<Long, Product> products = new HashMap<>();
        for (Long id : request.lines().stream().map(PurchaseLineRequest::productId).distinct().sorted().toList()) {
            products.put(id, productRepository.findForUpdateById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id)));
        }

        List<ResolvedLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseLineRequest item : request.lines()) {
            ResolvedLine line = resolve(products.get(item.productId()), item);
            lines.add(line);
            total = total.add(line.subtotal());
            if (total.precision() - total.scale() > 10) {
                throw new BusinessException("El total supera el importe permitido.");
            }
        }

        Purchase purchase = new Purchase();
        purchase.setPurchaseDate(time.timestamp());
        purchase.setTotal(total);
        purchase.setInvoiceNumber(request.invoiceNumber());
        purchase.setSupplier(supplier);
        purchase.setRegisteredBy(user);
        purchase = purchaseRepository.save(purchase);

        List<PurchaseDetail> details = new ArrayList<>();
        for (ResolvedLine line : lines) {
            PurchaseDetail detail = new PurchaseDetail();
            detail.setPurchase(purchase);
            detail.setProduct(line.product());
            detail.setPresentation(line.item().presentation());
            detail.setPresentationQuantity(line.item().quantity().intValueExact());
            detail.setPresentationCost(line.item().unitCost());
            detail.setUnitsPerPackage(line.item().unitsPerPackage().intValueExact());
            detail.setEntryDate(line.item().entryDate());
            detail.setExpirationDate(line.item().expirationDate());
            detail.setQuantity(line.units());
            detail.setUnitCost(line.unitCost());
            detail.setSubtotal(line.subtotal());
            details.add(purchaseDetailRepository.save(detail));

            ProductBatch batch = new ProductBatch();
            batch.setProduct(line.product());
            batch.setQuantity(line.units());
            batch.setEntryDate(line.item().entryDate());
            batch.setExpirationDate(line.item().expirationDate());
            batch.setPurchasePrice(line.unitCost());
            productBatchRepository.save(batch);

            Product product = line.product();
            if (product.getStock() > Integer.MAX_VALUE - line.units()) {
                throw new BusinessException("El stock supera el límite permitido.");
            }
            product.setStock(product.getStock() + line.units());
            productRepository.save(product);

            StockMovement movement = new StockMovement();
            movement.setQuantity(line.units());
            movement.setProduct(product);
            movement.setRegisteredBy(user);
            movement.setMovementDate(purchase.getPurchaseDate());
            movement.setType(StockMovementType.PURCHASE_IN);
            stockMovementRepository.save(movement);
        }

        long units = lines.stream().mapToLong(line -> line.units()).sum();
        Product single = lines.stream().allMatch(line -> line.product().equals(lines.getFirst().product()))
                ? lines.getFirst().product() : null;
        String quantity = units == 1 ? "Se registró 1 unidad" : "Se registraron " + units + " unidades";
        notificationService.notifyPurchase(purchase.getId(), single == null ? null : single.getId(),
                quantity + (single == null ? " de mercadería." : " de " + single.getName() + "."));

        return toResponse(purchase, details);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseResponse getPurchaseById(Long id) {
        Purchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found with id: " + id));
        List<PurchaseDetail> details = purchaseDetailRepository.findAll().stream()
                .filter(detail -> id.equals(detail.getPurchase().getId()))
                .toList();
        return toResponse(purchase, details);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PurchaseResponse> getAllPurchases() {
        List<Purchase> purchases = purchaseRepository.findAll();
        if (purchases.isEmpty()) {
            return List.of();
        }

        Map<Long, List<PurchaseDetail>> detailsByPurchase = purchaseDetailRepository.findAll().stream()
                .collect(Collectors.groupingBy(detail -> detail.getPurchase().getId()));
        return purchases.stream()
                .map(purchase -> toResponse(purchase, detailsByPurchase.getOrDefault(purchase.getId(), List.of())))
                .toList();
    }

    private PurchaseResponse toResponse(Purchase purchase, List<PurchaseDetail> details) {
        List<PurchaseLineResponse> lines = details.stream()
                .map(detail -> new PurchaseLineResponse(
                        detail.getId(),
                        detail.getProduct().getId(),
                        detail.getQuantity(),
                        detail.getUnitCost(),
                        detail.getSubtotal(),
                        detail.getPresentation() == null ? PurchasePresentation.UNIT : detail.getPresentation(),
                        detail.getPresentationQuantity() == null ? detail.getQuantity() : detail.getPresentationQuantity(),
                        detail.getUnitsPerPackage() == null ? 1 : detail.getUnitsPerPackage(),
                        detail.getPresentationCost() == null ? detail.getUnitCost() : detail.getPresentationCost(),
                        detail.getEntryDate(),
                        detail.getExpirationDate()
                ))
                .toList();

        return new PurchaseResponse(
                purchase.getId(),
                time.instant(purchase.getPurchaseDate()),
                purchase.getTotal(),
                purchase.getInvoiceNumber(),
                purchase.getSupplier().getId(),
                purchase.getRegisteredBy().getId(),
                lines
        );
    }

    private ResolvedLine resolve(Product product, PurchaseLineRequest item) {
        boolean individual = item.presentation() == PurchasePresentation.UNIT;
        BigDecimal factor = item.unitsPerPackage();
        if (factor == null || (individual && factor.compareTo(BigDecimal.ONE) != 0)) {
            throw new BusinessException("Cantidad de unidades por presentación incorrecta.");
        }
        if (!individual && item.unitCost().signum() <= 0) {
            throw new BusinessException("El costo debe ser mayor que cero.");
        }
        if (item.expirationDate().isBefore(item.entryDate())) {
            throw new BusinessException("El vencimiento no puede ser anterior al ingreso.");
        }
        BigDecimal units = item.quantity().multiply(factor);
        if (units.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw new BusinessException("La cantidad de unidades supera el máximo permitido.");
        }
        // Never reconstruct invoice amounts from rounded per-unit costs.
        return new ResolvedLine(product, item, units.intValueExact(),
                item.unitCost().divide(factor, 12, RoundingMode.HALF_UP),
                item.unitCost().multiply(item.quantity()));
    }

    private record ResolvedLine(Product product, PurchaseLineRequest item, int units,
                                BigDecimal unitCost, BigDecimal subtotal) {
    }
}
