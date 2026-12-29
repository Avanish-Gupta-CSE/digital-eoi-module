package com.uco.eoi.report;

import com.uco.eoi.auth.AuthController;
import com.uco.eoi.auth.StaffPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * REQ-002 and REQ-003: an officer works only on the borrowers of his own branch, and only a
 * maker changes a report. A checker reads, approves, returns or re-opens.
 *
 * A report of another branch is answered like a report that does not exist.
 */
public class ReportAccessInterceptor implements HandlerInterceptor {

    static final String MAKER_ONLY = "Only a maker can change a report. You can read it.";

    private static final Pattern REPORT_PATH = Pattern.compile("^/reports/(\\d+)(?:/(.*))?$");

    /** What a checker may also open; everything else under a report belongs to the maker. */
    private static final List<String> NOT_MAKER_ONLY =
            List.of("", "export.csv", "approve", "return", "reopen", "dispatch");

    private static final String FIND_SOL = "SELECT b.sol_id FROM eoi_report r "
            + "JOIN eoi_borrower b ON b.id = r.borrower_id WHERE r.id = ?";

    private final JdbcTemplate jdbc;

    public ReportAccessInterceptor(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
            Object handler) throws Exception {
        Matcher path = REPORT_PATH.matcher(
                request.getRequestURI().substring(request.getContextPath().length()));
        if (!path.matches()) {
            return true;
        }
        HttpSession session = request.getSession(false);
        Object staff = session == null ? null : session.getAttribute(AuthController.STAFF);
        if (!(staff instanceof StaffPrincipal officer)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        long reportId = Long.parseLong(path.group(1));
        List<String> sols = jdbc.query(FIND_SOL, (rs, row) -> rs.getString(1), reportId);
        if (!sols.isEmpty() && !officer.solId().equals(sols.get(0))) {
            response.sendRedirect(request.getContextPath() + "/dashboard?error=notfound");
            return false;
        }
        String action = path.group(2) == null ? "" : path.group(2);
        if (NOT_MAKER_ONLY.contains(action) || StaffPrincipal.MAKER.equals(officer.role())) {
            return true;
        }
        FlashMap flash = new FlashMap();
        flash.put("errorMessage", MAKER_ONLY);
        RequestContextUtils.getFlashMapManager(request).saveOutputFlashMap(flash, request, response);
        response.sendRedirect(request.getContextPath() + "/reports/" + reportId + "?error=notallowed");
        return false;
    }
}
