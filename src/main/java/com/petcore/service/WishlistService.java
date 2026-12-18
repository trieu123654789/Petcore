package com.petcore.service;

import com.petcore.entity.Product;
import com.petcore.entity.User;
import com.petcore.entity.Wishlist;
import com.petcore.repository.ProductRepository;
import com.petcore.repository.UserRepository;
import com.petcore.repository.WishlistRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class WishlistService {
    @Autowired private WishlistRepository wishlistRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProductRepository productRepository;

    public List<Wishlist> getUserWishlist(Long userId) {
        return wishlistRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
    }

    public Wishlist addToWishlist(Long userId, Long productId) {
        if (wishlistRepository.existsByUserUserIdAndProductProductId(userId, productId)) {
            throw new RuntimeException("Sản phẩm đã có trong danh sách yêu thích");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        Product product = productRepository.findById(productId).orElseThrow(() -> new RuntimeException("Product not found"));
        Wishlist w = new Wishlist();
        w.setUser(user);
        w.setProduct(product);
        return wishlistRepository.save(w);
    }

    public void removeFromWishlist(Long userId, Long productId) {
        wishlistRepository.deleteByUserUserIdAndProductProductId(userId, productId);
    }

    public boolean isInWishlist(Long userId, Long productId) {
        return wishlistRepository.existsByUserUserIdAndProductProductId(userId, productId);
    }

    public long getCount(Long userId) {
        return wishlistRepository.countByUserUserId(userId);
    }
}
