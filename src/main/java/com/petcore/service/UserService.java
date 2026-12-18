package com.petcore.service;

import com.petcore.dto.request.ProfileUpdateRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.User;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public ApiResponse<Void> toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if ("ACTIVE".equals(user.getUserStatus())) {
            user.setUserStatus("LOCKED");
        } else {
            user.setUserStatus("ACTIVE");
        }
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
        return ApiResponse.ok("Cập nhật trạng thái người dùng thành công", null);
    }

    private static final Set<String> VALID_ROLES = Set.of("CUSTOMER", "ADMIN", "STAFF");

    @Transactional
    public void changeRole(Long userId, String roleCode) {
        if (!VALID_ROLES.contains(roleCode)) {
            throw new IllegalArgumentException("Vai trò không hợp lệ: " + roleCode);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setRole(roleCode);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    @Transactional
    public ApiResponse<Void> updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setFullName(req.getFullName());
        user.setPhone(req.getPhone());
        if (req.getEmail() != null && !req.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(req.getEmail())) {
                return ApiResponse.error("Email đã được sử dụng");
            }
            user.setEmail(req.getEmail());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
        return ApiResponse.ok("Cập nhật thông tin thành công", null);
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new RuntimeException("Mật khẩu hiện tại không đúng");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }
}
