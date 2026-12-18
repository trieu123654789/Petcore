package com.petcore.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcore.entity.Cart;
import com.petcore.entity.User;
import com.petcore.repository.CartRepository;
import com.petcore.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        try {
            OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
            OAuth2User oauth2User = oauthToken.getPrincipal();

            Map<String, Object> attributes = oauth2User.getAttributes();
            String email = ((String) attributes.get("email")).toLowerCase().trim();
            String name = (String) attributes.get("name");
            log.info("OAuth2 success - email: {}, name: {}", email, name);

            User user = userRepository.findByEmail(email).orElseGet(() -> {
                User newUser = new User();
                newUser.setEmail(email);
                newUser.setFullName(name != null ? name : email);
                newUser.setPasswordHash("{oauth2}");
                newUser.setRole("CUSTOMER");
                newUser.setUserStatus("ACTIVE");
                newUser.setIsDeleted(false);
                log.info("Creating new OAuth2 user: {}", email);
                User saved = userRepository.save(newUser);
                Cart cart = new Cart();
                cart.setUser(saved);
                cartRepository.save(cart);
                return saved;
            });

            String jwt = jwtTokenProvider.generateToken(user.getUserId(), user.getEmail(), user.getRole());
            log.info("OAuth2 login successful for user: {}", email);

            Map<String, Object> userData = new LinkedHashMap<>();
            userData.put("id", user.getUserId());
            userData.put("email", user.getEmail());
            userData.put("fullName", user.getFullName());
            userData.put("role", user.getRole());

            jakarta.servlet.http.Cookie tokenCookie = new jakarta.servlet.http.Cookie("petcore_token", jwt);
            tokenCookie.setPath("/");
            tokenCookie.setHttpOnly(false);
            tokenCookie.setSecure(request.isSecure());
            tokenCookie.setMaxAge(86400);
            response.addCookie(tokenCookie);

            String userJson = URLEncoder.encode(objectMapper.writeValueAsString(userData), StandardCharsets.UTF_8);
            String redirectUrl = "/login.html?oauth=success&user=" + userJson;
            log.info("Redirecting OAuth2 user: {}", email);
            response.sendRedirect(redirectUrl);
        } catch (Exception e) {
            log.error("OAuth2 success handler error", e);
            response.sendRedirect("/login.html?error=oauth_failed");
        }
    }
}
