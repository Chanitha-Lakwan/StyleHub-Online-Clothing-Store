package org.example.stylehub.order;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.example.stylehub.order.dto.OrderStatusUpdateRequest;
import org.example.stylehub.order.dto.OrderSummaryResponse;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderRepository orderRepository;

    public OrderController(OrderService orderService, OrderRepository orderRepository) {
        this.orderService = orderService;
        this.orderRepository = orderRepository;
    }

    @GetMapping
    public List<OrderSummaryResponse> listOrders() {
        return orderService.listOrders();
    }

    @PatchMapping("/{orderId}/status")
    public OrderSummaryResponse updateStatus(@PathVariable Long orderId,
                                             @Valid @RequestBody OrderStatusUpdateRequest request) {
        return orderService.updateStatus(orderId, request.getStatus());
    }

    @DeleteMapping("/{orderId}")
    public void deleteApprovedOrder(@PathVariable Long orderId) {
        orderService.deleteApprovedOrder(orderId);
    }

    @GetMapping("/{orderId}/receipt")
    public ResponseEntity<Resource> viewReceipt(@PathVariable Long orderId) throws MalformedURLException {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        String receiptPath = order.getPaymentReceiptPath();
        if (receiptPath == null || receiptPath.isBlank()) {
            throw new IllegalStateException("No receipt uploaded for this order.");
        }
        Path file = Path.of(receiptPath);
        if (!Files.exists(file)) {
            throw new IllegalStateException("Receipt file not found on server.");
        }
        Resource resource = new UrlResource(file.toUri());
        String contentType;
        try {
            contentType = Files.probeContentType(file);
        } catch (Exception ex) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + file.getFileName().toString().replace("\"", "") + "\"")
                .body(resource);
    }
}

