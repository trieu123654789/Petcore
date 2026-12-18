package com.petcore.service;

import com.petcore.entity.Brand;
import com.petcore.entity.Category;
import com.petcore.entity.Product;
import com.petcore.exception.BadRequestException;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.BrandRepository;
import com.petcore.repository.CategoryRepository;
import com.petcore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;

    public List<Product> getAllProducts(String keyword, Long categoryId, Long brandId,
                                        String targetSpecies, java.math.BigDecimal minPrice,
                                        java.math.BigDecimal maxPrice, String sort) {
        List<Product> result = productRepository.searchActive(
                keyword, categoryId, brandId,
                targetSpecies != null ? targetSpecies.toUpperCase() : null,
                minPrice, maxPrice);
        if (sort != null && !sort.isBlank()) {
            switch (sort) {
                case "price,asc" -> result.sort(java.util.Comparator.comparing(p -> p.getPrice() != null ? p.getPrice() : java.math.BigDecimal.ZERO));
                case "price,desc" -> result.sort(java.util.Comparator.comparing((Product p) -> p.getPrice() != null ? p.getPrice() : java.math.BigDecimal.ZERO).reversed());
                case "name,asc" -> result.sort(java.util.Comparator.comparing(p -> p.getName() != null ? p.getName() : ""));
                case "name,desc" -> result.sort(java.util.Comparator.comparing((Product p) -> p.getName() != null ? p.getName() : "").reversed());
                case "newest" -> result.sort(java.util.Comparator.comparing((Product p) -> p.getCreatedAt() != null ? p.getCreatedAt() : java.time.LocalDateTime.MIN).reversed());
            }
        }
        return result;
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    public List<Category> getCategories() {
        return categoryRepository.findAll();
    }

    public List<Brand> getBrands() {
        return brandRepository.findAll();
    }

    public List<Product> getLowStockProducts(int threshold) {
        return productRepository.findByStatusAndStockQuantityLessThan("ACTIVE", threshold);
    }

    public Product createProduct(Product product) {
        if (product.getPrice() == null || product.getPrice().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Giá sản phẩm phải lớn hơn 0");
        }
        if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
            throw new IllegalArgumentException("Số lượng tồn kho không được âm");
        }
        product.setStatus("ACTIVE");
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product updated) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setName(updated.getName());
        product.setDescription(updated.getDescription());
        product.setPrice(updated.getPrice());
        product.setSalePrice(updated.getSalePrice());
        product.setStockQuantity(updated.getStockQuantity());
        product.setKcalIndex(updated.getKcalIndex());
        product.setNutritionInfo(updated.getNutritionInfo());
        product.setTargetSpecies(updated.getTargetSpecies());
        product.setCategory(updated.getCategory());
        product.setBrand(updated.getBrand());
        product.setImageUrl(updated.getImageUrl());
        return productRepository.save(product);
    }

    public void deactivateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setStatus("INACTIVE");
        productRepository.save(product);
    }

    public Category createCategory(Category category) {
        return categoryRepository.save(category);
    }

    public Brand createBrand(Brand brand) {
        return brandRepository.save(brand);
    }
}
