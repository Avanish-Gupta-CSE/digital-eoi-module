package com.uco.eoi.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Every page needs a signed-in officer, on every profile. There is no switch to turn this off:
 * a laptop signs in with the dev one-time password.
 */
@Configuration
public class AuthConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                    Object handler) throws Exception {
                HttpSession session = request.getSession(false);
                if (session != null && session.getAttribute(AuthController.STAFF) != null) {
                    return true;
                }
                response.sendRedirect(request.getContextPath() + "/login");
                return false;
            }
        }).excludePathPatterns("/login", "/logout", "/entry", "/error", "/assets/**", "/h2-console/**");
    }
}
