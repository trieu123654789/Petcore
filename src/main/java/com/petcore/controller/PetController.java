package com.petcore.controller;

import com.petcore.dto.request.PetRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.Pet;
import com.petcore.entity.WeightHistory;
import com.petcore.service.PetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Pet>>> getPets() {
        return ResponseEntity.ok(ApiResponse.ok(petService.getPetsByUser(getCurrentUserId())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Pet>> createPet(@Valid @RequestBody PetRequest req) {
        Pet pet = petService.createPet(getCurrentUserId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Tạo hồ sơ thú cưng thành công", pet));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Pet>> getPet(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(petService.getPetById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Pet>> updatePet(@PathVariable Long id, @Valid @RequestBody PetRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Cập nhật thành công", petService.updatePet(id, req)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePet(@PathVariable Long id) {
        petService.deletePet(id);
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa hồ sơ thú cưng", null));
    }

    @GetMapping("/{id}/weight-history")
    public ResponseEntity<ApiResponse<List<WeightHistory>>> getWeightHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(petService.getWeightHistory(id)));
    }

    @PostMapping("/{id}/weight")
    public ResponseEntity<ApiResponse<WeightHistory>> addWeight(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        BigDecimal weight = BigDecimal.valueOf(Double.parseDouble(body.get("weight").toString()));
        LocalDate date = body.containsKey("recordedAt") ? LocalDate.parse(body.get("recordedAt").toString()) : LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok("Đã thêm ghi chép cân nặng", petService.addWeightRecord(id, weight, date)));
    }
}
