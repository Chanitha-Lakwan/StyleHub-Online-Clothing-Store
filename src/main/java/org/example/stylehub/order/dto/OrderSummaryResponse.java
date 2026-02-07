package org.example.stylehub.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.example.stylehub.order.CustomerOrder;
import org.example.stylehub.order.OrderItem;
import org.example.stylehub.order.OrderStatus;

public class OrderSummaryResponse {

    private final Long id;
    private final String orderNumber;
    private final String customerName;
    private final String customerEmail;
    private final String deliveryPhone;
    private final String deliveryAddress;
    private final BigDecimal total;
    private final boolean hasReceipt;
    private final OrderStatus status;
    private final LocalDateTime createdAt;
    private final List<OrderLineResponse> items;

    public OrderSummaryResponse(CustomerOrder order) {
        this.id = order.getId();
        this.orderNumber = order.getOrderNumber();
        this.customerName = order.getCustomerName();
        this.customerEmail = order.getCustomerEmail();
        this.deliveryPhone = order.getDeliveryPhone();
        this.deliveryAddress = order.getDeliveryAddress();
        this.total = order.getTotal();
        this.hasReceipt = order.getPaymentReceiptPath() != null && !order.getPaymentReceiptPath().isBlank();
        this.status = order.getStatus();
        this.createdAt = order.getCreatedAt();
        this.items = order.getItems().stream()
                .map(OrderLineResponse::new)
                .toList();
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getDeliveryPhone() {
        return deliveryPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public boolean isHasReceipt() {
        return hasReceipt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderLineResponse> getItems() {
        return items;
    }

    public static class OrderLineResponse {
        private final String productName;
        private final Integer quantity;
        private final BigDecimal unitPrice;

        public OrderLineResponse(OrderItem item) {
            this.productName = item.getProductName();
            this.quantity = item.getQuantity();
            this.unitPrice = item.getUnitPrice();
        }

        public String getProductName() {
            return productName;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }
    }
}

