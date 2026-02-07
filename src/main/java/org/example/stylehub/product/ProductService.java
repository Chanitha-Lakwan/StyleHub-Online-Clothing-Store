package org.example.stylehub.product;

import java.math.BigDecimal;
import java.util.List;

import org.example.stylehub.cart.CartItemRepository;
import org.example.stylehub.order.OrderItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderItemRepository orderItemRepository;

    public ProductService(ProductRepository productRepository, CartItemRepository cartItemRepository, OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public List<Product> findByCategory(String category) {
        return productRepository.findByCategoryIgnoreCaseOrderByCreatedAtDesc(category);
    }

    public Product getById(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    @Transactional
    public Product createProduct(String name,
                                 String category,
                                 BigDecimal price,
                                 Integer stock,
                                 String status,
                                 String sku,
                                 String description,
                                 String imageUrl) {
        productRepository.findBySku(sku).ifPresent(existing -> {
            throw new IllegalArgumentException("SKU already exists.");
        });
        Product product = new Product(name, category, price, stock, status, sku, description, imageUrl);
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(Long productId, ProductRequest request) {
        Product product = getById(productId);
        productRepository.findBySku(request.getSku()).ifPresent(existing -> {
            if (!existing.getId().equals(productId)) {
                throw new IllegalArgumentException("SKU already exists.");
            }
        });
        product.updateDetails(
                request.getName(),
                request.getCategory(),
                request.getPrice(),
                request.getStock(),
                request.getStatus(),
                request.getSku(),
                request.getDescription(),
                request.getImageUrl()
        );
        return product;
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product product = getById(productId);
        
        // Set product reference to NULL in order items to preserve order history
        // Order items have denormalized product data (name, sku, image) so they remain intact
        long orderItemCount = orderItemRepository.countByProduct_Id(productId);
        if (orderItemCount > 0) {
            try {
                orderItemRepository.setProductToNullByProductId(productId);
            } catch (Exception e) {
                // If setting to NULL fails (e.g., constraint doesn't allow NULL),
                // throw a helpful error message
                throw new IllegalArgumentException(
                    "Cannot delete product: it is referenced in " + orderItemCount + 
                    " order item(s). The database constraint prevents removing the reference. " +
                    "Consider archiving the product (set status to 'ARCHIVED' or 'INACTIVE') instead of deleting it."
                );
            }
        }
        
        // Delete all cart items that reference this product
        cartItemRepository.deleteByProduct_Id(productId);
        
        // Now safe to delete the product
        productRepository.delete(product);
    }
}

