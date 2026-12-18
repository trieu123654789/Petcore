package com.petcore.service;

import com.petcore.dto.request.LoginRequest;
import com.petcore.dto.request.RegisterRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.LoginResponse;
import com.petcore.entity.User;
import com.petcore.entity.Cart;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.UserRepository;
import com.petcore.repository.CartRepository;
import com.petcore.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    private final Map<String, Integer> loginAttempts = new ConcurrentHashMap<>();
    private final Map<String, Long> lockUntil = new ConcurrentHashMap<>();
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MS = 15 * 60 * 1000;

    @Transactional
    public ApiResponse<LoginResponse> register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail())) {
            return ApiResponse.error("Email đã được sử dụng");
        }
        User user = new User();
        user.setFullName(req.getFullName());
        user.setEmail(req.getEmail());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setPhone(req.getPhone());
        user.setRole("CUSTOMER");
        user.setUserStatus("ACTIVE");
        user = userRepository.save(user);
        if (!cartRepository.existsByUser(user)) {
            Cart cart = new Cart();
            cart.setUser(user);
            cartRepository.save(cart);
        }
        String token = jwtTokenProvider.generateToken(user.getUserId(), user.getEmail(), user.getRole());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getUserId(), user.getEmail());
        LoginResponse resp = new LoginResponse(token, refreshToken, user.getUserId(), user.getEmail(), user.getFullName(), user.getRole());
        return ApiResponse.ok("Đăng ký thành công", resp);
    }

    public ApiResponse<LoginResponse> login(LoginRequest req) {
        String email = req.getEmail().toLowerCase().trim();
        Long locked = lockUntil.get(email);
        if (locked != null && System.currentTimeMillis() < locked) {
            int remaining = (int) ((locked - System.currentTimeMillis()) / 60000) + 1;
            return ApiResponse.error("Tài khoản tạm khóa. Thử lại sau " + remaining + " phút");
        }
        var opt = userRepository.findByEmail(email);
        if (opt.isEmpty() || !passwordEncoder.matches(req.getPassword(), opt.get().getPasswordHash())) {
            int attempts = loginAttempts.merge(email, 1, Integer::sum);
            if (attempts >= MAX_ATTEMPTS) {
                lockUntil.put(email, System.currentTimeMillis() + LOCK_DURATION_MS);
                loginAttempts.remove(email);
                return ApiResponse.error("Đăng nhập sai quá nhiều lần. Tài khoản tạm khóa 15 phút");
            }
            return ApiResponse.error("Email hoặc mật khẩu không đúng");
        }
        loginAttempts.remove(email);
        lockUntil.remove(email);
        User user = opt.get();
        if ("LOCKED".equals(user.getUserStatus())) {
            return ApiResponse.error("Tài khoản đã bị khóa");
        }
        String token = jwtTokenProvider.generateToken(user.getUserId(), user.getEmail(), user.getRole());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getUserId(), user.getEmail());
        LoginResponse resp = new LoginResponse(token, refreshToken, user.getUserId(), user.getEmail(), user.getFullName(), user.getRole());
        return ApiResponse.ok("Đăng nhập thành công", resp);
    }

    public ApiResponse<LoginResponse> refreshToken(String refreshToken) {
        try {
            if (!jwtTokenProvider.validateToken(refreshToken)) {
                return ApiResponse.error("Refresh token không hợp lệ hoặc đã hết hạn");
            }
            String email = jwtTokenProvider.getEmailFromToken(refreshToken);
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResourceNotFoundException("User", email));
            String newToken = jwtTokenProvider.generateToken(user.getUserId(), user.getEmail(), user.getRole());
            String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getUserId(), user.getEmail());
            LoginResponse resp = new LoginResponse(newToken, newRefreshToken, user.getUserId(), user.getEmail(), user.getFullName(), user.getRole());
            return ApiResponse.ok("Token refreshed", resp);
        } catch (Exception e) {
            return ApiResponse.error("Refresh token không hợp lệ");
        }
    }
}
