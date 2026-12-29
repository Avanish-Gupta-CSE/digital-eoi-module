package com.uco.eoi.report;

import com.uco.eoi.auth.AuthController;
import com.uco.eoi.auth.StaffPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs every change to a report's figures in one transaction with its audit row.
 *
 * A change that ends on "saved" or "prefilled" is written to eoi_audit_log in the same
 * transaction. A change that ends on an error is rolled back, so half a row is never kept.
 */
@Component
public class ReportEditAuditFilter extends OncePerRequestFilter {

    private static final Pattern EDIT_PATH = Pattern.compile("^/reports/(\\d+)/((?:edit|prefill|"
            + "(?:directors|allied|banks|facilities|derivatives|currencies|experience|rubric)/.+))$");

    private final TransactionTemplate transaction;
    private final WorkflowService workflowService;

    public ReportEditAuditFilter(PlatformTransactionManager manager,
            WorkflowService workflowService) {
        this.transaction = new TransactionTemplate(manager);
        this.workflowService = workflowService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        Matcher path = EDIT_PATH.matcher(
                request.getRequestURI().substring(request.getContextPath().length()));
        if (!"POST".equals(request.getMethod()) || !path.matches()) {
            chain.doFilter(request, response);
            return;
        }
        transaction.executeWithoutResult(status -> run(request, response, chain,
                Long.parseLong(path.group(1)), path.group(2), status));
    }

    private void run(HttpServletRequest request, HttpServletResponse response, FilterChain chain,
            long reportId, String what, TransactionStatus status) {
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException e) {
            throw new IllegalStateException(e);
        }
        String target = response.getHeader("Location");
        if (target == null) {
            return;
        }
        if (target.contains("error=")) {
            status.setRollbackOnly();
            return;
        }
        HttpSession session = request.getSession(false);
        Object staff = session == null ? null : session.getAttribute(AuthController.STAFF);
        if (staff instanceof StaffPrincipal officer
                && (target.contains("saved=1") || target.contains("prefilled=1"))) {
            workflowService.recordEdit(reportId, officer.empNo(), what);
        }
    }
}
