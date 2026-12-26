package com.uco.eoi.report;

import com.uco.eoi.auth.StaffPrincipal;
import com.uco.eoi.common.IndianMoney;
import com.uco.eoi.report.Form.Section;
import com.uco.eoi.report.Store.Change;
import com.uco.eoi.report.Store.Row;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The rules: who may do what to a report, and in which state. */
@Service
public class ReportService {

    public record Report(long id, long borrowerId, String custId, String quarter, String status, int version,
            String savedParts, String submittedBy, String checkedBy) {
        public boolean isEditable() {
            return status.equals("DRAFT") || status.equals("RETURNED");
        }
    }

    public record Line(long id, String custId, String name, String sanctioned, String outstanding,
            String status, int partsSaved, boolean overdue) {
    }

    public record Event(String at, String who, String role, String action, String field, String oldValue,
            String newValue, String remarks) {
    }

    /** The maker-checker steps: from which states, to which, by whom. */
    public enum Action {
        SUBMIT(StaffPrincipal.MAKER, "DRAFT", "RETURNED", "SUBMITTED", false),
        APPROVE(StaffPrincipal.CHECKER, "SUBMITTED", "SUBMITTED", "APPROVED", false),
        RETURN(StaffPrincipal.CHECKER, "SUBMITTED", "SUBMITTED", "RETURNED", true),
        REOPEN(StaffPrincipal.CHECKER, "APPROVED", "APPROVED", "RETURNED", true),
        /** Only a draft that was never submitted: for a report created by mistake. */
        CANCEL(StaffPrincipal.MAKER, "DRAFT", "DRAFT", "CANCELLED", true);

        final String role;
        final String from;
        final String alsoFrom;
        final String to;
        final boolean needsReason;

        Action(String role, String from, String alsoFrom, String to, boolean needsReason) {
            this.role = role;
            this.from = from;
            this.alsoFrom = alsoFrom;
            this.to = to;
            this.needsReason = needsReason;
        }
    }

    private static final Change NONE = new Change("", "", "", "");
    private static final Pattern QUARTER = Pattern.compile("Q[1-4]FY\\d{4}");
    private static final Pattern CUST_ID = Pattern.compile("[A-Za-z0-9]{3,20}");
    private static final String STALE = "This report has been modified or locked since you opened it. Please reload the page.";

    private static final String REPORT = """
            SELECT r.id, r.borrower_id, b.cust_id, r.report_quarter, r.status, r.version, r.saved_parts,
                   r.submitted_by, r.checked_by
              FROM eoi_report r JOIN eoi_borrower b ON b.id = r.borrower_id
            """;

    private static final String DASHBOARD = """
            SELECT r.id, b.cust_id, p.borrower_name, r.status, r.saved_parts,
                   (SELECT SUM(f.sanctioned_amount) FROM eoi_part3_facility f WHERE f.report_id = r.id) AS sanctioned,
                   (SELECT SUM(f.outstanding_amount) FROM eoi_part3_facility f WHERE f.report_id = r.id) AS outstanding
              FROM eoi_report r
              JOIN eoi_borrower b ON b.id = r.borrower_id
              LEFT JOIN eoi_part1 p ON p.report_id = r.id
             WHERE r.report_quarter = ? AND r.status <> 'CANCELLED'
             ORDER BY p.borrower_name, b.cust_id
            """;

    /** Reports of borrowers that have none for the quarter asked. */
    private static final String WITHOUT_REPORT = """
            SELECT b.cust_id, p.borrower_name, r.report_quarter
              FROM eoi_report r
              JOIN eoi_borrower b ON b.id = r.borrower_id
              LEFT JOIN eoi_part1 p ON p.report_id = r.id
             WHERE r.status <> 'CANCELLED' AND NOT EXISTS (SELECT 1 FROM eoi_report x
                   WHERE x.borrower_id = r.borrower_id AND x.report_quarter = ? AND x.status <> 'CANCELLED')
             ORDER BY p.borrower_name, b.cust_id
            """;

    private final JdbcTemplate jdbc;
    private final Store store;
    private final int dueDays;

    public ReportService(JdbcTemplate jdbc, Store store, @Value("${eoi.due-days}") int dueDays) {
        this.jdbc = jdbc;
        this.store = store;
        this.dueDays = dueDays;
    }

    public Report report(long id) {
        return jdbc.query(REPORT + " WHERE r.id = ?", (rs, _) -> new Report(rs.getLong(1), rs.getLong(2),
                        rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6),
                        rs.getString(7) == null ? "" : rs.getString(7), rs.getString(8), rs.getString(9)), id)
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** Every section of a report, keyed as in Form. */
    public Map<String, List<Row>> data(long reportId) {
        Map<String, List<Row>> data = new LinkedHashMap<>();
        Form.SECTIONS.forEach(s -> data.put(s.key(), store.rows(s, reportId)));
        return data;
    }

    public List<Line> dashboard(String quarter) {
        boolean late = LocalDate.now().isAfter(quarterEnd(quarter).plusDays(dueDays));
        List<Line> lines = new ArrayList<>(jdbc.query(DASHBOARD, (rs, _) -> {
            String parts = rs.getString("saved_parts");
            return new Line(rs.getLong("id"), rs.getString("cust_id"), rs.getString("borrower_name"),
                    IndianMoney.format(rs.getBigDecimal("sanctioned")),
                    IndianMoney.format(rs.getBigDecimal("outstanding")), rs.getString("status"),
                    parts == null ? 0 : parts.length(), late && !rs.getString("status").equals("APPROVED"));
        }, quarter));
        lines.addAll(notStarted(quarter, late));
        return lines;
    }

    /** Borrowers reported in an earlier quarter and not yet in this one (only once it has begun). */
    private List<Line> notStarted(String quarter, boolean late) {
        LocalDate end = quarterEnd(quarter);
        if (end.isAfter(quarterEnd(quarterOf(LocalDate.now())))) {
            return List.of();
        }
        Map<String, Line> lines = new LinkedHashMap<>();
        jdbc.query(WITHOUT_REPORT, rs -> {
            if (quarterEnd(rs.getString("report_quarter")).isBefore(end)) {
                String custId = rs.getString("cust_id");
                lines.put(custId, new Line(0, custId, rs.getString("borrower_name"), "", "", "NOT_STARTED", 0, late));
            }
        }, quarter);
        return List.copyOf(lines.values());
    }

    public List<String> quarters() {
        return jdbc.queryForList("SELECT DISTINCT report_quarter FROM eoi_report", String.class);
    }

    /** The quarter a date falls in, written like Q3FY2627. */
    public static String quarterOf(LocalDate day) {
        int quarter = (day.getMonthValue() + 8) / 3 % 4 + 1;
        int year = day.getMonthValue() >= 4 ? day.getYear() : day.getYear() - 1;
        return "Q%dFY%02d%02d".formatted(quarter, year % 100, (year + 1) % 100);
    }

    /** The last day of a quarter written like Q3FY2627 (April to March year). */
    public static LocalDate quarterEnd(String quarter) {
        if (!QUARTER.matcher(quarter).matches()
                || Integer.parseInt(quarter.substring(6)) != (Integer.parseInt(quarter.substring(4, 6)) + 1) % 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        int q = quarter.charAt(1) - '0';
        int year = 2000 + Integer.parseInt(quarter.substring(q == 4 ? 6 : 4, q == 4 ? 8 : 6));
        int month = q == 4 ? 3 : 3 + q * 3;
        return LocalDate.of(year, month, month == 3 || month == 12 ? 31 : 30);
    }

    /**
     * A new report: the borrower's previous quarter is carried forward (Parts I to V), then
     * Finacle values are laid over it. The name is only needed when Finacle does not know the id.
     */
    @Transactional
    public long create(String custId, String quarter, String name, StaffPrincipal staff) {
        require(staff, StaffPrincipal.MAKER);
        String id = custId.strip();
        if (!CUST_ID.matcher(id).matches()) {
            throw new IllegalStateException("Enter the Customer ID: 3 to 20 letters or digits.");
        }
        if (quarterEnd(quarter).isAfter(quarterEnd(quarterOf(LocalDate.now())))) {
            throw new IllegalStateException("A report cannot be created for a quarter that has not begun.");
        }
        List<Long> borrower = jdbc.queryForList("SELECT id FROM eoi_borrower WHERE cust_id = ?", Long.class, id);
        boolean inFinacle = !jdbc.queryForList(
                "SELECT cust_id FROM eoi_finacle_data WHERE cust_id = ?", String.class, id).isEmpty();
        if (borrower.isEmpty() && !inFinacle && name.isBlank()) {
            throw new IllegalStateException("Customer ID " + id + " is not found in Finacle. Check it, "
                    + "or type the borrower's name as well to create the report by hand.");
        }
        long borrowerId = borrower.isEmpty() ? store.nextId() : borrower.getFirst();
        if (borrower.isEmpty()) {
            jdbc.update("INSERT INTO eoi_borrower (id, cust_id) VALUES (?, ?)", borrowerId, id);
        }
        List<Report> earlier = jdbc.query(REPORT + " WHERE r.borrower_id = ?", (rs, _) -> new Report(rs.getLong(1),
                borrowerId, id, rs.getString(4), rs.getString(5), 0, "", null, null), borrowerId);
        Optional<Report> same = earlier.stream().filter(r -> r.quarter().equals(quarter)).findFirst();
        if (same.isPresent()) {
            // creating a cancelled report again brings it back, with what it held
            if (jdbc.update("UPDATE eoi_report SET status = 'DRAFT', version = version + 1 "
                    + "WHERE id = ? AND status = 'CANCELLED'", same.get().id()) == 0) {
                throw new IllegalStateException("A report for this borrower and quarter already exists.");
            }
            audit(same.get().id(), "RESTORED", staff, NONE, null);
            return same.get().id();
        }
        long reportId = store.nextId();
        jdbc.update("INSERT INTO eoi_report (id, borrower_id, report_quarter, status) VALUES (?, ?, ?, 'DRAFT')",
                reportId, borrowerId, quarter);
        audit(reportId, "CREATED", staff, NONE, null);
        earlier.stream()
                .filter(r -> !r.status().equals("CANCELLED") && quarterEnd(r.quarter()).isBefore(quarterEnd(quarter)))
                .max(Comparator.comparing(r -> quarterEnd(r.quarter())))
                .ifPresent(previous -> carryForward(previous.id(), reportId));
        if (!name.isBlank() && !inFinacle && store.rows(Form.SECTIONS.getFirst(), reportId).isEmpty()) {
            Row row = Row.blank();
            row.v().put("borrower_name", name.strip());
            List<String> errors = store.check(Form.SECTIONS.getFirst(), List.of(row));
            if (!errors.isEmpty()) {
                throw new IllegalStateException(errors.getFirst());
            }
            write(Form.SECTIONS.getFirst(), reportId, List.of(row), staff, "");
        }
        fillFromFinacle(reportId, id, staff);
        return reportId;
    }

    private void carryForward(long from, long to) {
        for (Section s : Form.SECTIONS) {
            if (s.part() == 6) {
                continue;   // experience is of the period: graded afresh every quarter
            }
            List<Row> copy = store.rows(s, from).stream().map(ReportService::unsaved).toList();
            copy.forEach(r -> {
                r.v().remove("changes_shareholding");
                r.v().remove("outstanding_amount");   // as on a date: from Finacle or the maker, afresh
            });
            store.save(s, to, null, copy, List.of(), new ArrayList<>());
        }
    }

    private static Row unsaved(Row row) {
        return new Row("", row.v(), new ArrayList<>(row.kids().stream().map(ReportService::unsaved).toList()));
    }

    /**
     * Saves one Part. Returns the problems, empty when saved. Nothing is written when a value
     * is wrong, and nothing at all unless the report is still editable at the version the maker saw.
     */
    @Transactional
    public List<String> save(long reportId, int version, int part, Map<String, List<Row>> posted,
            StaffPrincipal staff) {
        require(staff, StaffPrincipal.MAKER);
        List<Section> sections = Form.SECTIONS.stream().filter(s -> s.part() == part).toList();
        List<String> errors = new ArrayList<>();
        sections.forEach(s -> errors.addAll(store.check(s, posted.getOrDefault(s.key(), List.of()))));
        requireSecurities(posted.getOrDefault("facilities", List.of()), errors);
        if (sections.isEmpty() || !errors.isEmpty()) {
            return errors;
        }
        claim(reportId, version);
        String saved = report(reportId).savedParts();
        if (!saved.contains(String.valueOf(part))) {
            jdbc.update("UPDATE eoi_report SET saved_parts = ? WHERE id = ?", saved + part, reportId);
        }
        sections.forEach(s -> write(s, reportId, posted.getOrDefault(s.key(), List.of()), staff, ""));
        return errors;
    }

    /** Pulls Finacle again. Finacle fields are replaced; everything the maker typed is kept. */
    @Transactional
    public void fetch(long reportId, int version, StaffPrincipal staff) {
        require(staff, StaffPrincipal.MAKER);
        claim(reportId, version);
        fillFromFinacle(reportId, report(reportId).custId(), staff);
        audit(reportId, "FINACLE_FETCH", staff, NONE, null);
    }

    private void fillFromFinacle(long reportId, String custId, StaffPrincipal staff) {
        for (Section s : Form.SECTIONS) {
            if (s.finSql() == null) {
                continue;
            }
            List<Row> rows = new ArrayList<>(store.rows(s, reportId));
            merge(s, rows, store.finacle(s, custId));
            if (s.child() != null) {
                rows.stream().filter(r -> !r.v().getOrDefault("account_no", "").isEmpty())
                        .forEach(r -> merge(s.child(), r.kids(),
                                store.finacle(s.child(), custId,
                                        r.v().getOrDefault(Store.SOURCE, r.v().get("account_no")))));
            }
            List<String> errors = store.check(s, rows);
            if (!errors.isEmpty()) {
                throw new IllegalStateException("A value from Finacle cannot be saved. " + errors.getFirst());
            }
            write(s, reportId, rows, staff, "FINACLE_");
        }
    }

    /** Lays Finacle rows over ours: same key updates only Finacle's non-empty values, else adds. */
    private static void merge(Section s, List<Row> ours, List<Row> finacle) {
        for (Row incoming : finacle) {
            String source = String.join("|", s.match().stream().map(k -> incoming.v().getOrDefault(k, "")).toList());
            if (!s.match().isEmpty()) {
                incoming.v().put(Store.SOURCE, source);
            }
            // first the row that came from this Finacle row (the maker may have corrected it), else the same values
            ours.stream()
                    .filter(row -> !s.match().isEmpty() && source.equalsIgnoreCase(row.v().get(Store.SOURCE)))
                    .findFirst()
                    .or(() -> ours.stream()
                            .filter(row -> row.v().getOrDefault(Store.SOURCE, "").isEmpty())
                            .filter(row -> s.match().stream().allMatch(key -> row.v().getOrDefault(key, "")
                                    .equalsIgnoreCase(incoming.v().getOrDefault(key, ""))))
                            .findFirst())
                    .ifPresentOrElse(row -> incoming.v().forEach((k, v) -> {
                        if (!v.isEmpty()) {
                            row.v().put(k, v);
                        }
                    }), () -> ours.add(incoming));
        }
    }

    private void write(Section s, long reportId, List<Row> rows, StaffPrincipal staff, String source) {
        List<Change> changes = new ArrayList<>();
        store.save(s, reportId, null, rows, store.rows(s, reportId), changes);
        changes.forEach(c -> audit(reportId, source + c.action(), staff, c, null));
    }

    /** Takes the row lock: fails unless the report is editable and unchanged since the page was shown. */
    private void claim(long reportId, int version) {
        if (jdbc.update("UPDATE eoi_report SET version = version + 1 WHERE id = ? AND version = ? "
                + "AND status IN ('DRAFT', 'RETURNED')", reportId, version) == 0) {
            throw new IllegalStateException(STALE);
        }
    }

    @Transactional
    public void act(long reportId, Action action, int version, String remarks, StaffPrincipal staff) {
        require(staff, action.role);
        Report report = report(reportId);
        String reason = remarks == null ? "" : remarks.strip();
        if (action.needsReason && reason.length() < 10) {
            throw new IllegalStateException("Remarks of 10 to 500 characters are required.");
        }
        if (action == Action.SUBMIT && report.savedParts().length() < Form.PARTS.size()) {
            throw new IllegalStateException("All six Parts must be saved before the report is submitted.");
        }
        if (reason.getBytes(StandardCharsets.UTF_8).length > 500) {
            throw new IllegalStateException("The remarks are too long (Hindi letters and ₹ count as three).");
        }
        if (action == Action.SUBMIT) {
            requireComplete(reportId);
        }
        if (action.role.equals(StaffPrincipal.CHECKER) && (staff.empNo().equals(report.submittedBy())
                || prepared(reportId, staff.empNo()))) {
            throw new IllegalStateException("You prepared this report. Maker and Checker must be different officers.");
        }
        // submitted_by or checked_by, by who acted; a cancel changes neither
        String column = action == Action.SUBMIT ? "submitted_by" : "checked_by";
        String sql = "UPDATE eoi_report SET status = ?, " + (action == Action.CANCEL ? "submitted_by = COALESCE(submitted_by, ?)"
                : column + " = ?") + ", version = version + 1 WHERE id = ? AND version = ? AND status IN (?, ?)";
        if (jdbc.update(sql, action.to, staff.empNo(), reportId, version, action.from, action.alsoFrom) == 0) {
            throw new IllegalStateException(STALE);
        }
        audit(reportId, action.name(), staff, NONE, reason);
    }

    /** What a report must hold before it goes to the checker. */
    private void requireComplete(long reportId) {
        Map<String, List<Row>> data = data(reportId);
        boolean named = data.get("part1").stream().anyMatch(r -> !r.v().getOrDefault("borrower_name", "").isEmpty());
        boolean graded = data.get("part6").stream().anyMatch(r -> Form.SECTIONS.getLast().fields().stream()
                .filter(f -> f.type() == Form.Type.GRADE).allMatch(f -> !r.v().getOrDefault(f.name(), "").isEmpty()));
        if (!named || !graded) {
            throw new IllegalStateException("The borrower's name and all six Part VI grades are required.");
        }
        for (Row facility : data.get("facilities")) {
            if (facility.v().getOrDefault("outstanding_amount", "").isEmpty()) {
                throw new IllegalStateException("Enter the balance outstanding (0 if nil) of account "
                        + facility.v().getOrDefault("account_no", "") + " in Part III, or remove the facility.");
            }
        }
        List<String> errors = new ArrayList<>();
        requireSecurities(data.get("facilities"), errors);
        if (!errors.isEmpty()) {
            throw new IllegalStateException(errors.getFirst());
        }
    }

    /** A security without its type or its details would be missing from the printed report. */
    private static void requireSecurities(List<Row> facilities, List<String> errors) {
        boolean half = facilities.stream().flatMap(f -> f.kids().stream()).anyMatch(s ->
                s.v().getOrDefault("security_type", "").isEmpty() != s.v().getOrDefault("description", "").isEmpty());
        if (half) {
            errors.add("Security offered: choose the type and enter the details of each security.");
        }
    }

    /** Whether this officer entered or changed anything in the report as a maker. */
    private boolean prepared(long reportId, String empNo) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM eoi_audit WHERE report_id = ? AND actor_id = ? "
                + "AND actor_role = 'MAKER' AND action <> 'DOWNLOAD'", Integer.class, reportId, empNo) > 0;
    }

    public void downloaded(long reportId, StaffPrincipal staff) {
        audit(reportId, "DOWNLOAD", staff, NONE, null);
    }

    /** Why the report came back, for the maker to see; empty unless it is RETURNED. */
    public Optional<Event> returned(Report report) {
        return !report.status().equals("RETURNED") ? Optional.empty() : history(report.id()).stream()
                .filter(e -> e.action().equals("RETURN") || e.action().equals("REOPEN")).findFirst();
    }

    public List<Event> history(long reportId) {
        return jdbc.query("SELECT TO_CHAR(created_at, 'DD-MM-YYYY HH24:MI'), actor_id, actor_role, action, "
                        + "field_name, old_value, new_value, remarks FROM eoi_audit WHERE report_id = ? "
                        + "ORDER BY id DESC",
                (rs, _) -> new Event(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)), reportId);
    }

    private void audit(long reportId, String action, StaffPrincipal staff, Change change, String remarks) {
        jdbc.update("INSERT INTO eoi_audit (id, report_id, action, actor_id, actor_role, field_name, old_value, "
                        + "new_value, remarks, created_at) VALUES (eoi_seq.NEXTVAL, ?, ?, ?, ?, ?, ?, ?, ?, "
                        + "CURRENT_TIMESTAMP)",
                reportId, action, staff.empNo(), staff.role(), cut(change.field(), 250),
                cut(change.oldValue(), 2000), cut(change.newValue(), 2000), remarks);
    }

    /** Oracle counts VARCHAR in bytes, so a long value is cut to the column's size in UTF-8. */
    private static String cut(String text, int bytes) {
        ByteBuffer out = ByteBuffer.allocate(bytes);
        CharBuffer in = CharBuffer.wrap(text);
        StandardCharsets.UTF_8.newEncoder().encode(in, out, true);   // stops before a character that does not fit
        return text.substring(0, in.position());
    }

    private static void require(StaffPrincipal staff, String role) {
        if (!role.equals(staff.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
