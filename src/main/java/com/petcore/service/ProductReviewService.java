package com.petcore.service;

import com.petcore.entity.Product;
import com.petcore.entity.ProductReview;
import com.petcore.entity.User;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.ProductReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductReviewService {

    private final ProductReviewRepository reviewRepository;
    private final NotificationService notificationService;

    public List<ProductReview> getAll() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<ProductReview> getApprovedByProductId(Long productId) {
        return reviewRepository.findByProductProductIdAndStatusOrderByCreatedAtDesc(productId, "APPROVED");
    }

    public List<ProductReview> getPendingByProductId(Long productId) {
        return reviewRepository.findByProductProductIdAndStatusOrderByCreatedAtDesc(productId, "PENDING");
    }

    public ProductReview getById(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review", id));
    }

    public double getAverageRating(Long productId) {
        Double avg = reviewRepository.getAverageRatingByProductId(productId);
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0;
    }

    public long getApprovedCount(Long productId) {
        return reviewRepository.countApprovedByProductId(productId);
    }

    public boolean hasUserReviewed(Long userId, Long productId) {
        return reviewRepository.existsByUserUserIdAndProductProductIdAndStatus(userId, productId, "APPROVED")
                || reviewRepository.existsByUserUserIdAndProductProductIdAndStatus(userId, productId, "PENDING");
    }

    @Transactional
    public ProductReview create(User user, Product product, Integer rating, String comment) {
        ProductReview review = new ProductReview();
        review.setUser(user);
        review.setProduct(product);
        review.setRating(rating);
        review.setComment(comment);
        review.setStatus("APPROVED");
        return reviewRepository.save(review);
    }

    @Transactional
    public void updateStatus(Long id, String status) {
        ProductReview review = getById(id);
        review.setStatus(status);
        reviewRepository.save(review);
        if ("APPROVED".equals(status)) {
            notificationService.create(review.getUser(),
                    "Đánh giá đã được duyệt",
                    "Đánh giá của bạn cho sản phẩm \"" + review.getProduct().getName() + "\" đã được hiển thị.",
                    "REVIEW",
                    "product.html?id=" + review.getProduct().getProductId());
        }
    }

    @Transactional
    public void delete(Long id) {
        ProductReview review = getById(id);
        reviewRepository.delete(review);
    }
}
