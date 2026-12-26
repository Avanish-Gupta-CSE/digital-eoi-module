package com.uco.eoi.auth;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Who the officer is, from the bank's HRMS: the contact row, with today's posting (employee_tenure)
 * laid over it. Retired employees are refused. The rules are those of UcoRealtyStaff.
 */
@Service
public class HrmsLookupService {

    private static final List<String> ROMAN = List.of("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII");
    private static final Set<String> EXECUTIVE_CADRES = Set.of("EXEC", "EXECUTIVE", "EX");

    private final JdbcTemplate jdbc;
    private final String schema;

    public HrmsLookupService(JdbcTemplate jdbc, @Value("${uco.sso.hrms-schema:HRMS_DBA}") String schema) {
        this.jdbc = jdbc;
        this.schema = schema.strip();
    }

    /** False on a laptop with no HRMS. */
    public boolean available() {
        return !schema.isEmpty();
    }

    /** The officer, or null when unknown, retired, or with no readable scale. */
    public StaffPrincipal findByEmployeeNumber(String empNo) {
        if (!available()) {
            return null;
        }
        String sql = "SELECT e.NAME, NVL(t.POSTING_SOL, e.POSTING_SOL_ID), NVL(t.SCALE_CODE, e.SCALE_CODE), "
                + "e.CADRE_CODE, e.RETIRE_FLAG FROM " + schema + ".employee_contact_details e "
                + "LEFT JOIN " + schema + ".employee_tenure t ON t.EMPNO = e.EMPNO AND t.STATUS_FLAG = 'V' "
                + "AND SYSDATE BETWEEN t.EFF_FROM_DATE AND t.EFF_TO_DATE WHERE e.EMPNO = ?";
        return jdbc.query(sql, (rs, _) -> {
            String role = roleFor(rs.getString(3), rs.getString(4));
            return "RT".equals(rs.getString(5)) || role == null ? null
                    : new StaffPrincipal(empNo, rs.getString(1), rs.getString(2), role);
        }, empNo).stream().filter(Objects::nonNull).findFirst().orElse(null);
    }

    /** Decision 024: Scale 4 and above (or an executive) checks, Scale 1 to 3 makes, others get nothing. */
    static String roleFor(String scaleCode, String cadre) {
        int scale = 0;
        for (String word : String.valueOf(scaleCode).toUpperCase(Locale.ROOT).split("[^A-Z0-9]+")) {
            scale = Math.max(scale, word.matches("\\d{1,2}") ? Integer.parseInt(word) : ROMAN.indexOf(word));
        }
        if (scale >= 4 || cadre != null && EXECUTIVE_CADRES.contains(cadre.strip().toUpperCase(Locale.ROOT))) {
            return StaffPrincipal.CHECKER;
        }
        return scale >= 1 ? StaffPrincipal.MAKER : null;
    }
}
