package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.CareSchedule;
import com.petcore.service.CareScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/care-schedules")
@RequiredArgsConstructor
public class CareScheduleController {

    private final CareScheduleService careScheduleService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CareSchedule>>> getSchedules() {
        return ResponseEntity.ok(ApiResponse.ok(careScheduleService.getSchedulesByUser(getCurrentUserId())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CareSchedule>> createSchedule(@Valid @RequestBody CareSchedule req) {
        return ResponseEntity.ok(ApiResponse.ok("Đã tạo lịch chăm sóc", careScheduleService.createSchedule(req, getCurrentUserId())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CareSchedule>> updateSchedule(@PathVariable Long id, @Valid @RequestBody CareSchedule req) {
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật lịch chăm sóc", careScheduleService.updateSchedule(id, req, getCurrentUserId())));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Void>> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        careScheduleService.updateStatus(id, body.get("status"), getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật trạng thái", null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSchedule(@PathVariable Long id) {
        careScheduleService.deleteSchedule(id, getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa lịch chăm sóc", null));
    }

    @PostMapping("/generate/{petId}")
    public ResponseEntity<ApiResponse<String>> generateSchedules(@PathVariable Long petId) {
        Long userId = getCurrentUserId();
        int count = careScheduleService.generateSchedulesForPet(petId, userId);
        if (count == 0) {
            return ResponseEntity.ok(ApiResponse.ok("Thú cưng đã có lịch chăm sóc hoặc chưa đến ngày tạo", null));
        }
        return ResponseEntity.ok(ApiResponse.ok("Đã tạo " + count + " lịch chăm sóc tự động", null));
    }
}
