package org.example.stylehub.order;

import java.util.List;

import org.example.stylehub.cart.CartItemRepository;
import org.example.stylehub.order.dto.OrderSummaryResponse;
import org.example.stylehub.product.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;

    public OrderService(OrderRepository orderRepository,
                        CartItemRepository cartItemRepository) {
        this.orderRepository = orderRepository;
        this.cartItemRepository = cartItemRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> listOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(OrderSummaryResponse::new)
                .toList();
    }

    @Transactional
    public OrderSummaryResponse updateStatus(Long orderId, OrderStatus status) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (shouldReduceStock(order, status)) {
            order.getItems().forEach(item -> {
                Product product = item.getProduct();
                if (product != null) {
                    product.decreaseStock(item.getQuantity());
                }
            });
        }
        order.setStatus(status);
        return new OrderSummaryResponse(order);
    }

    private boolean shouldReduceStock(CustomerOrder order, OrderStatus nextStatus) {
        return nextStatus == OrderStatus.APPROVED && order.getStatus() != OrderStatus.APPROVED;
    }

    @Transactional
    public void deleteApprovedOrder(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (!canDelete(order)) {
            throw new IllegalStateException("Only approved or rejected orders can be deleted.");
        }
        cartItemRepository.deleteByOrder(order);
        orderRepository.delete(order);
    }

    private boolean canDelete(CustomerOrder order) {
        return order.getStatus() == OrderStatus.APPROVED || order.getStatus() == OrderStatus.REJECTED;
    }
}

