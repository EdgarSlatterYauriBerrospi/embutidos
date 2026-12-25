package com.caceres.embutidos;

import com.caceres.embutidos.entity.*;
import com.caceres.embutidos.dto.*;
import com.caceres.embutidos.exception.BusinessException;
import com.caceres.embutidos.service.PurchaseService;
import com.caceres.embutidos.service.SaleService;
import java.time.LocalDate;
import java.util.List;
import static com.caceres.embutidos.entity.PurchasePresentation.*;
import com.caceres.embutidos.repository.*;

import com.caceres.embutidos.config.BusinessTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:presentations;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class PurchasePresentationTest {
    @Autowired PurchaseService purchases;
    @Autowired PurchaseRepository invoices;
    @Autowired jakarta.validation.Validator validator;
    @Autowired SaleService saleService;
    @Autowired SupplierRepository suppliers;
    @Autowired StockMovementRepository movements;
    private final LocalDate entry = LocalDate.of(2026, 10, 1);
    @Autowired RoleRepository roles;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired ProductBatchRepository batches;
    @Autowired SaleRepository sales;
    @Autowired BusinessTime time;
    @Autowired jakarta.persistence.EntityManager entityManager;

    private User user(String role) {
        User user = new User();
        user.setName("Test");
        user.setEmail(UUID.randomUUID() + "@example.invalid");
        user.setPassword(UUID.randomUUID().toString());
        user.setRole(roles.findByName(role).orElseThrow());
        return users.save(user);
    }

    private Product product(String name) {
        Product product = new Product();
        product.setName(name);
        product.setMinimumStock(1);
        product.setPrice(BigDecimal.TEN);
        product.setStock(3);
        return products.save(product);
    }

    private PurchaseRequest request(PurchaseLineRequest... lines) {
        Supplier supplier = new Supplier();
        supplier.setName("Supplier");
        return new PurchaseRequest(suppliers.save(supplier).getId(), user(Role.ADMIN).getId(), null, List.of(lines));
    }

    private PurchaseLineRequest line(Product product, PurchasePresentation type, int count, int factor, String cost) {
        return new PurchaseLineRequest(product.getId(), BigDecimal.valueOf(count), new BigDecimal(cost),
                entry, entry.plusDays(factor), type, factor == 0 ? null : BigDecimal.valueOf(factor));
    }

    @Test
    void mixedPurchasePreservesBatchesAndInvoicePrecision() {
        Product first = product("First");
        Product second = product("Second");
        var result = purchases.createPurchase(request(
                line(first, BOX, 3, 8, "40"),
                line(first, PACKAGE, 2, 6, "1.00"),
                line(second, BOX, 1, 12, "5"),
                line(second, null, 2, 0, "1.25")));
        entityManager.flush();
        entityManager.clear();
        var saved = purchases.getPurchaseById(result.id());
        assertEquals(new BigDecimal("129.50"), saved.total());
        var pack = saved.lines().stream().filter(row -> row.presentation() == PACKAGE).findFirst().orElseThrow();
        assertEquals(2, pack.presentationQuantity());
        assertEquals(6, pack.unitsPerPackage());
        assertEquals(new BigDecimal("1.00"), pack.presentationCost());
        assertEquals(new BigDecimal("0.166666666667"), pack.unitCost());
        assertEquals(entry.plusDays(6), pack.expirationDate());
        var updated = products.findById(first.getId()).orElseThrow();
        assertEquals(39, updated.getStock());
        assertEquals(0, BigDecimal.TEN.compareTo(updated.getPrice()));
        assertEquals(17, products.findById(second.getId()).orElseThrow().getStock());
        assertEquals(List.of(2, 12, 12, 24), movements.findAll().stream().map(StockMovement::getQuantity).sorted().toList());
        assertEquals(4, batches.count());
        assertTrue(batches.findAll().stream().anyMatch(batch -> batch.getQuantity() == 24
                && batch.getEntryDate().equals(entry) && batch.getExpirationDate().equals(entry.plusDays(8))
                && batch.getPurchasePrice().compareTo(new BigDecimal("5")) == 0));
    }

    @Test
    void invalidSecondLineDoesNotPostStock() {
        Product product = product("Test");
        var request = request(line(product, BOX, 2, 7, "40"), line(product, BOX, Integer.MAX_VALUE, 2, "1"));
        assertThrows(BusinessException.class, () -> purchases.createPurchase(request));
        assertEquals(3, product.getStock());
        assertEquals(0, batches.count());
    }

    @Test
    void stockOverflowRollsBackPreviouslyPostedBatchesAndMovements() {
        Product product = product("Overflow");
        var request = request(line(product, BOX, 1, 8, "40"),
                line(product, PACKAGE, 1, Integer.MAX_VALUE, "1"));
        assertThrows(BusinessException.class, () -> purchases.createPurchase(request));
        assertEquals(11, product.getStock());
        TestTransaction.end();
        TestTransaction.start();
        assertEquals(0, invoices.count());
        assertEquals(0, batches.count());
        assertEquals(0, movements.count());
    }

    @Test
    void rejectsInvalidCountsAndPrices() {
        Product product = product("Invalid");
        for (var invalid : List.of(line(product, BOX, 0, 8, "1"),
                line(product, BOX, 1, -1, "1"), line(product, BOX, 1, 6, "-1"),
                line(product, BOX, 1, 6, "1.123"),
                new PurchaseLineRequest(product.getId(), new BigDecimal("1.5"), BigDecimal.ONE,
                        entry, entry, BOX, BigDecimal.TEN))) {
            assertFalse(validator.validate(invalid).isEmpty());
        }
        var missing = request(line(product, BOX, 1, 0, "1"));
        assertThrows(BusinessException.class, () -> purchases.createPurchase(missing));
    }

    @Test
    void inactiveSellersKeepTheirNamesAndOwnership() {
        for (String role : List.of(Role.ADMIN, Role.EMPLOYEE)) {
            User seller = user(role);
            seller.setName("Seller " + role);
            Sale sale = new Sale();
            sale.setRegisteredBy(seller);
            sale.setSaleDate(time.timestamp());
            sale.setTotal(BigDecimal.TEN);
            sale.setPaymentMethod(PaymentMethod.CASH);
            sales.save(sale);
            seller.setActive(false);
            entityManager.flush();
            entityManager.clear();
            assertEquals(seller.getName(), saleService.getSaleById(sale.getId()).registeredByName());
            assertEquals(seller.getName(), saleService.getSalesByUserEmail(seller.getEmail()).getFirst().registeredByName());
            assertTrue(saleService.getAllSales().stream().anyMatch(row -> seller.getName().equals(row.registeredByName())));
        }
    }
}
