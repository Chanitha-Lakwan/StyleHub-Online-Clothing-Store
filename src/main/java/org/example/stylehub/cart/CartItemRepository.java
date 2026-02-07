package org.example.stylehub.cart;

import java.util.List;
import java.util.Optional;

import org.example.stylehub.order.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByCartTokenAndStatusOrderByCreatedAtAsc(String cartToken, CartItemStatus status);

    Optional<CartItem> findByIdAndCartToken(Long id, String cartToken);

    Optional<CartItem> findByCartTokenAndProduct_IdAndSizeOptionAndColorOptionAndStatus(
            String cartToken,
            Long productId,
            String sizeOption,
            String colorOption,
            CartItemStatus status
    );

    void deleteByOrder(CustomerOrder order);

    List<CartItem> findByProduct_Id(Long productId);

    void deleteByProduct_Id(Long productId);
}

