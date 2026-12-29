package com.uco.eoi.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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

    @Value("${uco.sso.test-users:}")
    private String testUserList = "";

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    private static final String NO_ACCESS = "This module is for branch officers (SOL id below 7000) "
            + "in scale 1 or above, at an active branch. Your posting does not qualify.";

    private final SsoToken ssoToken;
    private final HrmsLookupService hrmsLookupService;
    private final String encryptionKey;
    private final boolean devLoginEnabled;
    private final String testOtp;
    private final LoginThrottle throttle;

    public AuthController(SsoToken ssoToken,
                          HrmsLookupService hrmsLookupService,
                          @Value("${sso.encryption.key:}") String encryptionKey,
                          @Value("${uco.sso.dev-login-enabled:false}") boolean devLoginEnabled,
                          @Value("${uco.sso.test-otp:123456}") String testOtp,
                          LoginThrottle throttle) {
        this.ssoToken = ssoToken;
        this.hrmsLookupService = hrmsLookupService;
        this.encryptionKey = encryptionKey;
        this.devLoginEnabled = devLoginEnabled;
        this.testOtp = testOtp;
        this.throttle = throttle;
    }

    /**
     * The bank SSO gateway sends the officer here with the token on the URL.
     */
    @GetMapping("/entry")
    public String entry(@RequestParam(name = "Value", required = false) String value,
                        HttpServletRequest request) {
        if (value == null || value.isBlank()) {
            return "redirect:/login?error=sso";
        }
        String plainText;
        try {
            plainText = ssoToken.decrypt(value, encryptionKey);
        } catch (IllegalArgumentException e) {
            return "redirect:/login?error=sso";
        }
        StaffPrincipal staff = staffFromToken(plainText);
        if (staff == null) {
            return "redirect:/login?error=sso";
        }
        if (staff.role() == null) {
            LOG.warn("Sign-in refused, posting does not qualify: emp {}", safe(staff.empNo()));
            return "redirect:/login?error=access";
        }
        signIn(request, staff);
        return "redirect:/dashboard";
    }

    /** Starts the officer's session under a new session id, so an old id cannot be reused. */
    private void signIn(HttpServletRequest request, StaffPrincipal staff) {
        request.getSession(true);
        request.changeSessionId();
        request.getSession().setAttribute(STAFF, staff);
        LOG.info("Signed in: emp {} sol {} role {}", safe(staff.empNo()), safe(staff.solId()),
                staff.role());
    }

    /** Reads the officer out of the decrypted token, or null when HRMS has no row. */
    private StaffPrincipal staffFromToken(String plainText) {
        String empNo = ssoToken.employeeNumber(plainText);
        if (empNo.isEmpty()) {
            return null;
        }
        return hrmsLookupService.findByEmployeeNumber(empNo);
    }

    /**
     * The dev OTP form. Closed in UAT, where the officer comes in through the bank SSO.
     */
    @GetMapping("/login")
    public String login(@RequestParam(name = "error", required = false) String error,
                        Model model) {
        if (devLoginEnabled) {
            model.addAttribute("testUsers", testUsers());
            model.addAttribute("testOtp", testOtp);
        }
        if ("access".equals(error)) {
            model.addAttribute("errorMessage", NO_ACCESS);
            return "login";
        }
        if (!devLoginEnabled) {
            model.addAttribute("errorMessage",
                    "Sign in is through the bank single sign-on link. "
                            + "The dev OTP form is switched off on this server.");
            return "login";
        }
        if ("expired".equals(error)) {
            model.addAttribute("errorMessage",
                    "Your session has ended or the page was out of date. Please sign in again.");
        }
        if ("sso".equals(error)) {
            model.addAttribute("errorMessage",
                    "The bank sign-on link could not be read. Please sign in again with your "
                            + "employee number and the one-time password.");
        }
        return "login";
    }

    /**
     * Checks the one-time password and signs the officer in.
     */
    @PostMapping("/login")
    public String login(@RequestParam(name = "empNo", required = false) String empNo,
                        @RequestParam(name = "otp", required = false) String otp,
                        HttpServletRequest request,
                        Model model) {
        if (devLoginEnabled) {
            model.addAttribute("testUsers", testUsers());
            model.addAttribute("testOtp", testOtp);
        }
        if (!devLoginEnabled) {
            model.addAttribute("errorMessage",
                    "The dev OTP form is switched off on this server.");
            return "login";
        }
        String address = request.getRemoteAddr();
        if (throttle.isLocked(address)) {
            model.addAttribute("errorMessage",
                    "Too many wrong attempts. Wait 15 minutes and try again.");
            return "login";
        }
        if (empNo == null || empNo.isBlank()) {
            model.addAttribute("errorMessage", "Enter your employee number.");
            return "login";
        }
        if (!sameText(testOtp, otp == null ? "" : otp.trim())) {
            throttle.recordFailure(address);
            LOG.warn("Sign-in refused, wrong one-time password: emp {}", safe(empNo));
            model.addAttribute("errorMessage",
                    "The one-time password is not correct. Check the number and try again.");
            return "login";
        }
        StaffPrincipal staff = hrmsLookupService.findByEmployeeNumber(empNo.trim());
        if (staff == null) {
            model.addAttribute("errorMessage",
                    "No officer is found with employee number " + empNo.trim()
                            + ". Check the number with the HRMS team.");
            return "login";
        }
        if (staff.role() == null) {
            LOG.warn("Sign-in refused, posting does not qualify: emp {}", safe(staff.empNo()));
            model.addAttribute("errorMessage", NO_ACCESS);
            return "login";
        }
        throttle.recordSuccess(address);
        signIn(request, staff);
        return "redirect:/dashboard";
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
    public String logout(HttpSession session) {
        if (session.getAttribute(STAFF) instanceof StaffPrincipal staff) {
            LOG.info("Signed out: emp {}", safe(staff.empNo()));
        }
        session.invalidate();
        return "redirect:/login";
    }

    /** "100001:Maker,200001:Checker" from uco.sso.test-users, for the test login screen. */
    private List<String[]> testUsers() {
        return Arrays.stream(testUserList.split(",")).filter(entry -> entry.contains(":"))
                .map(entry -> entry.trim().split(":", 2)).toList();
    }

    /** Typed text goes to the log only as letters and digits, so it cannot forge a line. */
    private static String safe(String text) {
        return text != null && text.trim().matches("[A-Za-z0-9]{1,10}") ? text.trim() : "?";
    }
}
