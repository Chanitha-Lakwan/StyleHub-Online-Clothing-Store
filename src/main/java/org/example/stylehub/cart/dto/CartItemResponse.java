package org.example.stylehub.cart.dto;

import java.math.BigDecimal;

import org.example.stylehub.cart.CartItem;

public class CartItemResponse {

    private final Long id;
    private final Long productId;
    private final String productName;
    private final String productSku;
    private final String productImage;
    private final String sizeOption;
    private final String colorOption;
    private final int quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal lineTotal;

    public CartItemResponse(CartItem item) {
        this.id = item.getId();
        this.productId = item.getProduct().getId();
        this.productName = item.getProductName();
        this.productSku = item.getProductSku();
        this.productImage = item.getProductImage();
        this.sizeOption = item.getSizeOption();
        this.colorOption = item.getColorOption();
        this.quantity = item.getQuantity();
        this.unitPrice = item.getUnitPrice();
        this.lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getProductSku() {
        return productSku;
    }

    public String getProductImage() {
        return productImage;
    }

    public String getSizeOption() {
        return sizeOption;
    }

    public String getColorOption() {
        return colorOption;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}

