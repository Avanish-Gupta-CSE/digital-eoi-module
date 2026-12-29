package com.uco.eoi.common;

import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A bank quarter written as Q3FY2627: the financial year runs from April to March. */
public record Quarter(int number, int startYear) {

    private static final Pattern CODE = Pattern.compile("^Q([1-4])FY(\\d{2})\\d{2}$");

    public static Quarter of(String code) {
        Matcher matcher = CODE.matcher(code == null ? "" : code);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Not a quarter code: " + code);
        }
        return new Quarter(Integer.parseInt(matcher.group(1)), 2000 + Integer.parseInt(matcher.group(2)));
    }

    /** The as-on date of the quarter: 30 June, 30 September, 31 December or 31 March. */
    public LocalDate end() {
        return switch (number) {
            case 1 -> LocalDate.of(startYear, 6, 30);
            case 2 -> LocalDate.of(startYear, 9, 30);
            case 3 -> LocalDate.of(startYear, 12, 31);
            default -> LocalDate.of(startYear + 1, 3, 31);
        };
    }

    /** For example "Q3 FY2026-27". */
    public String label() {
        return "Q" + number + " FY" + startYear + "-" + String.format("%02d", (startYear + 1) % 100);
    }
}
