package com.caceres.embutidos.repository;

import com.caceres.embutidos.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("""
            select p from Product p where p.active = true and p.stock <= p.minimumStock
            and not exists (select n.id from Notification n where n.recipient.id = :recipient
              and n.type = LOW_STOCK and n.targetPath = concat('/stock/', cast(p.id as string))
              and (p.stockCycle is null or n.deduplicationKey = concat('LOW_STOCK:product:',cast(p.id as string),':',p.stockCycle)))
            """)
    List<Product> findLowStock(Long recipient);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findForUpdateById(Long id);
}
