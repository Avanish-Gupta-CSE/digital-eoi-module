package com.uco.eoi.borrower;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * All SQL for the dashboard lives here, in native SQL that runs on H2 and Oracle 19c.
 *
 * Annex II puts the amounts on the FACILITIES, not on the report: one borrower can have
 * several facilities in the same quarter. So the screen's "sanctioned limit" and
 * "outstanding" are the sum of that report's facilities, never a stored total.
 */
@Repository
public class BorrowerRepository {

    private static final String FIND_BY_QUARTER = """
            SELECT r.id AS report_id,
                   b.id AS borrower_id,
                   b.borrower_name,
                   b.consortium_name,
                   COALESCE(SUM(f.sanctioned_amount), 0) AS sanctioned_limit,
                   COALESCE(SUM(f.outstanding_amount), 0) AS outstanding,
                   r.status
              FROM eoi_report r
              JOIN eoi_borrower b ON b.id = r.borrower_id
              LEFT JOIN eoi_facility f ON f.report_id = r.id
             WHERE r.report_quarter = ?
               AND b.sol_id = ?
             GROUP BY r.id, b.id, b.borrower_name, b.consortium_name, r.status
             ORDER BY b.borrower_name
            """;

    private static final String FIND_NOT_STARTED = """
            SELECT b.id, b.borrower_name, b.consortium_name
              FROM eoi_borrower b
             WHERE b.sol_id = ?
               AND NOT EXISTS (SELECT 1 FROM eoi_report r
                                WHERE r.borrower_id = b.id AND r.report_quarter = ?)
             ORDER BY b.borrower_name
            """;

    private static final String COUNT_NAME =
            "SELECT COUNT(*) FROM eoi_borrower WHERE sol_id = ? AND UPPER(borrower_name) = UPPER(?)";

    private static final String INSERT_BORROWER = "INSERT INTO eoi_borrower "
            + "(id, borrower_name, address, constitution, business_activity_main, consortium_name, sol_id) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String INSERT_REPORT = "INSERT INTO eoi_report "
            + "(id, borrower_id, report_quarter, status) VALUES (?, ?, ?, 'DRAFT')";

    private static final String COUNT_OWN =
            "SELECT COUNT(*) FROM eoi_borrower WHERE id = ? AND sol_id = ?";

    private final JdbcTemplate jdbc;

    public BorrowerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Borrower> findByQuarter(String quarter, String solId) {
        return jdbc.query(FIND_BY_QUARTER, (rs, rowNumber) -> new Borrower(
                rs.getLong("report_id"),
                rs.getLong("borrower_id"),
                rs.getString("borrower_name"),
                rs.getString("consortium_name"),
                rs.getBigDecimal("sanctioned_limit"),
                rs.getBigDecimal("outstanding"),
                rs.getString("status")), quarter, solId);
    }

    /** Borrowers of the branch that have no report yet for the quarter. */
    public List<NotStarted> findNotStarted(String quarter, String solId) {
        return jdbc.query(FIND_NOT_STARTED, (rs, rowNumber) -> new NotStarted(rs.getLong("id"),
                rs.getString("borrower_name"), rs.getString("consortium_name")), solId, quarter);
    }

    public boolean nameExists(String solId, String name) {
        return jdbc.queryForObject(COUNT_NAME, Integer.class, solId, name) > 0;
    }

    public boolean ownedBy(long borrowerId, String solId) {
        return jdbc.queryForObject(COUNT_OWN, Integer.class, borrowerId, solId) > 0;
    }

    public long insertBorrower(String name, String address, String constitution, String activity,
            String consortium, String solId) {
        long id = nextId();
        jdbc.update(INSERT_BORROWER, id, name, address, constitution, activity, consortium, solId);
        return id;
    }

    public long insertReport(long borrowerId, String quarter) {
        long id = nextId();
        jdbc.update(INSERT_REPORT, id, borrowerId, quarter);
        return id;
    }

    private long nextId() {
        return jdbc.queryForObject("SELECT eoi_seq.NEXTVAL FROM DUAL", Long.class);
    }
}
