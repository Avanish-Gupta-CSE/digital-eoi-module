package com.uco.eoi.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Three ways in: the bank SSO link, the dev OTP form, and signing out.
 *
 * The signed-in officer is kept in the HTTP session under the name "staff".
 * A plain controller: read the input, call the service, redirect.
 */
@Controller
public class AuthController {

    /** The session attribute that holds the signed-in officer. */
    public static final String STAFF = "staff";

    private final SsoToken ssoToken;
    private final HrmsLookupService hrmsLookupService;
    private final String encryptionKey;
    private final boolean devLoginEnabled;
    private final String testOtp;
    private final LoginThrottle throttle;
    private final JdbcTemplate jdbc;

    public AuthController(SsoToken ssoToken,
                          HrmsLookupService hrmsLookupService,
                          @Value("${sso.encryption.key:}") String encryptionKey,
                          @Value("${uco.sso.dev-login-enabled:false}") boolean devLoginEnabled,
                          @Value("${uco.sso.test-otp:}") String testOtp,
                          LoginThrottle throttle,
                          JdbcTemplate jdbc) {
        this.ssoToken = ssoToken;
        this.hrmsLookupService = hrmsLookupService;
        this.encryptionKey = encryptionKey;
        this.devLoginEnabled = devLoginEnabled;
        this.testOtp = testOtp;
        this.throttle = throttle;
        this.jdbc = jdbc;
    }

    /**
     * The bank SSO gateway sends the officer here with the token on the URL.
     */
    @GetMapping("/entry")
    public String entry(@RequestParam(name = "Value", required = false) String value,
                        HttpServletRequest request) {
        String empNo = "";
        try {
            if (value != null && !encryptionKey.isBlank()) {
                empNo = ssoToken.employeeNumber(ssoToken.decrypt(value, encryptionKey));
            }
        } catch (IllegalArgumentException e) {
            empNo = "";   // refused below, and recorded
        }
        StaffPrincipal staff = empNo.isEmpty() ? null : officer(empNo, null);
        if (staff == null) {
            trail("LOGIN_FAILED", empNo.isEmpty() ? "SSO" : empNo, "-", request);
            return "redirect:/login?error=sso";
        }
        signIn(request, staff);
        return "redirect:/dashboard";
    }

    /** Starts the officer's session under a new session id, so an old id cannot be reused. */
    private void signIn(HttpServletRequest request, StaffPrincipal staff) {
        request.getSession(true);
        request.changeSessionId();
        request.getSession().setAttribute(STAFF, staff);
        trail("LOGIN", staff.empNo(), staff.role(), request);
    }

    /** One row per sign-in, refusal and sign-out: who, when, from which address. */
    private void trail(String action, String empNo, String role, HttpServletRequest request) {
        jdbc.update("INSERT INTO eoi_audit (id, action, actor_id, actor_role, remarks, created_at) "
                + "VALUES (eoi_seq.NEXTVAL, ?, ?, ?, ?, CURRENT_TIMESTAMP)",
                action, empNo, role, request.getRemoteAddr());
    }

    /**
     * The officer from HRMS. A stand-in exists only for a laptop with no HRMS and the dev login on:
     * where there is an HRMS, an unknown or retired employee never gets in.
     */
    private StaffPrincipal officer(String empNo, String as) {
        if (hrmsLookupService.available() || !devLoginEnabled) {
            return hrmsLookupService.findByEmployeeNumber(empNo);
        }
        boolean checker = StaffPrincipal.CHECKER.equals(as);
        return new StaffPrincipal(empNo, checker ? "Dev Checker" : "Dev Maker", "0000",
                checker ? StaffPrincipal.CHECKER : StaffPrincipal.MAKER);
    }

    /**
     * The dev/UAT OTP form. Where it is switched off the page only says to come from the intranet.
     */
    @GetMapping("/login")
    public String login(@RequestParam(name = "error", required = false) String error, Model model) {
        model.addAttribute("devLogin", devLoginEnabled);
        if ("expired".equals(error)) {
            model.addAttribute("errorMessage", "Your session has expired. Please sign in again.");
        }
        if ("sso".equals(error)) {
            model.addAttribute("errorMessage", "Your sign-in could not be verified. Please open Digital EoI "
                    + "again from the UCO Bank intranet.");
        }
        return "login";
    }

    /**
     * Checks the one-time password and signs the officer in. Guessing is limited per address and
     * per employee number.
     */
    @PostMapping("/login")
    public String login(@RequestParam(defaultValue = "") String empNo,
                        @RequestParam(defaultValue = "") String otp,
                        @RequestParam(required = false) String as,
                        HttpServletRequest request,
                        Model model) {
        if (!devLoginEnabled) {
            return "login";
        }
        String id = empNo.strip();
        String address = request.getRemoteAddr();
        if (!id.matches("[A-Za-z0-9]{1,10}")) {
            return refuse(model, "Enter your employee number.");
        }
        if (throttle.isLocked(address) || throttle.isLocked(id)) {
            return refuse(model, "Too many wrong attempts. Please try again after 15 minutes.");
        }
        if (testOtp.isBlank() || !sameText(testOtp, otp.strip())) {   // no OTP set: nobody in
            throttle.recordFailure(address);
            throttle.recordFailure(id);
            trail("LOGIN_FAILED", id, "-", request);
            return refuse(model, "The one-time password is not correct.");
        }
        StaffPrincipal staff = officer(id, as);
        if (staff == null) {
            trail("LOGIN_FAILED", id, "-", request);
            return refuse(model, "Employee number " + id + " does not have access. Please contact DIT.");
        }
        throttle.recordSuccess(address);
        throttle.recordSuccess(id);
        signIn(request, staff);
        return "redirect:/dashboard";
    }

    private static String refuse(Model model, String message) {
        model.addAttribute("devLogin", true);
        model.addAttribute("errorMessage", message);
        return "login";
    }

    /** Compares two texts in constant time, so the answer time does not leak the password. */
    private static boolean sameText(String expected, String given) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                given.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Signs the officer out and ends the session.
     */
    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(STAFF) instanceof StaffPrincipal staff) {
            trail("LOGOUT", staff.empNo(), staff.role(), request);
            session.invalidate();
        }
        return "redirect:/login";
    }
}
