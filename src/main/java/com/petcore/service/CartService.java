package com.petcore.service;

import com.petcore.dto.request.CartItemRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.CartItemResponse;
import com.petcore.dto.response.CartResponse;
import com.petcore.entity.Cart;
import com.petcore.entity.CartItem;
import com.petcore.entity.Product;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.CartItemRepository;
import com.petcore.repository.CartRepository;
import com.petcore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartResponse getCart(Long userId) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        List<CartItem> items = cartItemRepository.findByCartCartId(cart.getCartId());
        List<CartItemResponse> itemResponses = items.stream()
                .map(this::toCartItemResponse)
                .collect(Collectors.toList());
        BigDecimal total = itemResponses.stream()
                .map(i -> i.getSubtotal() != null ? i.getSubtotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return CartResponse.builder()
                .cartId(cart.getCartId())
                .items(itemResponses)
                .totalAmount(total)
                .build();
    }

    @Transactional
    public ApiResponse<Void> addItem(Long userId, CartItemRequest req) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", req.getProductId()));
        if (!"ACTIVE".equals(product.getStatus())) {
            return ApiResponse.error("Sản phẩm không còn bán");
        }
        if (product.getStockQuantity() < req.getQuantity()) {
            return ApiResponse.error("Sản phẩm \"" + product.getName() + "\" không đủ hàng");
        }
        Optional<CartItem> existing = cartItemRepository.findByCartCartIdAndProductProductId(cart.getCartId(), req.getProductId());
        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + req.getQuantity());
            cartItemRepository.save(item);
        } else {
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setProduct(product);
            newItem.setQuantity(req.getQuantity());
            newItem.setPriceAtAdd(product.getPrice());
            cartItemRepository.save(newItem);
        }
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
        return ApiResponse.ok("Thêm vào giỏ hàng thành công", null);
    }

    @Transactional
    public ApiResponse<Void> updateItemQuantity(Long userId, Long cartItemId, int quantity) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", cartItemId));
        if (!item.getCart().getCartId().equals(cart.getCartId())) {
            return ApiResponse.error("Sản phẩm không thuộc giỏ hàng của bạn");
        }
        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            if (item.getProduct().getStockQuantity() < quantity) {
                return ApiResponse.error("Sản phẩm không đủ hàng");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
        return ApiResponse.ok("Cập nhật số lượng thành công", null);
    }

    @Transactional
    public ApiResponse<Void> removeItem(Long userId, Long cartItemId) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", cartItemId));
        if (!item.getCart().getCartId().equals(cart.getCartId())) {
            return ApiResponse.error("Sản phẩm không thuộc giỏ hàng của bạn");
        }
        cartItemRepository.delete(item);
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
        return ApiResponse.ok("Xóa sản phẩm khỏi giỏ hàng thành công", null);
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        cartItemRepository.deleteByCartCartId(cart.getCartId());
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
    }

    private CartItemResponse toCartItemResponse(CartItem item) {
        return CartItemResponse.builder()
                .cartItemId(item.getCartItemId())
                .productId(item.getProduct().getProductId())
                .productName(item.getProduct().getName())
                .productImage(item.getProduct().getImageUrl())
                .priceAtAdd(item.getPriceAtAdd())
                .quantity(item.getQuantity())
                .subtotal(item.getPriceAtAdd().multiply(BigDecimal.valueOf(item.getQuantity())))
                .build();
    }
}
