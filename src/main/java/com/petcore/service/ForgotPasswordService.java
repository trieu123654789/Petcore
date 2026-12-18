package com.petcore.service;

import com.petcore.entity.PasswordResetToken;
import com.petcore.entity.User;
import com.petcore.repository.PasswordResetTokenRepository;
import com.petcore.repository.UserRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ForgotPasswordService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final JavaMailSender javaMailSender;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.email.from:noreply@petcore.vn}")
    private String fromEmail;

    @Value("${app.frontend.url:http://localhost:8080}")
    private String frontendUrl;

    @Transactional
    public String sendResetPasswordEmail(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return "Nếu email tồn tại trong hệ thống, link đặt lại mật khẩu sẽ được gửi.";
        }

        passwordResetTokenRepository.deleteByUserId(user.getUserId());

        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setToken(token);
        resetToken.setExpiresAt(LocalDateTime.now().plusHours(1));
        resetToken.setUsed(false);
        resetToken.setCreatedAt(LocalDateTime.now());
        passwordResetTokenRepository.save(resetToken);

        String resetUrl = frontendUrl + "/reset-password.html?token=" + token;
        log.info("=== PASSWORD RESET LINK (dev) === {} ===", resetUrl);

        try {
            MimeMessage message = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(email);
            helper.setSubject("🐾 PetCore - Đặt lại mật khẩu");

            String htmlContent = """
                <!DOCTYPE html>
                <html>
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:0;background-color:#f5f0eb;font-family:'Segoe UI',Arial,sans-serif;">
                    <table width="100%" cellpadding="0" cellspacing="0" style="background-color:#f5f0eb;padding:40px 20px;">
                        <tr><td align="center">
                            <table width="600" cellpadding="0" cellspacing="0" style="background:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                                <!-- Header -->
                                <tr><td style="background:linear-gradient(135deg,#2c2015 0%,#3d2c1e 100%);padding:40px 40px 30px;text-align:center;">
                                    <h1 style="color:#ffffff;font-size:28px;margin:0;font-weight:600;">🐾 PetCore</h1>
                                    <p style="color:rgba(255,255,255,0.7);margin:8px 0 0;font-size:14px;">Nền tảng chăm sóc thú cưng thông minh</p>
                                </td></tr>
                                <!-- Body -->
                                <tr><td style="padding:40px;">
                                    <h2 style="color:#2c2015;font-size:22px;margin:0 0 16px;">Xin chào {name} 👋</h2>
                                    <p style="color:#555;font-size:15px;line-height:1.7;margin:0 0 24px;">
                                        Bạn đã yêu cầu đặt lại mật khẩu cho tài khoản PetCore.<br>
                                        Nhấn vào nút bên dưới để đặt mật khẩu mới:
                                    </p>
                                    <!-- Button -->
                                    <table width="100%" cellpadding="0" cellspacing="0">
                                        <tr><td align="center" style="padding:8px 0 28px;">
                                            <a href="{url}" style="display:inline-block;background:#2c2015;color:#ffffff;text-decoration:none;padding:14px 40px;border-radius:8px;font-size:16px;font-weight:600;letter-spacing:0.3px;">
                                                Đặt lại mật khẩu →
                                            </a>
                                        </td></tr>
                                    </table>
                                    <!-- Info -->
                                    <table width="100%" cellpadding="0" cellspacing="0" style="background:#faf8f5;border-radius:10px;border:1px solid #ece6dd;">
                                        <tr><td style="padding:20px;">
                                            <p style="color:#888;font-size:13px;margin:0 0 8px;">⏰ Link này sẽ hết hạn sau <strong style="color:#2c2015;">1 giờ</strong></p>
                                            <p style="color:#888;font-size:13px;margin:0;">🔒 Nếu bạn không yêu cầu, vui lòng bỏ qua email này.</p>
                                        </td></tr>
                                    </table>
                                </td></tr>
                                <!-- Footer -->
                                <tr><td style="background:#faf8f5;padding:24px 40px;text-align:center;border-top:1px solid #ece6dd;">
                                    <p style="color:#aaa;font-size:12px;margin:0;">© 2026 PetCore — Chăm sóc thú cưng thông minh 🐶🐱</p>
                                </td></tr>
                            </table>
                        </td></tr>
                    </table>
                </body>
                </html>
                """.replace("{name}", user.getFullName())
                   .replace("{url}", resetUrl);

            helper.setText(htmlContent, true);
            javaMailSender.send(message);
            log.info("Reset password email sent to: {}", email);
        } catch (Exception e) {
            log.error("Failed to send reset password email to: {}", email, e);
        }

        return "Nếu email tồn tại trong hệ thống, link đặt lại mật khẩu sẽ được gửi.";
    }

    @Transactional
    public String resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElse(null);

        if (resetToken == null) {
            return "Token không hợp lệ.";
        }
        if (resetToken.isExpired()) {
            return "Token đã hết hạn.";
        }
        if (resetToken.getUsed()) {
            return "Token đã được sử dụng.";
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        log.info("Password reset successful for user: {}", user.getEmail());
        return "Đặt lại mật khẩu thành công.";
    }
}
