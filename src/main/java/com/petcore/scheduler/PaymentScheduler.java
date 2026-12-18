package com.petcore.scheduler;

import com.petcore.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentScheduler {

    private final OrderService orderService;

    @Scheduled(fixedRate = 60_000)
    public void cancelUnpaidOrders() {
        List<Long> expiredIds = orderService.findExpiredBankTransferOrderIds();
        for (Long id : expiredIds) {
            try {
                orderService.autoCancelExpiredOrder(id);
            } catch (Exception e) {
                log.error("Failed to auto-cancel bank transfer order {}: {}", id, e.getMessage());
            }
        }
        List<Long> expiredPendingIds = orderService.findExpiredPendingOrderIds();
        for (Long id : expiredPendingIds) {
            try {
                orderService.autoCancelPendingOrder(id);
            } catch (Exception e) {
                log.error("Failed to auto-cancel pending order {}: {}", id, e.getMessage());
            }
        }
    }
}
