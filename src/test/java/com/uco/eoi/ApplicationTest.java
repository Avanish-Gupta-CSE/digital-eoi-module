package com.uco.eoi;

import static org.assertj.core.api.Assertions.assertThat;

import com.uco.eoi.report.ReportService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * The application driven as a browser does: real server, filters, sign-in, JSP pages and forms.
 * Each test uses its own customer id, because they share one in-memory database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class ApplicationTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private static final String[] GRADES = {"part6.0.g_funded", "GOOD", "part6.0.g_contingent", "GOOD",
        "part6.0.g_covenants", "GOOD", "part6.0.g_systems", "GOOD", "part6.0.g_management", "GOOD",
        "part6.0.g_overall", "GOOD"};

    /** One signed-in officer with its own cookies and form token. */
    private class Browser {
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        private String token;

        Browser(String empNo, String as) {
            token = token(get("/login").body());
            post("/login", List.of("empNo", empNo, "otp", "123456", "as", as));
            token = token(get("/dashboard").body());
        }

        HttpResponse<String> get(String path) {
            return send(HttpRequest.newBuilder(uri(path)).build());
        }

        /** fields: name, value, name, value ... */
        HttpResponse<String> post(String path, List<String> fields) {
            StringBuilder body = new StringBuilder("_csrf=" + encode(token));
            for (int i = 0; i < fields.size(); i += 2) {
                body.append('&').append(encode(fields.get(i))).append('=').append(encode(fields.get(i + 1)));
            }
            return send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build());
        }

        private HttpResponse<String> send(HttpRequest request) {
            try {
                return http.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (IOException | InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }

        long create(String custId) {
            return create(custId, "");
        }

        long create(String custId, String name) {
            String url = post("/reports", List.of("custId", custId, "quarter", "Q3FY2627", "name", name)).uri().getPath();
            assertThat(url).matches("/reports/\\d+/edit");
            return Long.parseLong(url.split("/")[2]);
        }

        /** Opens a Part and returns exactly what its form would post if saved untouched. */
        List<String> form(long id, int part) {
            String page = get("/reports/" + id + "/edit?part=" + part).body();
            String form = page.substring(page.indexOf("id=\"entry\""));
            form = form.substring(0, form.indexOf("</form>"));
            Pattern template = Pattern.compile("(?s)<template[^>]*>(?:(?!<template).)*?</template>");
            while (template.matcher(form).find()) {
                form = template.matcher(form).replaceAll("");
            }
            List<String> fields = new ArrayList<>();
            var control = Pattern.compile("(?s)<input\\b([^>]*)>|<(textarea|select)\\b([^>]*)>(.*?)</\\2>")
                    .matcher(form);
            while (control.find()) {
                String tag = control.group(2) == null ? "input" : control.group(2);
                String attributes = control.group(2) == null ? control.group(1) : control.group(3);
                String name = attribute(attributes, "name");
                if (name == null || name.equals("_csrf") || attributes.contains("type=\"radio\"")
                        && !attributes.contains("checked")) {
                    continue;
                }
                String value = switch (tag) {
                    case "textarea" -> control.group(4);
                    case "select" -> {
                        var selected = Pattern.compile("<option value=\"([^\"]*)\" selected").matcher(control.group(4));
                        yield selected.find() ? selected.group(1) : "";
                    }
                    default -> String.valueOf(attribute(attributes, "value"));
                };
                fields.add(name);
                fields.add(unescape(value));
            }
            return fields;
        }

        HttpResponse<String> save(long id, int part, String... changes) {
            List<String> fields = form(id, part);
            for (int i = 0; i < changes.length; i += 2) {
                int at = fields.indexOf(changes[i]);
                if (at < 0) {
                    fields.add(changes[i]);
                    fields.add(changes[i + 1]);
                } else {
                    fields.set(at + 1, changes[i + 1]);
                }
            }
            return post("/reports/" + id + "/save", fields);
        }

        /** Saves every Part, grading all of Part VI, so the report can be submitted. */
        void complete(long id) {
            for (int part = 1; part <= 5; part++) {
                save(id, part);
            }
            save(id, 6, GRADES);
        }

        String version(String page) {
            var m = Pattern.compile("name=\"version\" value=\"(\\d+)\"").matcher(page);
            assertThat(m.find()).isTrue();
            return m.group(1);
        }

        HttpResponse<String> act(long id, String action, String remarks) {
            var version = Pattern.compile("name=\"version\" value=\"(\\d+)\"").matcher(get("/reports/" + id).body());
            return post("/reports/" + id + "/action/" + action,
                    List.of("version", version.find() ? version.group(1) : "0", "remarks", remarks));
        }

        String history(long id) {
            String page = get("/reports/" + id).body();
            return page.substring(page.indexOf("Audit Trail ("));
        }

        String sheet(long id) {
            String page = get("/reports/" + id).body();
            return page.substring(page.indexOf("<article"), page.indexOf("</article>"));
        }
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static String token(String page) {
        var m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(page);
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    private static String attribute(String attributes, String name) {
        var m = Pattern.compile("\\b" + name + "=\"([^\"]*)\"").matcher(attributes);
        return m.find() ? m.group(1) : null;
    }

    private static String unescape(String text) {
        return text.replace("&#034;", "\"").replace("&#039;", "'").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    @Test
    @DisplayName("a visitor who is not signed in is sent to the sign-in page")
    void notSignedIn() throws Exception {
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(uri("/dashboard")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue("location")).hasValueSatisfying(l -> assertThat(l).endsWith("/login"));
    }

    @Test
    @DisplayName("maker creates, fills and submits; checker approves; the report and Excel show it")
    void makerToChecker() throws Exception {
        Browser maker = new Browser("111111", "MAKER");
        Browser checker = new Browser("222222", "CHECKER");
        long id = maker.create("100200301");

        assertThat(maker.form(id, 1)).contains("Sample Steels Ltd", "Sample Director One");
        assertThat(maker.form(id, 3)).contains("00310001", "200000000", "PRIMARY", "Factory land and building");

        // Saving every Part untouched must not change a single value.
        for (int part = 1; part <= 6; part++) {
            assertThat(maker.save(id, part).body()).contains("Part " + part + " saved.");
        }
        assertThat(maker.history(id)).doesNotContain("CHANGED").doesNotContain("REMOVED");

        maker.save(id, 1, "directors.0.net_worth", "4,50,00,000");
        maker.save(id, 3, "facilities.0.purpose", "Capacity expansion",
                "facilities.0.securities.n1.security_type", "COLLATERAL",
                "facilities.0.securities.n1.description", "Residential flat");
        maker.save(id, 4, "derivatives.A1.notional_amount", "12.5");
        maker.save(id, 5, "currencies.n1.currency", "USD", "currencies.n1.short_long", "12",
                "currencies.n1.short_short", "7.5");
        maker.save(id, 6, GRADES);
        maker.save(id, 6, "part6.0.od_times", "OTHER", "part6.0.od_times_other", "none");

        String sheet = maker.sheet(id);
        assertThat(sheet).contains("₹ 4,50,00,000.00", "Capacity expansion", "20.00", "Residential flat", "12.50",
                "4.50", ">Good<", "DRAFT - NOT APPROVED");
        assertThat(maker.history(id)).contains("Net worth", "45000000");

        assertThat(maker.act(id, "SUBMIT", "").body()).contains("Pending Approval");
        assertThat(maker.act(id, "APPROVE", "").statusCode()).isEqualTo(403);
        assertThat(maker.post("/reports/" + id + "/save", List.of("part", "1", "version", "99")).body())
                .contains("modified or locked");
        assertThat(checker.post("/reports/" + id + "/save", List.of("part", "1", "version", "0")).statusCode())
                .isEqualTo(403);

        assertThat(checker.act(id, "RETURN", "no").body()).contains("are required");
        assertThat(checker.act(id, "RETURN", "Purpose is wrong").body()).contains("returned to the maker");
        assertThat(maker.get("/reports/" + id + "/edit").body()).contains("Returned by 222222", "Purpose is wrong");
        assertThat(maker.act(id, "SUBMIT", "").body()).contains("submitted for approval")
                .doesNotContain("Returned by 222222");
        assertThat(checker.act(id, "APPROVE", "").body()).contains("Approved");
        assertThat(maker.sheet(id)).doesNotContain("DRAFT - NOT APPROVED");
        assertThat(excel(maker, id)).contains("Sample Steels Ltd", "Capacity expansion", "Part - VI")
                .doesNotContain("DRAFT");
        assertThat(maker.history(id)).contains("DOWNLOAD");
        assertThat(maker.sheet(id)).contains("uco_bank_logo.png", "Approved by (Checker)", "222222");
        assertThat(checker.act(id, "REOPEN", "Figures need correction").body()).contains("Returned");
    }

    private String excel(Browser browser, long id) throws Exception {
        var response = browser.http.send(HttpRequest.newBuilder(uri("/reports/" + id + "/annex2.xlsx")).build(),
                HttpResponse.BodyHandlers.ofByteArray());
        StringBuilder text = new StringBuilder();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(response.body()))) {
            while (zip.getNextEntry() != null) {
                text.append(new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return text.toString();
    }

    @Test
    @DisplayName("an officer who prepared a report cannot check it")
    void preparerCannotApprove() {
        Browser maker = new Browser("333333", "MAKER");
        long id = maker.create("100200302");
        maker.complete(id);
        maker.act(id, "SUBMIT", "");

        assertThat(new Browser("333333", "CHECKER").act(id, "APPROVE", "").body())
                .contains("must be different officers");
    }

    @Test
    @DisplayName("an incomplete report cannot be submitted, and wrong values are not saved")
    void refusals() {
        Browser maker = new Browser("444444", "MAKER");
        assertThat(maker.post("/reports", List.of("custId", "999999999", "quarter", "Q3FY2627")).body())
                .contains("is not found in Finacle");
        long id = Long.parseLong(maker.post("/reports", List.of("custId", "999999999", "quarter", "Q3FY2627",
                "name", "<script>alert(1)</script>")).uri().getPath().split("/")[2]);

        assertThat(maker.sheet(id)).contains("&lt;script&gt;").doesNotContain("<script>alert");
        assertThat(maker.act(id, "SUBMIT", "").body()).contains("six Parts must be saved");
        String rejected = maker.save(id, 1, "part1.0.business_main", "Trading",
                "directors.n1.person_name", "A Director", "directors.n1.net_worth", "-5").body();
        assertThat(rejected).contains("Not saved", "Trading", "A Director");
        assertThat(maker.sheet(id)).doesNotContain("A Director");
        assertThat(maker.save(id, 1, "part1.0.id", "900002").body()).contains("out of date");
        assertThat(maker.save(id, 1, "version", "99").body()).contains("modified or locked");
    }

    @Test
    @DisplayName("a new quarter carries the old one forward, keeps typed values on Finacle refresh, "
            + "and never changes the old report")
    void quarters() {
        Browser maker = new Browser("555555", "MAKER");
        long id = maker.create("100200304");

        assertThat(maker.form(id, 1)).contains("Sample Group", "Sample State Bank", "Sample Partner Three");
        assertThat(maker.form(id, 3)).contains("Fleet expansion", "96100000");

        maker.save(id, 1, "part1.0.group_affiliation", "New Group", "directors.0.net_worth", "8000000");
        var page = maker.get("/reports/" + id + "/edit").body();
        var version = Pattern.compile("name=\"version\" value=\"(\\d+)\"").matcher(page);
        assertThat(version.find()).isTrue();
        maker.post("/reports/" + id + "/fetch", List.of("version", version.group(1)));

        assertThat(maker.form(id, 1)).contains("New Group", "8000000");
        assertThat(maker.sheet(900002)).contains("Sample Group").doesNotContain("New Group");
    }

    @Test
    @DisplayName("the quarter's last day follows the April to March year")
    void quarterEnds() {
        assertThat(ReportService.quarterEnd("Q1FY2627")).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(ReportService.quarterEnd("Q3FY2627")).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(ReportService.quarterEnd("Q4FY2627")).isEqualTo(LocalDate.of(2027, 3, 31));
        assertThat(ReportService.quarterOf(LocalDate.of(2026, 4, 1))).isEqualTo("Q1FY2627");
        assertThat(ReportService.quarterOf(LocalDate.of(2026, 12, 31))).isEqualTo("Q3FY2627");
        assertThat(ReportService.quarterOf(LocalDate.of(2027, 1, 1))).isEqualTo("Q4FY2627");
    }

    @Test
    @DisplayName("1: Hindi, rupee signs and curly quotes are saved as typed")
    void unicodeSurvivesSaving() {
        Browser maker = new Browser("600001", "MAKER");
        long id = maker.create("UNI001", "Unicode Ltd");
        String text = "इस्पात ₹ “steel”";
        maker.save(id, 1, "part1.0.business_main", text);
        maker.save(id, 1);
        assertThat(maker.form(id, 1)).contains(text);
    }

    @Test
    @DisplayName("2: a report without all six grades cannot be submitted")
    void ungradedCannotBeSubmitted() {
        Browser maker = new Browser("600002", "MAKER");
        long id = maker.create("BLANK02", "Blank Ltd");
        for (int part = 1; part <= 6; part++) {
            maker.save(id, part);
        }
        assertThat(maker.act(id, "SUBMIT", "").body()).contains("six Part VI grades");
    }

    @Test
    @DisplayName("3: a credit balance from Finacle does not block the report")
    void negativeBalance() {
        finacle("NEG001", "N1", -12000);
        Browser maker = new Browser("600003", "MAKER");
        long id = maker.create("NEG001", "");
        assertThat(maker.form(id, 3)).contains("-12000");
        assertThat(maker.save(id, 3).body()).contains("Part 3 saved.");
    }

    @Test
    @DisplayName("4: last quarter's balance is not carried forward, and must be given before submission")
    void oldBalanceIsNotCarried() {
        jdbc.update("INSERT INTO eoi_borrower VALUES (800004, 'CLOSED4')");
        jdbc.update("INSERT INTO eoi_report VALUES (800004, 800004, 'Q2FY2627', 'APPROVED', 1, '123456', 'M', 'C')");
        jdbc.update("INSERT INTO eoi_part3_facility (id, report_id, account_no, outstanding_amount) "
                + "VALUES (800004, 800004, 'OLD4', 80000000)");
        Browser maker = new Browser("600004", "MAKER");
        long id = maker.create("CLOSED4", "Closed Ltd");
        assertThat(maker.form(id, 3)).contains("OLD4").doesNotContain("80000000");
        maker.complete(id);
        assertThat(maker.act(id, "SUBMIT", "").body()).contains("balance outstanding", "OLD4");
    }

    @Test
    @DisplayName("5: fetching again does not bring back what the maker corrected as a second row")
    void fetchAfterCorrection() {
        Browser maker = new Browser("600005", "MAKER");
        jdbc.update("INSERT INTO eoi_finacle_data (cust_id, record_type, person_name) VALUES ('DUP005', 'DIRECTOR', 'A Sen')");
        finacle("DUP005", "D1", 100);
        jdbc.update("INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, security_type, description) "
                + "VALUES ('DUP005', 'SECURITY', 'D1', 'PRIMARY', 'Land')");
        long id = maker.create("DUP005", "");
        maker.save(id, 1, "directors.0.person_name", "Shri A Sen");
        maker.save(id, 3, "facilities.0.securities.0.description", "Land and building");
        maker.post("/reports/" + id + "/fetch", List.of("version", maker.version(maker.get("/reports/" + id + "/edit").body())));
        assertThat(maker.form(id, 1)).contains("A Sen").doesNotContain("directors.1.person_name");
        assertThat(maker.form(id, 3)).doesNotContain("facilities.0.securities.1.description");
    }

    @Test
    @DisplayName("7: pressing Enter in the checker's remarks does nothing")
    void enterDoesNotReturnTheReport() {
        Browser maker = new Browser("600007", "MAKER");
        long id = maker.create("ENTER7", "Enter Ltd");
        maker.complete(id);
        maker.act(id, "SUBMIT", "");
        String page = new Browser("600077", "CHECKER").get("/reports/" + id).body();
        String form = page.substring(page.indexOf("class=\"card panel d-print-none\""));
        assertThat(form.indexOf("<button type=\"submit\" disabled hidden>"))
                .isBetween(0, form.indexOf("action/RETURN"));
    }

    @Test
    @DisplayName("8: a security needs both its type and its details")
    void securityNeedsTypeAndDetails() {
        Browser maker = new Browser("600008", "MAKER");
        long id = maker.create("SEC008", "Security Ltd");
        assertThat(maker.save(id, 3, "facilities.n1.account_no", "S1",
                "facilities.n1.securities.n1.description", "Plot").body()).contains("Not saved", "Security offered");
    }

    @Test
    @DisplayName("9: a stale page shown again after an error cannot overwrite the other maker's work")
    void staleErrorPage() {
        Browser first = new Browser("600009", "MAKER");
        Browser second = new Browser("600099", "MAKER");
        long id = first.create("TWO009", "Two Ltd");
        List<String> old = first.form(id, 1);
        second.save(id, 1, "part1.0.business_main", "BY SECOND");
        old.addAll(List.of("directors.n1.person_name", "X", "directors.n1.net_worth", "-1"));
        String page = first.post("/reports/" + id + "/save", old).body();
        old.set(old.indexOf("version") + 1, first.version(page.substring(page.indexOf("id=\"entry\""))));
        old.set(old.indexOf("directors.n1.net_worth") + 1, "1");
        assertThat(first.post("/reports/" + id + "/save", old).body()).contains("modified or locked");
    }

    @Test
    @DisplayName("10: an officer who edited a report cannot check it")
    void editorCannotApprove() {
        Browser maker = new Browser("600010", "MAKER");
        long id = maker.create("EDIT10", "Edit Ltd");
        maker.complete(id);
        new Browser("600011", "MAKER").act(id, "SUBMIT", "");
        assertThat(new Browser("600010", "CHECKER").act(id, "APPROVE", "").body())
                .contains("must be different officers");
    }

    @Test
    @DisplayName("11: over-long text and odd dates are refused with a message, never an error page")
    void longTextIsRefused() {
        Browser maker = new Browser("600012", "MAKER");
        var named = maker.post("/reports", List.of("custId", "LONG11", "quarter", "Q3FY2627", "name", "x".repeat(200)));
        assertThat(named.statusCode()).isEqualTo(200);
        assertThat(named.body()).contains("too long");
        long id = maker.create("LONG12", "Long Ltd");
        assertThat(maker.save(id, 1, "part1.0.business_main", "क".repeat(150)).body()).contains("too long");
        assertThat(maker.save(id, 2, "part2.0.annual_report_as_on", "+12345-01-01").body()).contains("valid date");
        maker.complete(id);
        maker.act(id, "SUBMIT", "");
        assertThat(new Browser("600013", "CHECKER").act(id, "RETURN", "क".repeat(200)).body()).contains("too long");
    }

    @Test
    @DisplayName("12: simultaneous creation gives no error page, and future or impossible quarters are refused")
    void createRaceAndOddQuarters() {
        var makers = java.util.stream.IntStream.range(0, 4).mapToObj(i -> new Browser("70000" + i, "MAKER")).toList();
        for (int round = 0; round < 5; round++) {
            var form = List.of("custId", "RACE" + round, "quarter", "Q3FY2627", "name", "Race Ltd");
            assertThat(makers.parallelStream().map(m -> m.post("/reports", form).statusCode()).toList())
                    .containsOnly(200);
        }
        for (String quarter : List.of("Q3FY2699", "Q1FY3031")) {
            assertThat(makers.getFirst().post("/reports",
                    List.of("custId", "ODD012", "quarter", quarter, "name", "Odd Ltd")).uri().getPath())
                    .doesNotEndWith("/edit");
        }
    }

    @Test
    @DisplayName("the Excel file says whose report it is and for which date")
    void excelIsIdentified() throws Exception {
        Browser maker = new Browser("600020", "MAKER");
        long id = maker.create("XLS020", "Excel Ltd");
        assertThat(excel(maker, id)).contains("Customer ID XLS020", "Q3FY2627", "Position as on 31-12-2026");
    }

    @Test
    @DisplayName("values that came from Finacle are not shown as typed by the maker")
    void auditMarksFinacleValues() {
        finacle("AUD021", "F1", 500);
        Browser maker = new Browser("600021", "MAKER");
        long id = maker.create("AUD021", "");
        assertThat(maker.history(id)).contains("FINACLE_ADDED").doesNotContain(">ADDED<");
    }

    @Test
    @DisplayName("a borrower reported before, with no report this quarter, is on the dashboard as not started")
    void notStartedBorrowers() {
        jdbc.update("INSERT INTO eoi_borrower VALUES (800022, 'NOT022')");
        jdbc.update("INSERT INTO eoi_report VALUES (800022, 800022, 'Q2FY2627', 'APPROVED', 1, '123456', 'M', 'C')");
        String page = new Browser("600022", "MAKER").get("/dashboard?quarter=Q3FY2627").body();
        assertThat(page).contains("NOT022", "Not Started");
        assertThat(new Browser("600023", "CHECKER").get("/dashboard?quarter=Q1FY2627").body()).doesNotContain("NOT022");
    }

    @Test
    @DisplayName("a draft created by mistake can be cancelled, leaves the dashboard, and can be restored")
    void cancelDraft() {
        Browser maker = new Browser("600024", "MAKER");
        Browser checker = new Browser("600025", "CHECKER");
        long id = maker.create("CAN024", "Cancel Ltd");
        assertThat(checker.act(id, "CANCEL", "Wrong customer id").statusCode()).isEqualTo(403);
        assertThat(maker.act(id, "CANCEL", "no").body()).contains("are required");
        assertThat(maker.act(id, "CANCEL", "Wrong customer id").body()).contains("Report cancelled.", "CANCELLED");
        assertThat(maker.get("/dashboard?quarter=Q3FY2627").body()).doesNotContain("CAN024");
        assertThat(maker.get("/reports/" + id + "/edit").uri().getPath()).doesNotEndWith("/edit");
        assertThat(maker.create("CAN024", "Cancel Ltd")).isEqualTo(id);
        maker.complete(id);
        maker.act(id, "SUBMIT", "");
        checker.act(id, "RETURN", "Please correct it");
        assertThat(maker.act(id, "CANCEL", "Wrong customer id").body()).contains("modified or locked");
    }

    @Test
    @DisplayName("the audit trail says which Part VI item was graded")
    void auditNamesTheGradedItem() {
        Browser maker = new Browser("600026", "MAKER");
        long id = maker.create("AUD026", "Grades Ltd");
        maker.save(id, 6, "part6.0.g_funded", "GOOD", "part6.0.cg_period", "GOOD");
        assertThat(maker.history(id)).contains("I. Conduct of funded facilities: Grade for the report",
                "II. Conduct of contingent facilities: Average period of adjustment");
    }

    private void finacle(String custId, String account, int outstanding) {
        jdbc.update("INSERT INTO eoi_finacle_data (cust_id, record_type, borrower_name) VALUES (?, 'CUSTOMER', 'T Ltd')",
                custId);
        jdbc.update("INSERT INTO eoi_finacle_data (cust_id, record_type, account_no, outstanding_amount) "
                + "VALUES (?, 'FACILITY', ?, ?)", custId, account, outstanding);
    }
}
