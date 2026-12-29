package com.uco.eoi.auth;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Reads the officer's details from the bank's HRMS schema.
 *
 * Three tables are used: employee_contact_details for the name and the post,
 * employee_tenure for the scale code that is valid today, and branch_master for
 * whether the officer's branch is active (STATUS_FLAG 'V'). The schema names come
 * from uco.sso.hrms-schema and uco.sso.branch-schema. An empty HRMS schema means
 * there is no HRMS, and the lookup returns null.
 */
@Service
public class HrmsLookupService {

    /** Scale 1 to 3 make; scale 4 and above check. The scale may come as a digit or a roman numeral. */
    private static final int FIRST_CHECKER_SCALE = 4;

    /** The module is for branches only: a SOL id of 7000 or more is a zonal or head office. */
    private static final int FIRST_NON_BRANCH_SOL = 7000;

    private static final Map<String, Integer> ROMAN_SCALES = Map.of(
            "I", 1, "II", 2, "III", 3, "IV", 4, "V", 5, "VI", 6, "VII", 7);

    private final JdbcTemplate jdbc;
    private final String schema;
    private final String schemaOfBranches;

    public HrmsLookupService(JdbcTemplate jdbc,
                              @Value("${uco.sso.hrms-schema:HRMS_DBA}") String schema,
                              @Value("${uco.sso.branch-schema:MHRMS_DBA}") String schemaOfBranches) {
        this.jdbc = jdbc;
        this.schema = schema == null ? "" : schema.trim();
        this.schemaOfBranches = schemaOfBranches.trim();
    }

    /**
     * The officer with this employee number, or null when HRMS has no row.
     */
    public StaffPrincipal findByEmployeeNumber(String empNo) {
        if (schema.isEmpty() || empNo == null || empNo.isBlank()) {
            return null;
        }
        String sql = "SELECT e.EMPNO, e.NAME, e.POSTING_SOL_ID, e.SCALE_CODE, e.DESIG "
                + "FROM " + schema + ".employee_contact_details e "
                + "WHERE e.EMPNO = ?";
        List<StaffPrincipal> found = jdbc.query(sql, this::toPrincipal, empNo);
        if (found.isEmpty()) {
            return null;
        }
        StaffPrincipal contact = found.get(0);
        return withTenure(contact);
    }

    /** Reads the scale code that is valid today, and fixes the role from it. */
    private StaffPrincipal withTenure(StaffPrincipal contact) {
        String sql = "SELECT t.SCALE_CODE FROM " + schema + ".employee_tenure t "
                + "WHERE t.EMPNO = ? "
                + "AND SYSDATE BETWEEN t.EFF_FROM_DATE AND t.EFF_TO_DATE "
                + "AND t.STATUS_FLAG = 'V'";
        List<String> scales = jdbc.query(sql,
                (rs, row) -> rs.getString(1), contact.empNo());
        String scale = scales.isEmpty() ? contact.scaleCode() : scales.get(0);
        String role = roleFor(scale, contact.solId());
        if (role != null && !isActiveBranch(contact.solId())) {
            role = null;
        }
        return new StaffPrincipal(contact.empNo(), contact.name(), contact.solId(),
                scale, contact.designation(), role);
    }

    /** The name and region of a branch, for the profile card. */
    public record Branch(String name, String region) {
    }

    /** The branch of this SOL id, or null when branch_master does not have it. */
    public Branch branchOf(String solId) {
        return jdbc.query("SELECT b.SOL_DESC, b.REGION_NAME "
                + "FROM " + schemaOfBranches + ".branch_master b WHERE b.SOL_ID = ?",
                (rs, row) -> new Branch(rs.getString(1), rs.getString(2)), solId)
                .stream().findFirst().orElse(null);
    }

    /** True when branch_master has this SOL id as a valid branch. */
    private boolean isActiveBranch(String solId) {
        String sql = "SELECT COUNT(*) "
                + "FROM " + schemaOfBranches + ".branch_master b "
                + "WHERE b.SOL_ID = ? AND b.STATUS_FLAG = 'V'";
        return jdbc.queryForObject(sql, Integer.class, solId.trim()) > 0;
    }

    /** Builds a principal from one row of employee_contact_details. */
    private StaffPrincipal toPrincipal(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        String empNo = rs.getString("EMPNO");
        String name = rs.getString("NAME");
        String solId = rs.getString("POSTING_SOL_ID");
        String scaleCode = rs.getString("SCALE_CODE");
        String designation = rs.getString("DESIG");
        return new StaffPrincipal(empNo, name, solId, scaleCode, designation,
                roleFor(scaleCode, solId));
    }

    /**
     * The role of the officer, or null when the officer may not use the module.
     *
     * Only branch officers (SOL id below 7000) with a scale of 1 or more may sign in.
     * Scale 1 to 3 is a maker, scale 4 and above is a checker. A blank or unreadable
     * scale or SOL id gets no access.
     */
    public String roleFor(String scaleCode, String solId) {
        if (!isBranchSol(solId)) {
            return null;
        }
        int scale = scaleNumber(scaleCode);
        if (scale < 1) {
            return null;
        }
        return scale >= FIRST_CHECKER_SCALE ? StaffPrincipal.CHECKER : StaffPrincipal.MAKER;
    }

    /** True for a numeric SOL id below 7000. */
    private static boolean isBranchSol(String solId) {
        String sol = solId == null ? "" : solId.trim();
        return sol.matches("\\d{1,4}") && Integer.parseInt(sol) < FIRST_NON_BRANCH_SOL;
    }

    /** The scale as a number, 0 when it is blank or not understood. */
    private static int scaleNumber(String scaleCode) {
        String scale = scaleCode == null ? "" : scaleCode.trim().toUpperCase(Locale.ROOT);
        if (scale.matches("\\d{1,2}")) {
            return Integer.parseInt(scale);
        }
        return ROMAN_SCALES.getOrDefault(scale, 0);
    }
}
