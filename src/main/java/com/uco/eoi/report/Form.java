package com.uco.eoi.report;

import static com.uco.eoi.report.Form.Kind.FIXED;
import static com.uco.eoi.report.Form.Kind.MANY;
import static com.uco.eoi.report.Form.Kind.ONE;
import static com.uco.eoi.report.Form.Src.F;
import static com.uco.eoi.report.Form.Src.FM;
import static com.uco.eoi.report.Form.Src.M;
import static com.uco.eoi.report.Form.Type.AREA;
import static com.uco.eoi.report.Form.Type.DATE;
import static com.uco.eoi.report.Form.Type.GRADE;
import static com.uco.eoi.report.Form.Type.MONEY;
import static com.uco.eoi.report.Form.Type.NUMBER;
import static com.uco.eoi.report.Form.Type.POINT;
import static com.uco.eoi.report.Form.Type.SELECT;
import static com.uco.eoi.report.Form.Type.TEXT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Annex II, described once. The entry screens, validation, change history, Finacle fetch and
 * carry-forward are all driven by this list: a new field is one line here and one column in
 * schema.sql (and one row in {@link Annex2} to print it).
 *
 * Table and column names in SQL come only from this file, never from the request.
 */
public final class Form {

    /** Where the value comes from (FCC, owner-reported): Finacle, Finacle else manual, manual. */
    public enum Src { F, FM, M }

    public enum Type { TEXT, AREA, DATE, MONEY, NUMBER, SELECT, GRADE, POINT }

    /** ONE row per report, MANY rows, or a FIXED set of lines printed on the form. */
    public enum Kind { ONE, MANY, FIXED }

    /** options: allowed values of a SELECT, suggestions of a TEXT, band texts of a POINT. */
    public record Field(String name, String label, Src src, Type type, int max, String group,
            Map<String, String> options) {
        /** The label with its group, for where it stands alone (Part VI repeats labels in each group). */
        String fullLabel() {
            return group.isEmpty() ? label : group + ": " + label;
        }
    }

    /**
     * finSql reads the Finacle table (parameters: customer id, then the parent's account number
     * for a child section); match names the fields that identify a row there.
     */
    public record Section(String key, int part, String title, String table, Kind kind,
            List<Field> fields, Section child, String finSql, List<String> match) {
    }

    public static final Map<String, String> GRADES =
            options("GOOD", "Good", "SATISFACTORY", "Satisfactory", "BELOW_PAR", "Below Par");

    public static final Map<String, String> SECURITY_TYPES = options(
            "PRIMARY", "Primary", "COLLATERAL", "Collateral",
            "GUARANTEE", "Personal / Corporate Guarantees", "CASH_FLOW", "Extent of control over cash flow");

    /** The seven contract lines printed in Part IV. */
    public static final Map<String, String> DERIVATIVES = options(
            "A1", "Forex Forward contracts", "A2", "Interest rate Swaps",
            "A3", "Foreign Currency Options", "A4", "Any other contracts (Please specify)",
            "B1", "Contracts involving only interest rate derivatives.",
            "B2", "Other contracts including those involving foreign currency derivatives",
            "B3", "Any other contracts (Please specify)");

    public static final List<String> PARTS = List.of("Bio data", "Credit quality", "Exposure",
            "Derivatives", "FX exposure", "Experience");

    private static final Section SECURITIES = new Section("securities", 3, "Security offered",
            "eoi_part3_security", MANY, List.of(
                    new Field("security_type", "Type", FM, SELECT, 20, "", SECURITY_TYPES),
                    text("description", "Details", FM, 500)),
            null, "SELECT security_type, description FROM eoi_finacle_data "
                    + "WHERE record_type = 'SECURITY' AND cust_id = ? AND account_no = ?",
            List.of("security_type", "description"));

    public static final List<Section> SECTIONS = List.of(
            new Section("part1", 1, "Bio data of the company", "eoi_part1", ONE, List.of(
                    text("borrower_name", "Borrowing party's name", F, 150),
                    text("constitution", "Constitution", F, 80, "Public Limited Company",
                            "Private Limited Company", "Limited Liability Partnership", "Partnership",
                            "Proprietorship", "Trust", "Society"),
                    area("address", "Address", F, 500),
                    text("business_main", "Business activity: main", M, 200),
                    text("group_affiliation", "Group affiliation, if any", M, 200),
                    area("associate_concerns", "Data on associate concerns, if banking with us", M, 1000),
                    area("changes_shareholding", "Changes in shareholding and management since the previous report",
                            M, 1000)),
                    null, "SELECT borrower_name, address, constitution FROM eoi_finacle_data "
                            + "WHERE record_type = 'CUSTOMER' AND cust_id = ?",
                    List.of()),
            new Section("directors", 1, "Directors / Partners and net worth", "eoi_part1_director", MANY, List.of(
                    text("person_name", "Name", FM, 150), text("designation", "Designation", FM, 80),
                    field("net_worth", "Net worth (₹)", M, MONEY)),
                    null, "SELECT person_name, designation FROM eoi_finacle_data "
                            + "WHERE record_type = 'DIRECTOR' AND cust_id = ? ORDER BY person_name",
                    List.of("person_name")),
            new Section("allied", 1, "Allied business activities", "eoi_part1_allied", MANY,
                    List.of(text("activity", "Activity", M, 200)), null, null, List.of()),
            new Section("banks", 1, "Other financing banks", "eoi_part1_bank", MANY,
                    List.of(text("bank_name", "Bank", M, 150)), null, null, List.of()),
            new Section("part2", 2, "Major credit quality indicators", "eoi_part2", ONE, List.of(
                    text("irac", "IRAC classification", F, 30, "Standard", "SMA-0", "SMA-1", "SMA-2",
                            "Sub-standard", "Doubtful", "Loss"),
                    text("internal_rating", "Internal credit rating", F, 30),
                    area("internal_narration", "Internal rating narration", F, 1000),
                    text("external_rating", "External credit rating, if any", F, 150),
                    field("annual_report_as_on", "Latest annual report: as on", M, DATE)),
                    null, "SELECT irac, internal_rating, internal_narration, external_rating "
                            + "FROM eoi_finacle_data WHERE record_type = 'CUSTOMER' AND cust_id = ?",
                    List.of()),
            new Section("facilities", 3, "Credit facilities", "eoi_part3_facility", MANY, List.of(
                    text("account_no", "Account number", F, 30),
                    text("facility_type", "Type of credit facility", FM, 100, "Working Capital Loan", "Cash Credit",
                            "Demand Loan", "Term Loan", "Short Term Loan", "Foreign Currency Loan",
                            "Corporate Loan", "Line of Credit", "Channel Financing", "Letter of Credit",
                            "Bank Guarantee", "DPG", "LC Bills Discounting", "Project Finance"),
                    text("purpose", "Purpose of loan", M, 200),
                    field("facility_date", "Date of sanction", F, DATE),
                    field("sanctioned_amount", "Amount sanctioned (₹)", F, MONEY),
                    field("outstanding_amount", "Balance outstanding (₹)", F, MONEY),
                    area("repayment_terms", "Repayment terms", F, 500),
                    area("defaults_info", "Defaults in term commitments / lease rentals / others", M, 500)),
                    SECURITIES, "SELECT account_no, facility_type, facility_date, sanctioned_amount, "
                            + "outstanding_amount, repayment_terms FROM eoi_finacle_data "
                            + "WHERE record_type = 'FACILITY' AND cust_id = ? ORDER BY account_no",
                    List.of("account_no")),
            new Section("part3", 3, "Other special information", "eoi_part3", ONE, List.of(
                    area("special_info", "Court cases, statutory dues, major defaults, audit observations",
                            M, 2000)),
                    null, null, List.of()),
            new Section("derivatives", 4, "Derivative transactions (₹ crore)", "eoi_part4", FIXED, List.of(
                    text("specify_text", "If other, specify", M, 100),
                    field("notional_amount", "Notional amount", M, NUMBER),
                    field("weighted_avg_maturity", "Weighted avg. maturity", M, NUMBER),
                    field("positive_mtm", "Positive MTM", M, NUMBER),
                    field("npa_amount", "Classified NPA", M, NUMBER),
                    field("restructured_amount", "Restructured notional", M, NUMBER),
                    text("restructuring_reasons", "Reasons for restructuring", M, 500)),
                    null, null, List.of()),
            new Section("currencies", 5, "Un-hedged foreign currency exposure (₹ crore)", "eoi_part5", MANY, List.of(
                    text("currency", "Currency", M, 10, "USD", "EUR", "GBP", "JPY", "CHF", "AED"),
                    field("short_long", "Short term: long", M, NUMBER),
                    field("short_short", "Short term: short", M, NUMBER),
                    field("long_long", "Long term: long", M, NUMBER),
                    field("long_short", "Long term: short", M, NUMBER)),
                    null, null, List.of()),
            new Section("part6", 6, "Experience with the borrower", "eoi_part6", ONE, experience(),
                    null, null, List.of()));

    /** The RBI "Broad guidelines" points, grouped under the item whose grade they guide. */
    private static List<Field> experience() {
        List<Field> fields = new ArrayList<>();
        String funded = "I. Conduct of funded facilities";
        grade(fields, "g_funded", funded);
        point(fields, "od_times", "Over-drawings (no. of times)", funded, "Upto 4 times", "5 to 6 times", "Above 6 times");
        point(fields, "od_period", "Average period of adjustment", funded, "Within 1 month", "Within 2 months", "Beyond 2 months");
        point(fields, "od_extent", "Extent of overdrawings (% of limit)", funded, "Upto 10%", "10 to 20%", "Above 20%");
        String contingent = "II. Conduct of contingent facilities";
        grade(fields, "g_contingent", contingent);
        point(fields, "cg_defaults", "No. of defaults", contingent, "Upto 2 times", "3 to 4 times", "Above 4 times");
        point(fields, "cg_period", "Average period of adjustment", contingent, "Within 1 week", "Within 2 weeks", "Beyond 2 weeks");
        String derivatives = "Conduct of derivative transactions (guide only, not printed)";
        point(fields, "dv_overdue30", "Contracts with positive MTM overdue over 30 days", derivatives,
                "Below 25% of contracts", "25-50% of contracts", "Above 50% of contracts");
        point(fields, "dv_overdue90", "Overdue over 90 days, classified NPA and later regularised", derivatives,
                "Below 1% of contracts", "1-5% of contracts", "Above 5% of contracts");
        point(fields, "dv_restructured", "Contracts restructured in the period", derivatives,
                "Below 25% of contracts", "25-50% of contracts", "Above 50% of contracts");
        String covenants = "III. Compliance with financial covenants";
        grade(fields, "g_covenants", covenants);
        point(fields, "cov_stock", "Stock statement / financial data", covenants, "Timely", "Delay upto 15 days", "Delay over 15 days");
        point(fields, "cov_charge", "Creation of charge", covenants, "Prompt", "Delay upto 2 months", "Delay over 2 months");
        String systems = "IV. Company's internal systems and procedures";
        grade(fields, "g_systems", systems);
        for (String[] s : new String[][] {{"sys_inventory", "Inventory management"},
                {"sys_receivables", "Receivables management"}, {"sys_resources", "Resource allocation"},
                {"sys_information", "Control over information"}}) {
            point(fields, s[0], s[1], systems, "Adequate systems are in place",
                    "Adequate systems are in place but not adhered", "Adequate systems are not in place");
        }
        String management = "V. Quality of management";
        grade(fields, "g_management", management);
        String uncategorised = "Cannot be categorised in previous columns";
        point(fields, "mg_integrity", "Integrity", management, "Reliable", "Nothing adverse", uncategorised);
        point(fields, "mg_expertise", "Expertise / competence / commitments", management,
                "Professional and visionary", "Have necessary experience", uncategorised);
        point(fields, "mg_track", "Track record", management, "Timely", "Executions", uncategorised);
        grade(fields, "g_overall", "VI. Overall assessment");
        return List.copyOf(fields);
    }

    private static void grade(List<Field> fields, String name, String group) {
        fields.add(new Field(name, "Grade for the report", M, GRADE, 12, group, GRADES));
    }

    /** A guideline point is two columns: the choice, and the text when the choice is Other. */
    private static void point(List<Field> fields, String name, String label, String group, String good,
            String satisfactory, String belowPar) {
        fields.add(new Field(name, label, M, POINT, 12, group,
                options("GOOD", good, "SATISFACTORY", satisfactory, "BELOW_PAR", belowPar, "OTHER", "Value not listed")));
        fields.add(new Field(name + "_other", label + " (other)", M, TEXT, 100, group, Map.of()));
    }

    private static Field field(String name, String label, Src src, Type type) {
        return new Field(name, label, src, type, 20, "", Map.of());
    }

    private static Field area(String name, String label, Src src, int max) {
        return new Field(name, label, src, AREA, max, "", Map.of());
    }

    private static Field text(String name, String label, Src src, int max, String... suggestions) {
        Map<String, String> options = new LinkedHashMap<>();
        Arrays.stream(suggestions).forEach(s -> options.put(s, s));
        return new Field(name, label, src, TEXT, max, "", options);
    }

    private static Map<String, String> options(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    private Form() {
    }
}
