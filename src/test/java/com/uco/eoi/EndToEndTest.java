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

    @Test
    @DisplayName("a maker adds a borrower of their own branch; a checker cannot, and twice is refused")
    void addBorrower() throws Exception {
        String url = send(newBorrower("Sample Added Ltd"), "100001").getRedirectedUrl();
        assertThat(url).matches("/reports/\\d+/edit\\?created=1");
        long report = reportOf("Sample Added Ltd");
        assertThat(audit(report)).containsExactly("CREATE:100001:0101:null");
        for (String page : List.of("/reports/" + report, "/reports/" + report + "/edit", "/dashboard",
                "/borrowers/new")) {
            assertThat(send(get(page), "100001").getStatus()).isEqualTo(200);
        }
        assertThat(send(newBorrower("Sample Added Ltd"), "100001").getRedirectedUrl())
                .isEqualTo("/borrowers/new?error=1");
        assertThat(send(newBorrower("Sample Checker Ltd"), "200001").getRedirectedUrl())
                .isEqualTo("/dashboard?error=notallowed");
        assertThat(count("SELECT COUNT(*) FROM eoi_borrower WHERE borrower_name = 'Sample Checker Ltd'")).isZero();
    }

    @Test
    @DisplayName("a borrower of another branch cannot be given a report")
    void startReport_otherBranchRefused() throws Exception {
        long borrower = jdbc.queryForObject(
                "SELECT id FROM eoi_borrower WHERE borrower_name = 'Sample Chemicals Ltd'", Long.class);
        assertThat(send(post("/borrowers/" + borrower + "/reports"), "100001").getRedirectedUrl())
                .isEqualTo("/dashboard?error=notallowed");
    }

    @Test
    @DisplayName("security is added one type at a time, only to a facility of the same report")
    void securityByType() throws Exception {
        send(newBorrower("Sample Security Ltd"), "100001");
        long report = reportOf("Sample Security Ltd");
        send(post("/reports/" + report + "/facilities/add").param("facilityType", "Term Loan"), "100001");
        long facility = jdbc.queryForObject("SELECT id FROM eoi_facility WHERE report_id = ?", Long.class, report);
        String url = "/reports/" + report + "/facilities/" + facility + "/securities";
        send(post(url).param("securityType", "Collateral").param("securityText", "Land"), "100001");
        send(post(url).param("securityType", "Anything").param("securityText", "Land"), "100001");
        long other = reportOf("Sample Steels Ltd");
        send(post("/reports/" + other + "/facilities/" + facility + "/securities")
                .param("securityType", "Primary").param("securityText", "Stock"), "100001");
        assertThat(jdbc.queryForList("SELECT security_description FROM eoi_facility_security "
                + "WHERE facility_id = ?", String.class, facility)).containsExactly("Collateral: Land");
    }

    @Test
    @DisplayName("only a checker records dispatch, and only for an approved report")
    void dispatch() throws Exception {
        send(newBorrower("Sample Dispatch Ltd"), "100001");
        long report = reportOf("Sample Dispatch Ltd");
        String url = "/reports/" + report + "/dispatch";
        send(post(url).param("lender", "Other Bank").param("mode", "Email"), "200001");
        send(post("/reports/" + report + "/submit"), "100001");
        send(post("/reports/" + report + "/approve"), "200001");
        send(post(url).param("lender", "Other Bank").param("mode", "Email"), "100001");
        send(post(url).param("lender", "").param("mode", "Email"), "200001");
        send(post(url).param("lender", "Other Bank").param("mode", "Pigeon"), "200001");
        assertThat(count("SELECT COUNT(*) FROM eoi_audit_log WHERE action = 'DISPATCH' AND report_id = " + report)).isZero();
        assertThat(send(post(url).param("lender", "Other Bank").param("mode", "Email"), "200001")
                .getRedirectedUrl()).isEqualTo("/reports/" + report + "?workflow=dispatched");
        assertThat(audit(report)).last().asString().startsWith("DISPATCH:200001");
    }

    @Test
    @DisplayName("Finacle sync is refused while off, and a bad quarter does not break the dashboard")
    void finacleOff_andBadQuarter() throws Exception {
        send(newBorrower("Sample Sync Ltd"), "100001");
        long report = reportOf("Sample Sync Ltd");
        send(post("/reports/" + report + "/sync-finacle"), "100001");
        assertThat(audit(report)).extracting(row -> row.split(":")[0]).containsExactly("CREATE");
        assertThat(send(get("/dashboard").param("quarter", "x"), "100001").getStatus()).isEqualTo(200);
    }

    private MockHttpServletRequestBuilder newBorrower(String name) {
        return post("/borrowers").param("name", name).param("address", "1 Test Road")
                .param("constitution", "Partnership").param("mainActivity", "Trading")
                .param("consortiumName", "Test consortium");
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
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
