package com.uco.eoi;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.SessionTrackingMode;
import java.util.Set;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Entry point. Extends SpringBootServletInitializer so the same artifact can be
 * started with `java -jar` locally and deployed as a WAR to Tomcat 11 in UAT.
 */
@SpringBootApplication
public class DigitalEoiApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(DigitalEoiApplication.class);
    }

    /**
     * An external Tomcat does not read the server.servlet.session.* properties, so the same
     * hardening is set here. Secure follows SESSION_COOKIE_SECURE, as in the properties.
     */
    @Override
    public void onStartup(ServletContext context) throws ServletException {
        context.setSessionTimeout(30);
        context.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
        context.getSessionCookieConfig().setHttpOnly(true);
        context.getSessionCookieConfig().setSecure(Boolean.parseBoolean(System.getenv("SESSION_COOKIE_SECURE")));
        context.getSessionCookieConfig().setAttribute("SameSite", "Lax");
        super.onStartup(context);
    }

    public static void main(String[] args) {
        SpringApplication.run(DigitalEoiApplication.class, args);
    }
}
