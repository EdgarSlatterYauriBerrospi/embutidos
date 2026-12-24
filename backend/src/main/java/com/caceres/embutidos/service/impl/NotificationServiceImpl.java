package com.caceres.embutidos.service.impl;

import com.caceres.embutidos.config.BusinessTime;
import com.caceres.embutidos.dto.NotificationInbox;
import com.caceres.embutidos.dto.NotificationResponse;
import com.caceres.embutidos.entity.*;
import com.caceres.embutidos.exception.ResourceNotFoundException;
import com.caceres.embutidos.repository.*;
import com.caceres.embutidos.service.NotificationService;
import com.caceres.embutidos.service.impl.NotificationPublisher.Event;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final ProductRepository products;
    private final ProductBatchRepository batches;
    private final BusinessTime time;
    private final NotificationPublisher publisher;

    public NotificationServiceImpl(NotificationRepository notifications, UserRepository users,
            ProductRepository products, ProductBatchRepository batches, BusinessTime time,
            NotificationPublisher publisher) {
        this.notifications = notifications;
        this.users = users;
        this.products = products;
        this.batches = batches;
        this.time = time;
        this.publisher = publisher;
    }

    private static boolean admin(User user) {
        return Role.ADMIN.equals(user.getRole().getName());
    }

    private User recipient(String email) {
        // Serialize alert generation and state changes for this recipient only.
        return users.findForUpdateByEmailIgnoreCase(email).filter(User::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no disponible."));
    }

    private User synchronize(String email) {
        User user = recipient(email);
        for (Product product : products.findLowStock(user.getId())) {
            int units = product.getStock();
            String label = units == 1 ? "Solo queda 1 unidad de " : "Quedan " + units + " unidades de ";
            publisher.deliver(new Event(NotificationType.LOW_STOCK, label + product.getName() + ".",
                    "/stock/" + product.getId(), "product:" + product.getId() + ":" + product.getStockCycle(),
                    product.getId(), null), user);
        }
        var today = time.today();
        for (ProductBatch batch : batches.pendingAlerts(user.getId(), today, today.plusDays(30))) {
            long days = ChronoUnit.DAYS.between(today, batch.getExpirationDate());
            Product product = batch.getProduct();
            String status = days < 0 ? " ha vencido." : days == 0 ? " vence hoy."
                    : days == 1 ? " vence mañana." : " vence en " + days + " días.";
            publisher.deliver(new Event(days < 0 ? NotificationType.EXPIRED_BATCH : NotificationType.EXPIRING_BATCH,
                    "El lote #" + batch.getId() + " de " + product.getName() + status,
                    "/stock/" + product.getId() + "#batch-" + batch.getId(), "batch:" + batch.getId(),
                    product.getId(), null), user);
        }
        return user;
    }

    @Override
    public NotificationInbox inbox(String email, Long before, int size, boolean unread) {
        User user = before == null ? synchronize(email) : recipient(email);
        var counts = notifications.counts(user.getId(), admin(user));
        int limit = Math.clamp(size, 0, 50);
        List<Notification> rows = limit == 0 ? List.of() : notifications.page(user.getId(), admin(user),
                before == null ? Long.MAX_VALUE : before, unread, PageRequest.of(0, limit + 1));
        return new NotificationInbox(responses(rows.subList(0, Math.min(limit, rows.size()))),
                rows.size() > limit, counts.getThrough(), counts.getUnseen(), counts.getUnread());
    }

    @Override
    public List<NotificationResponse> getNotifications(String email) {
        User user = synchronize(email);
        return responses(notifications.page(user.getId(), admin(user), Long.MAX_VALUE, false, Pageable.unpaged()));
    }

    @Override
    public long getUnreadCount(String email) {
        return inbox(email, null, 0, false).unread();
    }

    @Override
    public void markSeen(String email, long through) {
        User user = recipient(email);
        notifications.seeThrough(user.getId(), admin(user), through);
    }

    @Override
    public NotificationResponse markAsRead(Long id, String email) {
        User user = recipient(email);
        var row = notifications.visible(user.getId(), admin(user), id)
                .orElseThrow(() -> new ResourceNotFoundException("Notificación no disponible."));
        row.setRead(true);
        row.setSeen(true);
        return responses(List.of(row)).getFirst();
    }

    @Override
    public void markAllAsRead(String email) {
        User user = recipient(email);
        boolean admin = admin(user);
        notifications.readThrough(user.getId(), admin, notifications.counts(user.getId(), admin).getThrough());
    }

    @Override
    public void notifySale(Sale sale, boolean cancelled) {
        User owner = sale.getRegisteredBy();
        String method = sale.getPaymentMethod() == PaymentMethod.CASH ? "en efectivo" : "mediante Yape o Plin";
        String message = cancelled ? sale.getCancelledBy().getName() + " anuló la venta #" + sale.getId() + "."
                : owner.getName() + " registró una venta " + method + ".";
        publisher.publish(new Event(cancelled ? NotificationType.SALE_CANCELLED : NotificationType.SALE_REGISTERED,
                message, "/sales/" + sale.getId(), "sale:" + sale.getId(), null, sale.getTotal()),
                user -> admin(user) || user.getId().equals(owner.getId()));
    }

    @Override
    public void notifyPurchase(Long id, Long productId, String message) {
        publisher.publish(new Event(NotificationType.PURCHASE_REGISTERED, message, "/purchases/" + id,
                "purchase:" + id, productId, null), NotificationServiceImpl::admin);
    }

    @Override
    public void notifyAdmins(NotificationType type, String message, String targetPath, String eventKey) {
        publisher.publish(new Event(type, message, targetPath, eventKey, null, null), NotificationServiceImpl::admin);
    }

    @Override
    public void notifyActiveUsers(NotificationType type, String message, String targetPath, String eventKey) {
        Long productId = type == NotificationType.STOCK_ADJUSTMENT && targetPath.matches("/stock/[0-9]+")
                ? Long.valueOf(targetPath.substring("/stock/".length())) : null;
        publisher.publish(new Event(type, message, targetPath, eventKey, productId, null), user -> true);
    }

    private List<NotificationResponse> responses(List<Notification> rows) {
        Map<Long, String> images = new HashMap<>();
        var ids = rows.stream().map(Notification::getProductId).filter(Objects::nonNull).distinct().toList();
        if (!ids.isEmpty()) products.findAllById(ids).forEach(p -> images.put(p.getId(), p.getImageUrl()));
        return rows.stream().map(n -> new NotificationResponse(n.getId(), n.getType(), n.getMessage(),
                time.instant(n.getCreatedAt()), n.isRead(), n.getTargetPath(), n.wasSeen(),
                n.getAmount(), images.get(n.getProductId()))).toList();
    }
}
