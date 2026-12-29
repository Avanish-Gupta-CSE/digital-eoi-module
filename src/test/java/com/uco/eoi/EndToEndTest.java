package com.uco.eoi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.uco.eoi.auth.HrmsLookupService;
import com.uco.eoi.borrower.DashboardView;
import com.uco.eoi.report.ReportEditAuditFilter;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** The whole flow with the real interceptors: who sees what, who changes what, what is audited. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:endtoend;DB_CLOSE_DELAY=-1;MODE=Oracle")
@ActiveProfiles("h2")
class EndToEndTest {

    @Autowired private WebApplicationContext context;
    @Autowired private ReportEditAuditFilter auditFilter;
    @Autowired private HrmsLookupService hrms;
    @Autowired private JdbcTemplate jdbc;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(auditFilter).build();
    }

    @Test
    @DisplayName("maker edits and submits, checker approves and re-opens, and every step is audited")
    void wholeFlow() throws Exception {
        long report = reportOf("Sample Steels Ltd");
        String page = "/reports/" + report;

        assertThat(send(get(page), "100002").getRedirectedUrl()).isEqualTo("/dashboard?error=notfound");
        assertThat(send(post(page + "/directors/add").param("name", "Other Branch"), "100002")
                .getRedirectedUrl()).isEqualTo("/dashboard?error=notfound");
        assertThat(send(get(page + "/edit"), "200001").getRedirectedUrl())
                .isEqualTo(page + "?error=notallowed");

        send(post(page + "/directors/add").param("name", "New Director"), "100001");
        send(post(page + "/facilities/add").param("facilityType", "TL")
                .param("sanctionedAmount", "not a number"), "100001");
        assertThat(audit(report)).containsExactly("EDIT:100001:0101:directors/add");

        send(post(page + "/submit"), "100001");
        assertThat(send(post(page + "/directors/add").param("name", "Too Late"), "100001")
                .getRedirectedUrl()).isEqualTo(page + "?error=locked");
        send(post(page + "/approve"), "100001");
        send(post(page + "/approve"), "200001");
        send(post(page + "/reopen").param("remarks", "Turnover figure was wrong."), "200001");

        assertThat(audit(report)).extracting(row -> row.split(":")[0])
                .containsExactly("EDIT", "SUBMIT", "APPROVE", "REOPEN");
    }

    @Test
    @DisplayName("the dashboard lists only the borrowers of the officer's branch")
    void dashboard_isScopedToTheBranch() throws Exception {
        for (String[] officer : new String[][] {{"100001", "Sample Steels Ltd"},
                {"100002", "Sample Chemicals Ltd"}}) {
            DashboardView view = (DashboardView) mvc.perform(get("/dashboard").session(session(officer[0])))
                    .andReturn().getModelAndView().getModel().get("view");
            List<String> names = view.rows().stream().map(row -> row.borrowerName()).toList();
            List<String> own = jdbc.queryForList("SELECT borrower_name FROM eoi_borrower WHERE sol_id = ?",
                    String.class, hrms.findByEmployeeNumber(officer[0]).solId());
            assertThat(own).containsAll(names).contains(officer[1]);
        }
    }

    private MockHttpSession session(String empNo) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("staff", hrms.findByEmployeeNumber(empNo));
        return session;
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, String empNo)
            throws Exception {
        return mvc.perform(request.session(session(empNo))).andReturn().getResponse();
    }

    private long reportOf(String borrower) {
        return jdbc.queryForObject("SELECT r.id FROM eoi_report r JOIN eoi_borrower b "
                + "ON b.id = r.borrower_id WHERE b.borrower_name = ?", Long.class, borrower);
    }

    private List<String> audit(long report) {
        return jdbc.query("SELECT action, actor_id, sol_id, remarks FROM eoi_audit_log "
                + "WHERE report_id = ? ORDER BY id", (rs, row) -> rs.getString(1) + ":"
                + rs.getString(2) + ":" + rs.getString(3) + ":" + rs.getString(4), report);
    }
}
