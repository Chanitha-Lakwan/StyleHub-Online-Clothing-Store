package org.example.stylehub.cart;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.example.stylehub.cart.dto.CartItemRequest;
import org.example.stylehub.cart.dto.CartItemResponse;
import org.example.stylehub.cart.dto.CheckoutRequest;
import org.example.stylehub.cart.dto.CheckoutResponse;
import org.example.stylehub.cart.dto.CheckoutResponse.OrderItemSummary;
import org.example.stylehub.cart.dto.UpdateCartItemRequest;
import org.example.stylehub.order.CustomerOrder;
import org.example.stylehub.order.OrderItem;
import org.example.stylehub.order.OrderRepository;
import org.example.stylehub.product.Product;
import org.example.stylehub.product.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CartService {

    private static final BigDecimal FLAT_SHIPPING = BigDecimal.valueOf(5.99);

    private final CartItemRepository cartItemRepository;
    private final ProductService productService;
    private final OrderRepository orderRepository;

    public CartService(CartItemRepository cartItemRepository,
                       ProductService productService,
                       OrderRepository orderRepository) {
        this.cartItemRepository = cartItemRepository;
        this.productService = productService;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<CartItemResponse> getCart(String cartToken) {
        return cartItemRepository.findByCartTokenAndStatusOrderByCreatedAtAsc(cartToken, CartItemStatus.IN_CART)
                .stream()
                .map(CartItemResponse::new)
                .toList();
    }

    @Transactional
    public CartItemResponse addItem(CartItemRequest request) {
        Product product = productService.getById(request.getProductId());
        String size = normalizeOption(request.getSizeOption());
        String color = normalizeOption(request.getColorOption());

        CartItem cartItem = cartItemRepository
                .findByCartTokenAndProduct_IdAndSizeOptionAndColorOptionAndStatus(
                        request.getCartToken(),
                        product.getId(),
                        size,
                        color,
                        CartItemStatus.IN_CART
                )
                .orElseGet(() -> createCartItem(request.getCartToken(), product, size, color));

        cartItem.setQuantity(cartItem.getQuantity() + request.getQuantity());
        return new CartItemResponse(cartItemRepository.save(cartItem));
    }

    @Transactional
    public CartItemResponse updateQuantity(Long itemId, UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findByIdAndCartToken(itemId, request.getCartToken())
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        item.setQuantity(request.getQuantity());
        return new CartItemResponse(cartItemRepository.save(item));
    }

    @Transactional
    public void removeItem(Long itemId, String cartToken) {
        CartItem item = cartItemRepository.findByIdAndCartToken(itemId, cartToken)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));
        cartItemRepository.delete(item);
    }

    @Transactional
    public CheckoutResponse checkout(CheckoutRequest request) {
        try {
            return checkoutWithReceipt(request, null);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to process checkout right now.", ex);
        }
    }

    @Transactional
    public CheckoutResponse checkoutWithReceipt(CheckoutRequest request, MultipartFile receipt) throws IOException {
        List<CartItem> items = cartItemRepository
                .findByCartTokenAndStatusOrderByCreatedAtAsc(request.getCartToken(), CartItemStatus.IN_CART);
        if (items.isEmpty()) {
            throw new IllegalStateException("Your cart is empty.");
        }

        CustomerOrder order = extractOrderSkeleton(request);
        if (receipt != null && !receipt.isEmpty()) {
            String storedPath = storeReceipt(order.getOrderNumber(), receipt);
            order.setPaymentReceiptPath(storedPath);
        }

        BigDecimal subtotal = items.stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        order.setSubtotal(subtotal);
        order.setShipping(FLAT_SHIPPING);
        order.setTotal(subtotal.add(FLAT_SHIPPING));

        List<OrderItemSummary> orderSummaries = items.stream()
                .map(item -> {
                    OrderItem orderItem = new OrderItem();
                    orderItem.setProduct(item.getProduct());
                    orderItem.setProductName(item.getProductName());
                    orderItem.setProductSku(item.getProductSku());
                    orderItem.setProductImage(item.getProductImage());
                    orderItem.setSizeOption(item.getSizeOption());
                    orderItem.setColorOption(item.getColorOption());
                    orderItem.setQuantity(item.getQuantity());
                    orderItem.setUnitPrice(item.getUnitPrice());
                    order.addItem(orderItem);

                    item.setStatus(CartItemStatus.ORDERED);
                    item.setOrder(order);

                    return new OrderItemSummary(
                            item.getProductName(),
                            item.getQuantity(),
                            item.getUnitPrice()
                    );
                })
                .toList();

        CustomerOrder savedOrder = orderRepository.save(order);
        cartItemRepository.saveAll(items);

        return new CheckoutResponse(savedOrder, orderSummaries);
    }

    private CartItem createCartItem(String cartToken, Product product, String size, String color) {
        CartItem newItem = new CartItem();
        newItem.setCartToken(cartToken);
        newItem.setProduct(product);
        newItem.setProductName(product.getName());
        newItem.setProductSku(product.getSku());
        newItem.setProductImage(product.getImageUrl());
        newItem.setUnitPrice(product.getPrice());
        newItem.setQuantity(0);
        newItem.setSizeOption(size);
        newItem.setColorOption(color);
        return newItem;
    }

    private String normalizeOption(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String generateOrderNumber() {
        return "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private CustomerOrder extractOrderSkeleton(CheckoutRequest request) {
        CustomerOrder order = new CustomerOrder();
        order.setOrderNumber(generateOrderNumber());
        order.setCartToken(request.getCartToken());
        order.setCustomerName(request.getCustomerName());
        order.setCustomerEmail(request.getCustomerEmail());
        order.setDeliveryPhone(request.getDeliveryPhone());
        order.setDeliveryAddress(request.getDeliveryAddress());
        return order;
    }

    private String storeReceipt(String orderNumber, MultipartFile receipt) throws IOException {
        String extension = "";
        String original = receipt.getOriginalFilename();
        if (original != null && original.contains(".")) {
            extension = original.substring(original.lastIndexOf('.'));
        }
        Path uploadDir = Path.of("uploads", "receipts");
        Files.createDirectories(uploadDir);
        Path targetFile = uploadDir.resolve(orderNumber + extension);
        Files.write(targetFile, receipt.getBytes());
        return targetFile.toString();
    }
}

