package org.example.stylehub.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(SUM(o.total), 0) FROM CustomerOrder o WHERE o.status IN :statuses")
    BigDecimal sumTotalByStatuses(@Param("statuses") Set<OrderStatus> statuses);

    @Query("SELECT COUNT(o) FROM CustomerOrder o WHERE o.createdAt >= :start AND o.createdAt < :end")
    long countOrdersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(DISTINCT o.customerEmail) FROM CustomerOrder o WHERE o.createdAt >= :since")
    long countDistinctCustomersSince(@Param("since") LocalDateTime since);
}

