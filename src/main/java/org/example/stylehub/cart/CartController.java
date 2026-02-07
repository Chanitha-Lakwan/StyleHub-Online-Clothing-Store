package org.example.stylehub.cart;

import java.io.IOException;
import java.util.List;

import org.example.stylehub.cart.dto.CartItemRequest;
import org.example.stylehub.cart.dto.CartItemResponse;
import org.example.stylehub.cart.dto.CheckoutRequest;
import org.example.stylehub.cart.dto.CheckoutResponse;
import org.example.stylehub.cart.dto.UpdateCartItemRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@Validated
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/items")
    public List<CartItemResponse> listItems(@RequestParam("cartToken") @NotBlank String cartToken) {
        return cartService.getCart(cartToken);
    }

    @PostMapping("/items")
    public CartItemResponse addItem(@Valid @RequestBody CartItemRequest request) {
        return cartService.addItem(request);
    }

    @PatchMapping("/items/{itemId}")
    public CartItemResponse updateItem(@PathVariable Long itemId,
                                       @Valid @RequestBody UpdateCartItemRequest request) {
        return cartService.updateQuantity(itemId, request);
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> removeItem(@PathVariable Long itemId,
                                           @RequestParam("cartToken") @NotBlank String cartToken) {
        cartService.removeItem(itemId, cartToken);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return cartService.checkout(request);
    }

    @PostMapping(value = "/checkout-with-receipt", consumes = "multipart/form-data")
    public CheckoutResponse checkoutWithReceipt(@RequestPart("cartToken") @NotBlank String cartToken,
                                                @RequestPart("customerName") @NotBlank String customerName,
                                                @RequestPart("customerEmail") @NotBlank String customerEmail,
                                                @RequestPart("deliveryPhone") @NotBlank String deliveryPhone,
                                                @RequestPart("deliveryAddress") @NotBlank String deliveryAddress,
                                                @RequestPart("receipt") MultipartFile receipt) throws IOException {
        CheckoutRequest request = new CheckoutRequest();
        request.setCartToken(cartToken);
        request.setCustomerName(customerName);
        request.setCustomerEmail(customerEmail);
        request.setDeliveryPhone(deliveryPhone);
        request.setDeliveryAddress(deliveryAddress);
        return cartService.checkoutWithReceipt(request, receipt);
    }
}

