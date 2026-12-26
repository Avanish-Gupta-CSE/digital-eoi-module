package com.uco.eoi.report;

import com.uco.eoi.report.Form.Field;
import com.uco.eoi.report.Form.Kind;
import com.uco.eoi.report.Form.Section;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Reads, checks and writes the rows of any section of the {@link Form}. Table and column names
 * are concatenated into the SQL and come only from Form; every value is a bound parameter.
 * Every write also names the report, so one report's URL can never touch another's rows.
 */
@Repository
public class Store {

    /** One row of a section. Values are text, as a form sends them; "" id means not saved yet. */
    public record Row(String id, Map<String, String> v, List<Row> kids) {
        static Row blank() {
            return new Row("", new LinkedHashMap<>(), new ArrayList<>());
        }
    }

    /** One changed value, for the history. */
    record Change(String action, String field, String oldValue, String newValue) {
    }

    /** The Finacle row a stored row came from, so a corrected row is not fetched a second time. */
    static final String SOURCE = "fin_key";

    private final JdbcTemplate jdbc;

    public Store(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Row> rows(Section s, long reportId) {
        return rows(s, "report_id = ?", reportId);
    }

    private List<Row> rows(Section s, String where, Object... args) {
        String sql = "SELECT id, " + columns(s) + " FROM " + s.table() + " WHERE " + where + " ORDER BY id";
        List<Row> rows = jdbc.query(sql, (rs, _) -> read(rs, s, rs.getString("id")), args);
        if (s.child() != null) {
            rows.forEach(r -> r.kids().addAll(rows(s.child(), "report_id = ? AND facility_id = ?",
                    args[0], Long.valueOf(r.id()))));
        }
        return rows;
    }

    /** The Finacle rows of a section, as unsaved rows. */
    List<Row> finacle(Section s, Object... keys) {
        return jdbc.query(s.finSql(), (rs, _) -> read(rs, s, ""), keys);
    }

    private Row read(ResultSet rs, Section s, String id) throws SQLException {
        Row row = new Row(id, new LinkedHashMap<>(), new ArrayList<>());
        var meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            String column = meta.getColumnLabel(i).toLowerCase();
            Field f = s.fields().stream().filter(x -> x.name().equals(column)).findFirst().orElse(null);
            if (f == null && !column.equals("line_code") && !column.equals(SOURCE)) {
                continue;
            }
            String value = switch (f == null ? Form.Type.TEXT : f.type()) {
                case DATE -> Objects.toString(rs.getDate(i), "");
                case MONEY, NUMBER -> plain(rs.getBigDecimal(i));
                default -> Objects.toString(rs.getString(i), "");
            };
            row.v().put(column, value);
        }
        return row;
    }

    /** Cleans the values in place and returns what is wrong, in words the maker can act on. */
    List<String> check(Section s, List<Row> rows) {
        List<String> errors = new ArrayList<>();
        for (Row row : rows) {
            for (Field f : s.fields()) {
                String value = row.v().getOrDefault(f.name(), "").strip().replace("\r\n", "\n");
                if (f.type() == Form.Type.MONEY || f.type() == Form.Type.NUMBER) {
                    value = value.replace(",", "");
                }
                row.v().put(f.name(), value);
                String problem = value.isEmpty() ? null : problem(f, value);
                if (problem != null) {
                    errors.add(s.title() + ", " + f.fullLabel() + ": " + problem);
                }
            }
            if (s.child() != null) {
                errors.addAll(check(s.child(), row.kids()));
            }
        }
        return errors;
    }

    private static String problem(Field f, String value) {
        return switch (f.type()) {
            // a balance can be in credit; every other amount cannot be negative
            case MONEY, NUMBER -> amountProblem(f.name().equals("outstanding_amount") && value.startsWith("-")
                    ? value.substring(1) : value);
            case DATE -> {
                try {
                    int year = LocalDate.parse(value).getYear();
                    yield year >= 1900 && year <= 2099 ? null : "enter a valid date.";
                } catch (DateTimeParseException e) {
                    yield "enter a valid date.";
                }
            }
            case SELECT, GRADE, POINT -> f.options().containsKey(value) ? null : "choose one of the options.";
            // Oracle counts bytes
            default -> value.getBytes(StandardCharsets.UTF_8).length <= f.max() ? null
                    : "too long (at most " + f.max() + " characters; Hindi letters and ₹ count as three).";
        };
    }

    private static final Pattern AMOUNT = Pattern.compile("\\d{1,15}(\\.\\d{1,2})?");

    private static String amountProblem(String value) {
        return AMOUNT.matcher(value).matches() ? null : "enter a number (not negative, at most 2 decimals).";
    }

    /**
     * Makes the stored rows of a section equal to the given ones and notes every difference.
     * A row with an id must be one of this report's rows; a stored row that is not given is removed.
     */
    void save(Section s, long reportId, Long facilityId, List<Row> given, List<Row> stored, List<Change> changes) {
        Map<String, Row> remaining = new LinkedHashMap<>();
        stored.forEach(r -> remaining.put(r.id(), r));
        for (Row row : given) {
            boolean empty = s.fields().stream().allMatch(f -> row.v().getOrDefault(f.name(), "").isEmpty())
                    && row.kids().stream().allMatch(k -> k.v().values().stream().allMatch(String::isBlank));
            if (empty && s.kind() != Kind.ONE) {
                continue;
            }
            Row old = null;
            if (!row.id().isEmpty()) {
                old = remaining.remove(row.id());
                if (old == null) {
                    throw new IllegalStateException("This page is out of date. Reload it and try again.");
                }
            }
            long id = old == null ? insert(s, reportId, facilityId, row) : Long.parseLong(old.id());
            boolean changed = false;
            for (Field f : s.fields()) {
                String before = old == null ? "" : old.v().getOrDefault(f.name(), "");
                String after = row.v().getOrDefault(f.name(), "");
                if (!before.equals(after)) {
                    changed = true;
                    changes.add(new Change(old == null ? "ADDED" : "CHANGED",
                            label(s, row) + ": " + f.fullLabel(), before, after));
                }
            }
            if (changed && old != null) {
                update(s, reportId, id, row);
            }
            if (old != null && row.v().containsKey(SOURCE) && !row.v().get(SOURCE).equals(old.v().get(SOURCE))) {
                jdbc.update("UPDATE " + s.table() + " SET " + SOURCE + " = ? WHERE id = ? AND report_id = ?",
                        row.v().get(SOURCE), id, reportId);
            }
            if (s.child() != null) {
                save(s.child(), reportId, id, row.kids(), old == null ? List.of() : old.kids(), changes);
            }
        }
        for (Row gone : remaining.values()) {
            if (s.child() != null) {
                save(s.child(), reportId, Long.valueOf(gone.id()), List.of(), gone.kids(), changes);
            }
            jdbc.update("DELETE FROM " + s.table() + " WHERE id = ? AND report_id = ?",
                    Long.valueOf(gone.id()), reportId);
            changes.add(new Change("REMOVED", label(s, gone), s.fields().stream()
                    .map(f -> gone.v().getOrDefault(f.name(), "")).filter(v -> !v.isEmpty()).reduce((a, b) -> a + "; " + b).orElse(""), ""));
        }
    }

    private static String label(Section s, Row row) {
        String first = s.kind() == Kind.ONE ? ""
                : " " + row.v().getOrDefault(s.kind() == Kind.FIXED ? "line_code" : s.fields().getFirst().name(), "");
        return "Part " + s.part() + ", " + s.title() + first;
    }

    private long insert(Section s, long reportId, Long facilityId, Row row) {
        long id = nextId();
        List<String> columns = new ArrayList<>(List.of("id", "report_id"));
        List<Object> values = new ArrayList<>(List.of(id, reportId));
        if (facilityId != null) {
            columns.add("facility_id");
            values.add(facilityId);
        }
        if (s.kind() == Kind.FIXED) {
            columns.add("line_code");
            values.add(row.v().get("line_code"));
        }
        if (row.v().containsKey(SOURCE)) {
            columns.add(SOURCE);
            values.add(row.v().get(SOURCE));
        }
        for (Field f : s.fields()) {
            columns.add(f.name());
            values.add(bind(f, row.v().getOrDefault(f.name(), "")));
        }
        String marks = "?, ".repeat(columns.size() - 1) + "?";
        jdbc.update("INSERT INTO " + s.table() + " (" + String.join(", ", columns) + ") VALUES (" + marks + ")",
                values.toArray());
        return id;
    }

    private void update(Section s, long reportId, long id, Row row) {
        List<Object> values = new ArrayList<>();
        s.fields().forEach(f -> values.add(bind(f, row.v().getOrDefault(f.name(), ""))));
        values.add(id);
        values.add(reportId);
        String set = String.join(", ", s.fields().stream().map(f -> f.name() + " = ?").toList());
        jdbc.update("UPDATE " + s.table() + " SET " + set + " WHERE id = ? AND report_id = ?", values.toArray());
    }

    long nextId() {
        return jdbc.queryForObject("SELECT eoi_seq.NEXTVAL FROM DUAL", Long.class);
    }

    private static Object bind(Field f, String value) {
        if (value.isEmpty()) {
            return null;
        }
        return switch (f.type()) {
            case DATE -> Date.valueOf(value);
            case MONEY, NUMBER -> new BigDecimal(value);
            default -> value;
        };
    }

    private static String columns(Section s) {
        String names = String.join(", ", s.fields().stream().map(Field::name).toList());
        if (!s.match().isEmpty()) {
            names = SOURCE + ", " + names;
        }
        return s.kind() == Kind.FIXED ? "line_code, " + names : names;
    }

    private static String plain(BigDecimal number) {
        return number == null ? "" : number.stripTrailingZeros().toPlainString();
    }
}
