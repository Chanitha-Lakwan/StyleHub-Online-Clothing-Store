package org.example.stylehub.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CartItemRequest {

    @NotBlank
    @Size(max = 64)
    private String cartToken;

    @NotNull
    private Long productId;

    @Min(1)
    private int quantity = 1;

    @Size(max = 32)
    private String sizeOption;

    @Size(max = 32)
    private String colorOption;

    public String getCartToken() {
        return cartToken;
    }

    public void setCartToken(String cartToken) {
        this.cartToken = cartToken;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getSizeOption() {
        return sizeOption;
    }

    public void setSizeOption(String sizeOption) {
        this.sizeOption = sizeOption;
    }

    public String getColorOption() {
        return colorOption;
    }

    public void setColorOption(String colorOption) {
        this.colorOption = colorOption;
    }
}

