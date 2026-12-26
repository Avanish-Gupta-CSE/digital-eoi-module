package com.uco.eoi.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Everything that guards a request, in one place: browser-hardening headers, the form token
 * (CSRF) and "every page needs a signed-in officer". The same header set as UcoRealtyStaff.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityFilter extends OncePerRequestFilter {

    /** The session attribute and the form field that carry the token. */
    public static final String TOKEN = "_csrf";

    private static final Logger LOG = LoggerFactory.getLogger(SecurityFilter.class);
    private static final Set<String> OPEN_PAGES = Set.of("/login", "/logout", "/entry", "/error");
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Map<String, String> HEADERS = Map.of(
            "Content-Security-Policy", "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; "
                    + "font-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; "
                    + "form-action 'self'; frame-ancestors 'none'",
            "X-Frame-Options", "DENY",
            "X-Content-Type-Options", "nosniff",
            "Referrer-Policy", "same-origin",
            "Permissions-Policy", "geolocation=(), microphone=(), camera=()",
            "Cross-Origin-Opener-Policy", "same-origin",
            "Cross-Origin-Resource-Policy", "same-origin",
            "Cross-Origin-Embedder-Policy", "require-corp");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        // This filter reads the form first, so it must say the forms are UTF-8 (else Hindi and ₹ are garbled).
        request.setCharacterEncoding("UTF-8");
        // The servlet path is decoded and normalised, so "/assets/../reports" cannot pass as an asset.
        String path = request.getServletPath();
        if (path.startsWith("/h2-console")) {       // laptop profile only; needs inline script and frames
            chain.doFilter(request, response);
            return;
        }
        HEADERS.forEach(response::setHeader);
        if (request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"))) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
        if (SAFE_METHODS.contains(request.getMethod())) {
            HttpSession session = request.getSession(true);
            if (session.getAttribute(TOKEN) == null) {
                session.setAttribute(TOKEN, UUID.randomUUID().toString());   // 122 random bits
            }
        } else if (!tokenMatches(request)) {
            LOG.warn("[EOI SECURITY] {} {} refused: missing or wrong form token", request.getMethod(), path);
            response.sendRedirect(request.getContextPath() + "/login?error=expired");
            return;
        }
        HttpSession session = request.getSession(false);
        if (!OPEN_PAGES.contains(path) && (session == null || session.getAttribute("staff") == null)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean tokenMatches(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object expected = session == null ? null : session.getAttribute(TOKEN);
        String supplied = request.getParameter(TOKEN);
        return expected != null && supplied != null && MessageDigest.isEqual(
                expected.toString().getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
    }
}
