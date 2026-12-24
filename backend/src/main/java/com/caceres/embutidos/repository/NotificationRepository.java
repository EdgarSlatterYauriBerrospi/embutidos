package com.caceres.embutidos.repository;

import java.util.List;
import java.util.Optional;
import com.caceres.embutidos.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    // Also filter pre-existing broadcasts and records retained after a role change.
    String VISIBLE = """
            n.recipient.id = :recipient and (:admin = true or
              n.type in (LOW_STOCK, EXPIRING_BATCH, EXPIRED_BATCH, STOCK_ADJUSTMENT) or
              (n.type in (SALE_REGISTERED, SALE_CANCELLED) and exists
                (select s.id from Sale s where s.registeredBy.id = :recipient
                 and n.targetPath = concat('/sales/', cast(s.id as string)))))
            """;

    @Query("select n from Notification n where " + VISIBLE + """
            and n.id < :before and (:unread = false or n.read = false) order by n.id desc
            """)
    List<Notification> page(Long recipient, boolean admin, long before, boolean unread, Pageable limit);

    interface Counts {
        long getUnread();
        long getUnseen();
        long getThrough();
    }

    @Query("""
            select count(case when n.read = false then 1 end) as unread,
                   count(case when n.read = false and coalesce(n.seen,false) = false then 1 end) as unseen,
                   coalesce(max(n.id),0) as through
            from Notification n where
            """ + VISIBLE)
    Counts counts(Long recipient, boolean admin);

    @Query("select n from Notification n where " + VISIBLE + " and n.id = :id")
    Optional<Notification> visible(Long recipient, boolean admin, Long id);

    @Modifying
    @Query("update Notification n set n.seen = true where " + VISIBLE +
            " and n.id <= :through and n.read = false and coalesce(n.seen,false) = false")
    void seeThrough(Long recipient, boolean admin, long through);

    @Modifying
    @Query("update Notification n set n.seen = true, n.read = true where " + VISIBLE +
            " and n.id <= :through and n.read = false")
    void readThrough(Long recipient, boolean admin, long through);

    @Query("select n.recipient.id from Notification n where n.deduplicationKey = :key")
    List<Long> recipients(String key);
}
