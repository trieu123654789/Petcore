package com.petcore.service;

import com.petcore.entity.Coupon;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    public List<Coupon> getAll() {
        return couponRepository.findAll();
    }

    public Coupon getById(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
    }

    public Coupon getByCode(String code) {
        return couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new ResourceNotFoundException("Mã giảm giá không tồn tại"));
    }

    @Transactional
    public Coupon create(Coupon coupon) {
        if (coupon.getDiscountValue() == null || coupon.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá trị giảm giá phải lớn hơn 0");
        }
        if (!"PERCENT".equals(coupon.getDiscountType()) && !"FIXED".equals(coupon.getDiscountType())) {
            throw new IllegalArgumentException("Loại giảm giá phải là PERCENT hoặc FIXED");
        }
        if ("PERCENT".equals(coupon.getDiscountType()) && coupon.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Phần trăm giảm giá không được vượt quá 100%");
        }
        if (coupon.getStartDate() != null && coupon.getEndDate() != null && coupon.getEndDate().isBefore(coupon.getStartDate())) {
            throw new IllegalArgumentException("Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsageLimit() < 0) {
            throw new IllegalArgumentException("Giới hạn sử dụng không được âm");
        }
        coupon.setCode(coupon.getCode().toUpperCase().trim());
        coupon.setUsedCount(0);
        return couponRepository.save(coupon);
    }

    @Transactional
    public Coupon update(Long id, Coupon updated) {
        Coupon coupon = getById(id);
        coupon.setCode(updated.getCode().toUpperCase().trim());
        coupon.setDiscountType(updated.getDiscountType());
        coupon.setDiscountValue(updated.getDiscountValue());
        coupon.setMinOrderAmount(updated.getMinOrderAmount());
        coupon.setMaxDiscountAmount(updated.getMaxDiscountAmount());
        coupon.setStartDate(updated.getStartDate());
        coupon.setEndDate(updated.getEndDate());
        coupon.setUsageLimit(updated.getUsageLimit());
        coupon.setActive(updated.getActive());
        return couponRepository.save(coupon);
    }

    @Transactional
    public void delete(Long id) {
        Coupon coupon = getById(id);
        couponRepository.delete(coupon);
    }

    @Transactional
    public void toggleActive(Long id) {
        Coupon coupon = getById(id);
        coupon.setActive(!coupon.getActive());
        couponRepository.save(coupon);
    }

    public BigDecimal validateAndCalculateDiscount(String code, BigDecimal orderAmount) {
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new RuntimeException("Mã giảm giá không tồn tại"));

        if (!coupon.getActive()) {
            throw new RuntimeException("Mã giảm giá đã bị vô hiệu hóa");
        }
        if (coupon.getStartDate() != null && LocalDateTime.now().isBefore(coupon.getStartDate())) {
            throw new RuntimeException("Mã giảm giá chưa đến thời hạn sử dụng");
        }
        if (coupon.getEndDate() != null && LocalDateTime.now().isAfter(coupon.getEndDate())) {
            throw new RuntimeException("Mã giảm giá đã hết hạn");
        }
        if (coupon.getUsageLimit() > 0 && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new RuntimeException("Mã giảm giá đã hết lượt sử dụng");
        }
        if (coupon.getMinOrderAmount() != null && orderAmount.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new RuntimeException("Đơn hàng chưa đạt giá trị tối thiểu " + coupon.getMinOrderAmount() + " VNĐ");
        }

        BigDecimal discount;
        if ("PERCENT".equals(coupon.getDiscountType())) {
            discount = orderAmount.multiply(coupon.getDiscountValue()).divide(BigDecimal.valueOf(100));
            if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = coupon.getDiscountValue();
            if (discount.compareTo(orderAmount) > 0) {
                discount = orderAmount;
            }
        }
        return discount;
    }

    @Transactional
    public void incrementUsage(Long couponId) {
        Coupon coupon = couponRepository.findByIdWithPessimisticLock(couponId)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon", couponId));
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);
    }
}
