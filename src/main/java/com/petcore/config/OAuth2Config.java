package com.petcore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class OAuth2Config {

    @Bean
    public OAuth2AuthorizationRequestResolver customAuthorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository) {

        DefaultOAuth2AuthorizationRequestResolver defaultResolver =
                new DefaultOAuth2AuthorizationRequestResolver(clientRegistrationRepository, "/oauth2/authorization");
        defaultResolver.setAuthorizationRequestCustomizer(customizer -> {
            OAuth2AuthorizationRequest request = customizer.build();
            String registrationId = request.getAdditionalParameters().get("registration_id") != null
                    ? request.getAdditionalParameters().get("registration_id").toString()
                    : "";

            Map<String, Object> params = new HashMap<>(request.getAdditionalParameters());

            if ("google".equals(registrationId)) {
                params.put("prompt", "select_account");
            }

            customizer.additionalParameters(params);
        });

        return defaultResolver;
    }
}
