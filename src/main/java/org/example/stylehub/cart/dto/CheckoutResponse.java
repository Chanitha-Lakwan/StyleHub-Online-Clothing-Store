package org.example.stylehub.cart.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.example.stylehub.order.CustomerOrder;

public class CheckoutResponse {

    private final String orderNumber;
    private final LocalDateTime createdAt;
    private final String customerName;
    private final String customerEmail;
    private final BigDecimal subtotal;
    private final BigDecimal shipping;
    private final BigDecimal total;
    private final List<OrderItemSummary> items;

    public CheckoutResponse(CustomerOrder order, List<OrderItemSummary> items) {
        this.orderNumber = order.getOrderNumber();
        this.createdAt = order.getCreatedAt();
        this.customerName = order.getCustomerName();
        this.customerEmail = order.getCustomerEmail();
        this.subtotal = order.getSubtotal();
        this.shipping = order.getShipping();
        this.total = order.getTotal();
        this.items = items;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getShipping() {
        return shipping;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public List<OrderItemSummary> getItems() {
        return items;
    }

    public static class OrderItemSummary {
        private final String productName;
        private final int quantity;
        private final BigDecimal unitPrice;

        public OrderItemSummary(String productName, int quantity, BigDecimal unitPrice) {
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public String getProductName() {
            return productName;
        }

        public int getQuantity() {
            return quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }
    }
}

