package com.uco.eoi.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * A one-sheet .xlsx of the report blocks, written with the JDK alone (no new library). Cells are
 * inline text, so a value starting with "=" stays text and can never run as a formula.
 */
final class Xlsx {

    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
    private static final String MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String PKG = "http://schemas.openxmlformats.org/package/2006/relationships";
    private static final String TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.";

    /** Cell styles, by index in cellXfs below. */
    private static final int HEADING = 1;
    private static final int CELL = 2;

    static byte[] of(String status, String identity, List<Annex2.Block> blocks) {
        StringBuilder rows = new StringBuilder();
        if (!status.equals("APPROVED")) {
            row(rows, HEADING, List.of("", status.equals("CANCELLED") ? "CANCELLED" : "DRAFT - NOT APPROVED"));
        }
        row(rows, HEADING, List.of("", "UCO BANK - CONFIDENTIAL"));
        row(rows, HEADING, List.of("", "Annex II: Format for Credit Information Exchange"));
        row(rows, 0, List.of("", identity));
        for (Annex2.Block block : blocks) {
            row(rows, 0, List.of());
            if (!block.part().isEmpty()) {
                row(rows, HEADING, List.of("", block.part()));
            }
            if (!block.title().isEmpty()) {
                row(rows, HEADING, List.of("", block.title()));
            }
            if (!block.unit().isEmpty()) {
                row(rows, 0, List.of("", block.unit()));
            }
            block.rows().forEach(cells -> row(rows, CELL, cells));
        }
        String sheet = "<worksheet xmlns=\"" + MAIN + "\"><sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr>"
                + "<cols><col min=\"1\" max=\"1\" width=\"8\" customWidth=\"1\"/>"
                + "<col min=\"2\" max=\"2\" width=\"55\" customWidth=\"1\"/>"
                + "<col min=\"3\" max=\"3\" width=\"45\" customWidth=\"1\"/>"
                + "<col min=\"4\" max=\"12\" width=\"18\" customWidth=\"1\"/></cols>"
                + "<sheetData>" + rows + "</sheetData>"
                + "<pageSetup paperSize=\"9\" orientation=\"landscape\" fitToHeight=\"0\"/></worksheet>";
        String styles = "<styleSheet xmlns=\"" + MAIN + "\">"
                + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Arial\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Arial\"/></font></fonts>"
                + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill></fills>"
                + "<borders count=\"2\"><border/><border><left style=\"thin\"/><right style=\"thin\"/>"
                + "<top style=\"thin\"/><bottom style=\"thin\"/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf/></cellStyleXfs><cellXfs count=\"3\"><xf/>"
                + "<xf fontId=\"1\" applyFont=\"1\"/><xf borderId=\"1\" applyBorder=\"1\" applyAlignment=\"1\">"
                + "<alignment vertical=\"top\" wrapText=\"1\"/></xf></cellXfs></styleSheet>";
        return zip(Map.of(
                "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"" + TYPE + "sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"" + TYPE + "worksheet+xml\"/>"
                        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"" + TYPE + "styles+xml\"/></Types>",
                "_rels/.rels", "<Relationships xmlns=\"" + PKG + "\"><Relationship Id=\"rId1\" Type=\"" + REL
                        + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
                "xl/workbook.xml", "<workbook xmlns=\"" + MAIN + "\" xmlns:r=\"" + REL + "\"><sheets>"
                        + "<sheet name=\"Annex II\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
                "xl/_rels/workbook.xml.rels", "<Relationships xmlns=\"" + PKG + "\">"
                        + "<Relationship Id=\"rId1\" Type=\"" + REL + "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"" + REL + "/styles\" Target=\"styles.xml\"/></Relationships>",
                "xl/styles.xml", styles,
                "xl/worksheets/sheet1.xml", sheet));
    }

    private static void row(StringBuilder out, int style, List<String> cells) {
        out.append("<row>");
        for (String cell : cells) {
            out.append("<c t=\"inlineStr\" s=\"").append(style).append("\"><is><t xml:space=\"preserve\">")
                    .append(escape(cell)).append("</t></is></c>");
        }
        out.append("</row>");
    }

    /** Escapes markup and drops the control characters XML does not allow. */
    private static String escape(String text) {
        return text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static byte[] zip(Map<String, String> files) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (var file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write((XML + file.getValue()).getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    private Xlsx() {
    }
}
