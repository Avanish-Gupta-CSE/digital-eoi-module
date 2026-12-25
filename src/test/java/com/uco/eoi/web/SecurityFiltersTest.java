package com.uco.eoi.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** The sign-in check, the form token and the browser-hardening headers. */
class SecurityFiltersTest {

    private final SecurityFilter filter = new SecurityFilter();

    private static MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        return request;
    }

    /** Runs the filter and says whether the request reached the application. */
    private boolean passes(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        return chain.getRequest() != null;
    }

    @Test
    @DisplayName("nobody signed in reaches only the sign-in pages and the assets")
    void signInIsRequired() throws Exception {
        assertThat(passes(request("GET", "/dashboard"), new MockHttpServletResponse())).isFalse();
        assertThat(passes(request("GET", "/login"), new MockHttpServletResponse())).isTrue();
        assertThat(passes(request("GET", "/assets/css/style.css"), new MockHttpServletResponse())).isTrue();
    }

    @Test
    @DisplayName("a POST needs the session's own token")
    void postNeedsTheToken() throws Exception {
        for (String sent : new String[] {null, "wrong-token", "right-token"}) {
            MockHttpServletRequest request = request("POST", "/reports/1/action/APPROVE");
            request.getSession().setAttribute("staff", "officer");
            request.getSession().setAttribute(SecurityFilter.TOKEN, "right-token");
            if (sent != null) {
                request.setParameter(SecurityFilter.TOKEN, sent);
            }
            assertThat(passes(request, new MockHttpServletResponse())).isEqualTo("right-token".equals(sent));
        }
    }

    @Test
    @DisplayName("every page carries the strict CSP; the H2 console is left alone")
    void headers() throws Exception {
        MockHttpServletResponse page = new MockHttpServletResponse();
        passes(request("GET", "/login"), page);
        assertThat(page.getHeader("Content-Security-Policy"))
                .contains("script-src 'self'").contains("frame-ancestors 'none'");
        assertThat(page.getHeader("Cache-Control")).isEqualTo("no-store");

        MockHttpServletResponse console = new MockHttpServletResponse();
        passes(request("GET", "/h2-console/login"), console);
        assertThat(console.getHeader("Content-Security-Policy")).isNull();
    }
}
