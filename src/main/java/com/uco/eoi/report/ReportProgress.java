package com.uco.eoi.report;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Which parts of Annex II are filled for one report.
 *
 * Parts IV and V are often truly empty (no derivatives, no foreign currency), so they are
 * shown but not counted in the percentage.
 */
@Service
public class ReportProgress {

    public record Part(String key, String roman, String title, boolean complete, boolean optional) {
    }

    private static final String PART1 = "SELECT COUNT(*) FROM eoi_report r "
            + "JOIN eoi_borrower b ON b.id = r.borrower_id WHERE r.id = ? "
            + "AND b.address IS NOT NULL AND b.constitution IS NOT NULL "
            + "AND EXISTS (SELECT 1 FROM eoi_borrower_director d WHERE d.borrower_id = b.id)";

    private static final String PART2 = "SELECT COUNT(*) FROM eoi_report WHERE id = ? "
            + "AND irac_classification IS NOT NULL AND internal_rating IS NOT NULL";

    private static final String PART3 = "SELECT COUNT(*) FROM eoi_facility WHERE report_id = ?";
    private static final String PART4 = "SELECT COUNT(*) FROM eoi_derivative WHERE report_id = ?";
    private static final String PART5 = "SELECT COUNT(*) FROM eoi_currency_position WHERE report_id = ?";
    private static final String PART6 = "SELECT COUNT(*) FROM eoi_report_experience "
            + "WHERE report_id = ? AND item_code IN ('I', 'II', 'III', 'IV', 'V', 'VI')";

    private final JdbcTemplate jdbc;

    public ReportProgress(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Part> parts(long reportId) {
        return List.of(
                new Part("part1", "I", "Bio Data of the Company", count(PART1, reportId) > 0, false),
                new Part("part2", "II", "Major credit quality indicators", count(PART2, reportId) > 0, false),
                new Part("part3", "III", "Exposure Details other than Derivatives", count(PART3, reportId) > 0, false),
                new Part("part4", "IV", "Exposure Details - Derivatives Transactions", count(PART4, reportId) > 0, true),
                new Part("part5", "V", "Un-hedged foreign currency exposures", count(PART5, reportId) > 0, true),
                new Part("part6", "VI", "Experience with the borrower", count(PART6, reportId) >= 6, false));
    }

    /** Share of the compulsory parts that are filled, 0 to 100. */
    public static int percent(List<Part> parts) {
        long needed = parts.stream().filter(p -> !p.optional()).count();
        long done = parts.stream().filter(p -> !p.optional() && p.complete()).count();
        return (int) (done * 100 / needed);
    }

    private int count(String sql, long reportId) {
        return jdbc.queryForObject(sql, Integer.class, reportId);
    }
}
