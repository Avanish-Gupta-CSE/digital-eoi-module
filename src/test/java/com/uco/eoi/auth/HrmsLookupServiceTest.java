package com.uco.eoi.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.JdbcTemplate;

class HrmsLookupServiceTest {

    private final HrmsLookupService hrms = new HrmsLookupService(new JdbcTemplate(), "", "");

    @ParameterizedTest
    @CsvSource({"1,MAKER", "2,MAKER", "3,MAKER", "I,MAKER", "iii,MAKER",
            "4,CHECKER", "5,CHECKER", "IV,CHECKER", "VII,CHECKER"})
    @DisplayName("scale 1 to 3 is a maker and scale 4 and above is a checker, in digits or roman")
    void scale_decidesTheRole(String scale, String role) {
        assertThat(hrms.roleFor(scale, "1234")).isEqualTo(role);
    }

    @ParameterizedTest
    @CsvSource({"''", "0", "X", "S1"})
    @DisplayName("a blank, zero or unreadable scale gets no access")
    void unreadableScale_getsNoAccess(String scale) {
        assertThat(hrms.roleFor(scale, "1234")).isNull();
        assertThat(hrms.roleFor(null, "1234")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"7000", "7001", "7115", "7103", "8028", "ABCD", "'12345'"})
    @DisplayName("a SOL id of 7000 or more, or one that is not a number, gets no access")
    void nonBranchSol_getsNoAccess(String sol) {
        assertThat(hrms.roleFor("5", sol)).isNull();
    }

    @Test
    @DisplayName("a branch SOL id below 7000 is accepted, with leading zeros too")
    void branchSol_isAccepted() {
        assertThat(hrms.roleFor("2", "0001")).isEqualTo("MAKER");
        assertThat(hrms.roleFor("4", "6999")).isEqualTo("CHECKER");
        assertThat(hrms.roleFor("4", null)).isNull();
    }
}
