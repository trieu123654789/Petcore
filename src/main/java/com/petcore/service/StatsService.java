package com.petcore.service;

import com.petcore.entity.*;
import com.petcore.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class    StatsService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;

    public Map<String, Object> getRevenue(LocalDate from, LocalDate to) {
        LocalDateTime startDt = from.atStartOfDay();
        LocalDateTime endDt = to.atTime(23, 59, 59);
        Double total = orderRepository.getRevenueByDateRange(startDt, endDt);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRevenue", total != null ? BigDecimal.valueOf(total) : BigDecimal.ZERO);
        result.put("from", from.toString());
        result.put("to", to.toString());
        return result;
    }

    public List<Map<String, Object>> getDailyRevenue(LocalDate from, LocalDate to) {
        LocalDateTime startDt = from.atStartOfDay();
        LocalDateTime endDt = to.atTime(23, 59, 59);
        List<Object[]> rows = orderRepository.getDailyRevenue(startDt, endDt);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("date", row[0].toString());
            entry.put("revenue", row[1]);
            result.add(entry);
        }
        return result;
    }

    public List<Map<String, Object>> getTopProducts(int limit, LocalDate from, LocalDate to) {
        LocalDateTime startDt = from.atStartOfDay();
        LocalDateTime endDt = to.atTime(23, 59, 59);

        List<Object[]> rows = orderRepository.getTopSellingProductsInRange(
                startDt, endDt, PageRequest.of(0, limit));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("productId", row[0]);
            entry.put("productName", row[1]);
            entry.put("totalQuantity", ((Number) row[2]).intValue());
            entry.put("totalRevenue", row[3]);
            result.add(entry);
        }
        return result;
    }

    public Map<String, Long> getOrderStatusCounts(LocalDate from, LocalDate to) {
        Map<String, Long> counts = new LinkedHashMap<>();
        LocalDateTime startDt = from.atStartOfDay();
        LocalDateTime endDt = to.atTime(23, 59, 59);
        String[] statuses = {"PENDING", "CONFIRMED", "SHIPPING", "COMPLETED", "CANCELLED"};
        for (String status : statuses) {
            counts.put(status, orderRepository.countByStatusAndDateRange(status, startDt, endDt));
        }
        return counts;
    }

    public long getNewUsers(LocalDate from, LocalDate to) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.atTime(23, 59, 59);
        return userRepository.countByCreatedAtBetween(fromDt, toDt);
    }

    public Map<String, Object> getChatbotStats(LocalDate from, LocalDate to) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.atTime(23, 59, 59);

        long sessionCount = chatSessionRepository.countByStartedAtBetween(fromDt, toDt);
        long messageCount = chatMessageRepository.countBySessionStartedAtBetween(fromDt, toDt);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionCount", sessionCount);
        result.put("messageCount", messageCount);
        return result;
    }

    public List<Product> getLowStockProducts(int threshold) {
        return productRepository.findByStatusAndStockQuantityLessThan("ACTIVE", threshold);
    }
}
