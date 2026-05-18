package com.parkease.booking.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Configuration
public class FeignClientInterceptor implements RequestInterceptor {

    private static final String X_USER_ID = "X-User-Id";
    private static final String X_USER_ROLE = "X-User-Role";

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (requestAttributes != null) {
            HttpServletRequest request = requestAttributes.getRequest();
            String userId = request.getHeader(X_USER_ID);
            String userRole = request.getHeader(X_USER_ROLE);
            
            if (userId != null) {
                template.header(X_USER_ID, userId);
            }
            if (userRole != null) {
                template.header(X_USER_ROLE, userRole);
            }
        } else {
            // Background scheduled tasks have no request context
            template.header(X_USER_ID, "0"); // system user
            template.header(X_USER_ROLE, "ADMIN");
        }
    }
}
