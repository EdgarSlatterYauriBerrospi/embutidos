package com.caceres.embutidos;

import com.caceres.embutidos.entity.*;
import com.caceres.embutidos.exception.ResourceNotFoundException;
import com.caceres.embutidos.repository.*;
import com.caceres.embutidos.service.NotificationService;
import com.caceres.embutidos.config.BusinessTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:inbox;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class NotificationInboxTest {
    @Autowired NotificationService inbox;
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

    @Test
    void previewIsBoundedIndependentAndSurvivesReload() {
        String first = user(Role.ADMIN).getEmail();
        String second = user(Role.EMPLOYEE).getEmail();
        for (int i = 0; i < 33; i++) {
            inbox.notifyActiveUsers(NotificationType.STOCK_ADJUSTMENT, "Movimiento", "/stock/1", "movement:" + i);
        }
        var snapshot = inbox.inbox(first, null, 3, false);
        assertEquals(33, snapshot.unseen());
        assertEquals(3, snapshot.items().size());
        assertTrue(snapshot.hasMore());
        inbox.markSeen(first, snapshot.through());
        entityManager.flush();
        entityManager.clear();
        var reopened = inbox.inbox(first, null, 20, false);
        assertEquals(0, reopened.unseen());
        assertEquals(33, reopened.unread());
        assertTrue(reopened.items().stream().allMatch(item -> item.seen() && !item.read()));
        assertEquals(13, inbox.inbox(first, reopened.items().getLast().id(), 20, false).items().size());
        Long id = snapshot.items().getFirst().id();
        assertThrows(ResourceNotFoundException.class, () -> inbox.markAsRead(id, second));
        inbox.markAsRead(id, first);
        assertEquals(32, inbox.getUnreadCount(first));
        inbox.notifyActiveUsers(NotificationType.STOCK_ADJUSTMENT, "Nuevo", "/stock/1", "movement:34");
        inbox.markSeen(first, snapshot.through());
        assertEquals(1, inbox.inbox(first, null, 0, false).unseen());
        assertEquals(34, inbox.inbox(second, null, 0, false).unseen());
        inbox.markAllAsRead(first);
        assertEquals(0, inbox.inbox(first, null, 0, false).unseen());
        assertEquals(0, inbox.getUnreadCount(first));
        assertEquals(34, inbox.getNotifications(first).size());
        assertEquals(34, inbox.getUnreadCount(second));
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentArrivalIsOutsideThePreviewBoundary() throws Exception {
        String email = user(Role.ADMIN).getEmail();
        inbox.notifyAdmins(NotificationType.EMPLOYEE_REGISTERED, "Primero", "/users/1/edit", "first");
        long through = inbox.inbox(email, null, 3, false).through();
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var arrival = executor.submit(() ->
                    inbox.notifyAdmins(NotificationType.EMPLOYEE_REGISTERED, "Segundo", "/users/2/edit", "later"));
            var opening = executor.submit(() -> inbox.markSeen(email, through));
            arrival.get();
            opening.get();
        }
        var after = inbox.inbox(email, null, 3, false);
        assertEquals(1, after.unseen());
        assertEquals(2, after.unread());
        assertFalse(after.items().getFirst().seen());
    }

    @Test
    void privateEventsAreRestrictedAndIdempotent() {
        User admin = user(Role.ADMIN);
        User owner = user(Role.EMPLOYEE);
        User other = user(Role.EMPLOYEE);
        Sale sale = new Sale();
        sale.setRegisteredBy(owner);
        sale.setTotal(BigDecimal.TEN);
        sale.setSaleDate(time.timestamp());
        sale.setPaymentMethod(PaymentMethod.CASH);
        sale.setCancelledBy(admin);
        sales.save(sale);
        for (int i = 0; i < 2; i++) {
            inbox.notifySale(sale, false);
            inbox.notifySale(sale, true);
            inbox.notifyPurchase(1L, null, "Ingreso");
        }
        assertEquals(3, inbox.getUnreadCount(admin.getEmail()));
        assertEquals(2, inbox.getUnreadCount(owner.getEmail()));
        assertEquals(0, inbox.getUnreadCount(other.getEmail()));
        inbox.notifyActiveUsers(NotificationType.SALE_CANCELLED, "Anterior", "/sales/" + sale.getId(), "legacy");
        assertEquals(0, inbox.getUnreadCount(other.getEmail()));
    }

    @Test
    void lowStockRearmsAfterRecoveryAndBatchesAdvanceOnlyOncePerStage() {
        String email = user(Role.ADMIN).getEmail();
        Product product = new Product();
        product.setName("Test");
        product.setMinimumStock(5);
        product.setPrice(BigDecimal.TEN);
        product.setStock(3);
        products.save(product);
        assertEquals(1, inbox.getUnreadCount(email));
        product.setStock(2);
        products.flush();
        assertEquals(1, inbox.getUnreadCount(email));
        product.setStock(8);
        products.flush();
        product.setStock(2);
        products.flush();
        assertEquals(2, inbox.getUnreadCount(email));
        ProductBatch batch = new ProductBatch();
        batch.setProduct(product);
        batch.setQuantity(2);
        batch.setPurchasePrice(BigDecimal.ONE);
        batch.setEntryDate(time.today().minusDays(4));
        batch.setExpirationDate(time.today().plusDays(1));
        batches.save(batch);
        assertEquals(3, inbox.getUnreadCount(email));
        assertEquals(3, inbox.getUnreadCount(email));
        batch.setExpirationDate(time.today().minusDays(1));
        batches.flush();
        assertEquals(4, inbox.getUnreadCount(email));
        assertEquals(4, inbox.getUnreadCount(email));
    }
}
