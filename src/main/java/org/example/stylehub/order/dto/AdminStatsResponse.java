package org.example.stylehub.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AdminStatsResponse {

    private final BigDecimal totalRevenue;
    private final long ordersToday;
    private final long newCustomers;
    private final LocalDateTime lastUpdated;

    public AdminStatsResponse(BigDecimal totalRevenue, long ordersToday, long newCustomers, LocalDateTime lastUpdated) {
        this.totalRevenue = totalRevenue;
        this.ordersToday = ordersToday;
        this.newCustomers = newCustomers;
        this.lastUpdated = lastUpdated;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public long getOrdersToday() {
        return ordersToday;
    }

    public long getNewCustomers() {
        return newCustomers;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
}


