package com.caceres.embutidos.service.impl;

import com.caceres.embutidos.config.BusinessTime;
import com.caceres.embutidos.entity.*;
import com.caceres.embutidos.repository.NotificationRepository;
import com.caceres.embutidos.repository.UserRepository;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional
class NotificationPublisher {
    private final BusinessTime time;
    private final NotificationRepository notifications;
    private final UserRepository users;

    NotificationPublisher(BusinessTime time, NotificationRepository notifications, UserRepository users) {
        this.time = time;
        this.notifications = notifications;
        this.users = users;
    }

    record Event(NotificationType type, String message, String path, String key, Long productId, BigDecimal amount) {
        String identity() {
            return type.name() + ":" + key;
        }
    }

    void publish(Event event, Predicate<User> audience) {
        var delivered = new HashSet<>(notifications.recipients(event.identity()));
        users.findByActiveTrueOrderById().stream().filter(audience)
                .filter(user -> !delivered.contains(user.getId())).forEach(user -> deliver(event, user));
    }

    void deliver(Event event, User user) {
        Notification row = new Notification();
        row.setRecipient(user);
        row.setType(event.type());
        String message = event.message();
        row.setMessage(message.length() > 300 ? message.substring(0, 299) + "…" : message);
        row.setTargetPath(event.path());
        row.setDeduplicationKey(event.identity());
        row.setProductId(event.productId());
        row.setAmount(event.amount());
        row.setCreatedAt(time.timestamp());
        notifications.save(row);
    }
}
