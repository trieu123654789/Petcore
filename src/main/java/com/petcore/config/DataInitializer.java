package com.petcore.config;

import com.petcore.entity.*;
import com.petcore.exception.BadRequestException;
import com.petcore.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final CouponRepository couponRepository;
    private final ShippingPartnerRepository shippingPartnerRepository;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Checking seed data...");

        // Categories
        Category catFood = getOrCreateCategory("Thức ăn", "Thức ăn khô, ướt cho chó & mèo");
        Category catAccessories = getOrCreateCategory("Phụ kiện", "Dây dắt, vòng cổ, bát ăn, quần áo...");
        Category catToys = getOrCreateCategory("Đồ chơi", "Đồ chơi cho chó & mèo");
        Category catHealth = getOrCreateCategory("Chăm sóc sức khỏe", "Vitamin, dầu gội, kem đánh răng...");
        Category catLitter = getOrCreateCategory("Vệ sinh", "Cát vệ sinh, khăn ướt, nước rửa...");
        Category catTreats = getOrCreateCategory("Bánh & Snack", "Bánh thưởng, snack cho chó & mèo");

        // Brands
        Brand bRoyalCanin = getOrCreateBrand("Royal Canin", "Pháp");
        Brand bWhiskas = getOrCreateBrand("Whiskas", "Mỹ");
        Brand bPedigree = getOrCreateBrand("Pedigree", "Mỹ");
        Brand bCatChow = getOrCreateBrand("Cat Chow", "Thụy Sĩ");
        Brand bFlexi = getOrCreateBrand("Flexi", "Đức");
        Brand bKong = getOrCreateBrand("Kong", "Mỹ");
        Brand bHartz = getOrCreateBrand("Hartz", "Mỹ");
        Brand bMeo = getOrCreateBrand("MeoO", "Việt Nam");
        Brand bChaoCau = getOrCreateBrand("Cháo Cầu Vồng", "Việt Nam");
        Brand bBichon = getOrCreateBrand("Bichon Pet", "Việt Nam");

        int count = 0;

        // Thức ăn
        count += createIfMissing("Royal Canin Indoor 27", "Thức ăn cho mèo sống trong nhà", new BigDecimal("285000"), 50, "images/item1.jpg", new BigDecimal("3800"), "Protein 27%, Fat 15%", "CAT", catFood, bRoyalCanin);
        count += createIfMissing("Whiskas Adult Salmon", "Thức ăn hạt cho mèo vị cá hồi", new BigDecimal("165000"), 80, "images/item2.jpg", new BigDecimal("3500"), "Protein 30%, Fat 12%", "CAT", catFood, bWhiskas);
        count += createIfMissing("Pedigree Adult Chicken", "Thức ăn hạt cho chó trưởng thành vị gà", new BigDecimal("195000"), 60, "images/item3.jpg", new BigDecimal("3600"), "Protein 25%, Fat 12%", "DOG", catFood, bPedigree);
        count += createIfMissing("Cat Chow Tuna", "Thức ăn cho mèo vị cá ngừ", new BigDecimal("145000"), 70, "images/item4.jpg", new BigDecimal("3700"), "Protein 32%, Fat 14%", "CAT", catFood, bCatChow);

        // Phụ kiện
        count += createIfMissing("Dây dắt Flexi Classic", "Dây dắt tự động kéo dài 5m", new BigDecimal("320000"), 30, "images/item5.jpg", BigDecimal.ZERO, "", "BOTH", catAccessories, bFlexi);
        count += createIfMissing("Vòng cổ LED phát sáng", "Vòng cổ phát sáng ban đêm", new BigDecimal("89000"), 100, "images/item6.jpg", BigDecimal.ZERO, "", "BOTH", catAccessories, bMeo);
        count += createIfMissing("Bát ăn inox đôi", "Bát ăn đôi bằng inox 304", new BigDecimal("125000"), 45, "images/item7.jpg", BigDecimal.ZERO, "", "BOTH", catAccessories, bBichon);

        // Đồ chơi
        count += createIfMissing("Kong Classic Red", "Đồ chơi nhồi bông kinh điển", new BigDecimal("250000"), 40, "images/item8.jpg", BigDecimal.ZERO, "", "DOG", catToys, bKong);
        count += createIfMissing("Que cắn rope twist", "Que cắn rope bằng bông xoắn", new BigDecimal("75000"), 90, "images/item9.jpg", BigDecimal.ZERO, "", "DOG", catToys, bMeo);
        count += createIfMissing("Đuôi lông vũ giả mèo", "Đồ chơi đuôi lông vũ trên đế lò xo", new BigDecimal("55000"), 120, "images/item10.jpg", BigDecimal.ZERO, "", "CAT", catToys, bMeo);

        // Chăm sóc sức khỏe
        count += createIfMissing("Vitamin cho chó Nutriplus", "Thực phẩm chức năng bổ sung vitamin", new BigDecimal("180000"), 35, "images/item11.jpg", BigDecimal.ZERO, "", "DOG", catHealth, bHartz);
        count += createIfMissing("Dầu gội mèo Bio Love", "Dầu gội thảo dược dành cho mèo", new BigDecimal("95000"), 60, "images/item12.jpg", BigDecimal.ZERO, "", "CAT", catHealth, bBichon);
        count += createIfMissing("Kem đánh răng Petsmile", "Kem đánh răng chuẩn veterinary", new BigDecimal("145000"), 25, "images/item13.jpg", BigDecimal.ZERO, "", "BOTH", catHealth, bHartz);

        // Vệ sinh
        count += createIfMissing("Cát vệ sinh bentonite", "Cát vệ sinh hút ẩm tốt", new BigDecimal("65000"), 200, "images/item14.jpg", BigDecimal.ZERO, "", "CAT", catLitter, bMeo);
        count += createIfMissing("Khăn ướt đa năng", "Khăn ướt không hương", new BigDecimal("35000"), 150, "images/item15.jpg", BigDecimal.ZERO, "", "BOTH", catLitter, bMeo);

        // Snack
        count += createIfMissing("Snack thịt gà sấy khô", "Snack thịt gà sấy khô 100% tự nhiên", new BigDecimal("79000"), 100, "images/item16.jpg", new BigDecimal("3200"), "Protein 65%, Fat 5%", "BOTH", catTreats, bChaoCau);
        count += createIfMissing("Bánh thưởng cá hồi Royal Canin", "Bánh thưởng cá hồi cho mèo", new BigDecimal("65000"), 80, "images/item1.jpg", new BigDecimal("3400"), "Protein 40%, Fat 8%", "CAT", catTreats, bRoyalCanin);
        count += createIfMissing("Pedigree Junior Chicken", "Thức ăn cho chó con vị gà", new BigDecimal("175000"), 45, "images/item2.jpg", new BigDecimal("3800"), "Protein 29%, Fat 14%", "DOG", catFood, bPedigree);

        // Coupons
        int couponCount = 0;
        couponCount += createCouponIfMissing("WELCOME10", "PERCENT", new BigDecimal("10"), new BigDecimal("100000"), new BigDecimal("50000"), 100);
        couponCount += createCouponIfMissing("FREESHIP", "FIXED", new BigDecimal("30000"), new BigDecimal("200000"), new BigDecimal("30000"), 50);
        couponCount += createCouponIfMissing("SALE20", "PERCENT", new BigDecimal("20"), new BigDecimal("500000"), new BigDecimal("100000"), 30);

        // Shipping partners
        int shipCount = 0;
        shipCount += createShippingPartnerIfMissing("Giao hàng tiêu chuẩn", "1900 68 68");
        shipCount += createShippingPartnerIfMissing("Giao hàng nhanh", "1900 68 68");
        shipCount += createShippingPartnerIfMissing("Giao trong ngày", "1900 68 68");

        log.info("Seed complete: {} new products, {} coupons, {} shipping partners added", count, couponCount, shipCount);
    }

    private Category getOrCreateCategory(String name, String desc) {
        return categoryRepository.findByName(name)
                .orElseGet(() -> categoryRepository.save(new Category(null, name, desc, null)));
    }

    private Brand getOrCreateBrand(String name, String origin) {
        return brandRepository.findByName(name)
                .orElseGet(() -> brandRepository.save(new Brand(null, name, origin, null)));
    }

    private int createIfMissing(String name, String desc, BigDecimal price, int stock, String img,
                                BigDecimal kcal, String nutrition, String species,
                                Category cat, Brand brand) {
        if (productRepository.findByName(name).isPresent()) return 0;

        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setPrice(price);
        p.setStockQuantity(stock);
        p.setImageUrl(img);
        p.setKcalIndex(kcal);
        p.setNutritionInfo(nutrition != null && !nutrition.isBlank() ? nutrition : "N/A");
        p.setTargetSpecies(species);
        p.setStatus("ACTIVE");
        p.setCreatedAt(LocalDateTime.now().minusDays((long)(Math.random() * 30)));
        p.setCategory(cat);
        p.setBrand(brand);
        p = productRepository.save(p);

        ProductImage pi = new ProductImage();
        pi.setProduct(p);
        pi.setImageUrl(img);
        pi.setSortOrder(0);
        pi.setIsPrimary(true);
        productImageRepository.save(pi);
        return 1;
    }

    private int createCouponIfMissing(String code, String discountType, BigDecimal value, BigDecimal minOrder, BigDecimal maxDisc, int limit) {
        if (couponRepository.existsByCodeIgnoreCase(code)) return 0;

        Coupon c = new Coupon();
        c.setCode(code);
        c.setDiscountType(discountType);
        c.setDiscountValue(value);
        c.setMinOrderAmount(minOrder);
        c.setMaxDiscountAmount(maxDisc);
        c.setStartDate(LocalDateTime.now().minusDays(1));
        c.setEndDate(LocalDateTime.now().plusMonths(3));
        c.setUsageLimit(limit);
        c.setUsedCount(0);
        c.setActive(true);
        c.setCreatedAt(LocalDateTime.now());
        couponRepository.save(c);
        return 1;
    }

    private int createShippingPartnerIfMissing(String name, String phone) {
        if (shippingPartnerRepository.findByName(name).isPresent()) return 0;

        ShippingPartner sp = new ShippingPartner();
        sp.setName(name);
        sp.setContactPhone(phone);
        sp.setStatus("ACTIVE");
        shippingPartnerRepository.save(sp);
        return 1;
    }
}
