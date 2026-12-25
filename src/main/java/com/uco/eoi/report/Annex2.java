package com.uco.eoi.report;

import com.uco.eoi.common.IndianMoney;
import com.uco.eoi.report.Store.Row;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The report in the layout of RBI Annex II: same Parts, order, numbering and wording. The screen,
 * the print (PDF) and the Excel file are all drawn from these blocks, so they cannot differ.
 */
public final class Annex2 {

    /** A table of the form. part is empty for a further table of the same Part. */
    public record Block(String part, String title, String unit, List<List<String>> rows) {
    }

    private static final String CRORE = "(Rs. in crore)";
    static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public static List<Block> of(Map<String, List<Row>> data, String savedParts) {
        List<Block> blocks = new ArrayList<>();
        part1(blocks, data);
        part2(blocks, data);
        part3(blocks, data);
        part4(blocks, data);
        part5(blocks, data, savedParts.contains("5"));
        part6(blocks, data);
        return blocks;
    }

    private static void part1(List<Block> blocks, Map<String, List<Row>> data) {
        Map<String, String> bio = first(data, "part1");
        List<Row> directors = data.get("directors");
        blocks.add(new Block("Part - I", "Bio Data of the Company", "", List.of(
                row("I.", "Borrowing party's name and address", lines(val(bio, "borrower_name"), val(bio, "address"))),
                row("II.", "Constitution", val(bio, "constitution")),
                row("III.", "Names of Directors / Partners", numbered(directors, d -> join(", ",
                        val(d, "person_name"), val(d, "designation")))),
                row("IV.", "Business activity", ""),
                row("", "* Main", val(bio, "business_main")),
                row("", "* Allied", numbered(data.get("allied"), a -> val(a, "activity"))),
                row("V.", "Names of other financing Banks", numbered(data.get("banks"), b -> val(b, "bank_name"))),
                row("VI.", "Net worth of Directors / Partners", numbered(directors, d -> join(": ",
                        val(d, "person_name"), rupees(val(d, "net_worth"))))),
                row("VII.", "Group affiliation, if any", val(bio, "group_affiliation")),
                row("VIII.", "Date on associate concerns, if banking with the same bank", val(bio, "associate_concerns")),
                row("IX.", "Changes in shareholding and management from the previous report, if any",
                        val(bio, "changes_shareholding")))));
    }

    private static void part2(List<Block> blocks, Map<String, List<Row>> data) {
        Map<String, String> quality = first(data, "part2");
        blocks.add(new Block("Part - II", "Major credit quality indicators", "", List.of(
                row("I.", "IRAC Classification", val(quality, "irac")),
                row("II.", "Internal Credit rating with narration",
                        lines(val(quality, "internal_rating"), val(quality, "internal_narration"))),
                row("III.", "External Credit rating, if any", val(quality, "external_rating")),
                row("IV.", "Latest available Annual Report of the borrower",
                        val(quality, "annual_report_as_on").isEmpty() ? ""
                                : "As on " + date(val(quality, "annual_report_as_on"))))));
    }

    private static void part3(List<Block> blocks, Map<String, List<Row>> data) {
        List<Row> facilities = new ArrayList<>(data.get("facilities"));
        if (facilities.isEmpty()) {
            facilities.add(Row.blank());
        }
        for (int i = 0; i < facilities.size(); i++) {
            Row f = facilities.get(i);
            List<List<String>> rows = new ArrayList<>(List.of(
                    row("I.", "Type of credit facilities", val(f.v(), "facility_type")),
                    row("II.", "Purpose of loan", val(f.v(), "purpose")),
                    row("III.", "Date of loan facilities (including temporary facilities)", date(val(f.v(), "facility_date"))),
                    row("IV.", "Amount sanctioned (facility wise)", crore(val(f.v(), "sanctioned_amount"))),
                    row("V.", "Balance outstanding (facility wise)", crore(val(f.v(), "outstanding_amount"))),
                    row("VI.", "Repayment terms", val(f.v(), "repayment_terms")),
                    row("VII.", "Security offered", "")));
            Form.SECURITY_TYPES.forEach((code, label) -> rows.add(row("", "* " + label, f.kids().stream()
                    .filter(s -> code.equals(s.v().get("security_type")))
                    .map(s -> val(s.v(), "description"))
                    .collect(Collectors.joining("\n")))));
            rows.add(row("VIII.", "Defaults in term commitments / lease rentals / others", val(f.v(), "defaults_info")));
            if (i == facilities.size() - 1) {
                rows.add(row("IX.", "Any other special information like court cases, statutory dues, major defaults, "
                        + "adverse internal / external audit observations", val(first(data, "part3"), "special_info")));
            }
            String title = facilities.size() == 1 ? "" : "Facility " + (i + 1) + " of " + facilities.size();
            blocks.add(i == 0
                    ? new Block("Part - III", join(": ", "Exposure Details other than Derivatives", title), CRORE, rows)
                    : new Block("", title, CRORE, rows));
        }
    }

    private static final List<String> DERIVATIVE_COLUMNS = List.of("notional_amount", "weighted_avg_maturity",
            "positive_mtm", "npa_amount", "restructured_amount", "restructuring_reasons");

    private static void part4(List<Block> blocks, Map<String, List<Row>> data) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(row("Sr. No.", "Nature of the derivatives Transactions", "Notional Amount of contracts",
                "Weighted average maturity of contracts", "Amount of positive MTM for the bank (Not due for settlement)",
                "Amount of contracts classified as NPA",
                "Notional Amount of outstanding contracts which have been restructured",
                "Major reasons for restructuring (in brief)"));
        rows.add(row("A.", "Plain Vanilla Contracts", "", "", "", "", "", ""));
        Form.DERIVATIVES.forEach((code, label) -> {
            if (code.equals("B1")) {
                rows.add(row("B.", "Complex derivatives including various types of option combinations designed as "
                        + "cost reduction/zero cost structures", "", "", "", "", "", ""));
            }
            Map<String, String> v = data.get("derivatives").stream().map(Row::v)
                    .filter(x -> code.equals(x.get("line_code"))).findFirst().orElse(Map.of());
            List<String> cells = new ArrayList<>(List.of(code.substring(1) + ".",
                    join(": ", label, val(v, "specify_text"))));
            DERIVATIVE_COLUMNS.forEach(column -> cells.add(column.endsWith("reasons") ? val(v, column) : decimals(val(v, column))));
            rows.add(cells);
        });
        blocks.add(new Block("Part - IV", "Exposure Details - Derivatives Transactions", CRORE, rows));
    }

    /** One column per currency. III is printed by RBI as (I - II): short term net less long term net. */
    private static void part5(List<Block> blocks, Map<String, List<Row>> data, boolean confirmed) {
        List<Row> currencies = data.get("currencies");
        List<List<String>> rows = new ArrayList<>();
        String[][] labels = {{"", "Currency"}, {"I", "Short term exposures (less than one year)"},
                {"(a)", "Long positions"}, {"(b)", "Short positions"}, {"(c)", "Net short-term exposure (a-b)"},
                {"II", "Long term exposures (one year and beyond)"}, {"(a)", "Long positions"},
                {"(b)", "Short positions"}, {"(c)", "Net long-term exposure (a-b)"},
                {"III", "Overall Net Position (I - II) for each currency"}};
        for (String[] label : labels) {
            rows.add(new ArrayList<>(Arrays.asList(label)));
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Row c : currencies) {
            BigDecimal shortNet = number(c, "short_long").subtract(number(c, "short_short"));
            BigDecimal longNet = number(c, "long_long").subtract(number(c, "long_short"));
            BigDecimal overall = shortNet.subtract(longNet);
            total = total.add(overall);
            List<String> column = List.of(val(c.v(), "currency"), "", decimals(val(c.v(), "short_long")),
                    decimals(val(c.v(), "short_short")), two(shortNet), "", decimals(val(c.v(), "long_long")),
                    decimals(val(c.v(), "long_short")), two(longNet), two(overall));
            for (int i = 0; i < rows.size(); i++) {
                rows.get(i).add(column.get(i));
            }
        }
        if (currencies.isEmpty()) {
            rows.forEach(r -> r.add(""));
        }
        String across = currencies.isEmpty() ? (confirmed ? "Nil" : "") : two(total);
        List<String> last = new ArrayList<>(List.of("IV", "Overall Net Position across all currencies", across));
        while (last.size() < rows.getFirst().size()) {
            last.add("");
        }
        rows.add(last);
        blocks.add(new Block("Part - V",
                "Un-hedged foreign currency exposures of the borrower with currency-wise details", CRORE, rows));
    }

    private static void part6(List<Block> blocks, Map<String, List<Row>> data) {
        Map<String, String> v = first(data, "part6");
        Function<String, String> grade = column -> Form.GRADES.getOrDefault(val(v, column), "");
        blocks.add(new Block("Part - VI", "Experience with the borrower",
                "(The above to be rated as good, satisfactory or below par only)", List.of(
                row("I.", "Conduct of funded facilities (based on cash management / tendency to overdraw)", grade.apply("g_funded")),
                row("II.", "Conduct of contingent facilities (based on payment history)", grade.apply("g_contingent")),
                row("III.", "Compliance with financial covenants", grade.apply("g_covenants")),
                row("IV.", "Company's internal systems and procedures", grade.apply("g_systems")),
                row("V.", "Quality of management", grade.apply("g_management")),
                row("VI.", "Overall Assessment", grade.apply("g_overall")))));
    }

    private static Map<String, String> first(Map<String, List<Row>> data, String key) {
        return data.get(key).isEmpty() ? Map.of() : data.get(key).getFirst().v();
    }

    private static List<String> row(String... cells) {
        return List.of(cells);
    }

    private static String val(Map<String, String> v, String name) {
        return v.getOrDefault(name, "");
    }

    private static String val(Row row, String name) {
        return val(row.v(), name);
    }

    private static String join(String with, String... parts) {
        return Arrays.stream(parts).filter(p -> !p.isEmpty()).collect(Collectors.joining(with));
    }

    private static String lines(String... parts) {
        return join("\n", parts);
    }

    private static String numbered(List<Row> rows, Function<Row, String> text) {
        List<String> lines = new ArrayList<>();
        rows.forEach(r -> lines.add((lines.size() + 1) + ". " + text.apply(r)));
        return String.join("\n", lines);
    }

    private static BigDecimal number(Row row, String name) {
        String value = val(row, name);
        return value.isEmpty() ? BigDecimal.ZERO : new BigDecimal(value);
    }

    private static String crore(String rupees) {
        return rupees.isEmpty() ? "" : two(new BigDecimal(rupees).movePointLeft(7));
    }

    private static String decimals(String number) {
        return number.isEmpty() ? "" : two(new BigDecimal(number));
    }

    private static String two(BigDecimal number) {
        return number.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String rupees(String amount) {
        return amount.isEmpty() ? "" : IndianMoney.format(new BigDecimal(amount));
    }

    private static String date(String iso) {
        return iso.isEmpty() ? "" : DMY.format(LocalDate.parse(iso));
    }

    private Annex2() {
    }
}
