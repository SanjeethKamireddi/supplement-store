package com.ironfuel.store.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.ironfuel.store.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.ironfuel.store.service.AdminKeyService;

import java.io.IOException;

@Configuration
public class WebConfig {

    @Value("${app.cors-origins:*}")
    private String corsOrigins;

    /** Allow the storefront (a separate origin) to call the API. */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(corsOrigins.split(","))
                        .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                        .allowedHeaders("*");
            }
        };
    }

    /**
     * Simple gate for /api/admin/**: requests must carry a matching
     * X-Admin-Key header. Good enough for a single-owner shop; swap for
     * JWT/OAuth if you ever add multiple staff accounts.
     */
    /**
     * Gate for /api/admin/**.
     *
     * When auth is enabled we require a Firebase ID token belonging to a user
     * whose role is OWNER (the role is decided server-side from
     * OWNER_IDENTIFIERS). When auth is off we fall back to the X-Admin-Key
     * header, so local development works before Firebase is configured.
     */
    @Bean
    public FilterRegistrationBean<Filter> adminFilter(
            AdminKeyService adminKeyService,
            AuthService authService) {
        FilterRegistrationBean<Filter> reg = new FilterRegistrationBean<>();
        reg.setFilter((request, response, chain) -> {
            HttpServletRequest req = (HttpServletRequest) request;
            HttpServletResponse res = (HttpServletResponse) response;
            if ("OPTIONS".equalsIgnoreCase(req.getMethod())) { chain.doFilter(request, response); return; }

            boolean allowed;
            if (authService.isEnabled()) {
                String header = req.getHeader("Authorization");
                String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7) : null;
                allowed = authService.resolve(token).map(u -> u.isOwner()).orElse(false);
            } else {
                allowed = adminKeyService.matches(req.getHeader("X-Admin-Key"));
            }

            if (allowed) {
                chain.doFilter(request, response);
            } else {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.setContentType("application/json");
                res.getWriter().write("{\"error\":\"Not authorised\"}");
            }
        });
        reg.addUrlPatterns("/api/admin/*");
        reg.setName("adminAuthFilter");
        return reg;
    }
}
