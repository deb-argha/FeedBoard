package com.feedboard.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FeedBoardWebConfig implements WebMvcConfigurer {
    private final String frontendOrigin;

    public FeedBoardWebConfig(
            @Value("${feedboard.frontend-origin:${FEEDBOARD_FRONTEND_ORIGIN:http://localhost:5173}}")
            String frontendOrigin
    ) {
        this.frontendOrigin = FrontendOriginValidator.requireExactOrigin(frontendOrigin);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(frontendOrigin)
                .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "X-Owner-Token", "X-Voter-Key");
    }
}
