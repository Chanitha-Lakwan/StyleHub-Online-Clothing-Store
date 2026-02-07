package org.example.stylehub.order;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

import org.example.stylehub.order.dto.AdminStatsResponse;
import org.springframework.stereotype.Service;

@Service
public class AdminDashboardService {

    private static final Set<OrderStatus> REVENUE_STATUSES = EnumSet.of(
            OrderStatus.APPROVED,
            OrderStatus.PROCESSING,
            OrderStatus.COMPLETED
    );

    private final OrderRepository orderRepository;

    public AdminDashboardService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public AdminStatsResponse loadStats() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        BigDecimal totalRevenue = orderRepository.sumTotalByStatuses(REVENUE_STATUSES);
        long ordersToday = orderRepository.countOrdersBetween(startOfDay, endOfDay);
        long newCustomers = orderRepository.countDistinctCustomersSince(LocalDateTime.now().minusDays(7));

        return new AdminStatsResponse(
                totalRevenue == null ? BigDecimal.ZERO : totalRevenue,
                ordersToday,
                newCustomers,
                LocalDateTime.now()
        );
    }
}


