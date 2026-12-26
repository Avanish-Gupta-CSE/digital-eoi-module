package com.uco.eoi.report;

import com.uco.eoi.auth.StaffPrincipal;
import com.uco.eoi.report.ReportService.Action;
import com.uco.eoi.report.ReportService.Report;
import com.uco.eoi.report.Store.Row;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

/** Reads the request, asks the service, names the view. */
@Controller
public class ReportController {

    private final ReportService reports;
    private final String currentQuarter;

    public ReportController(ReportService reports, @Value("${eoi.current-quarter:}") String currentQuarter) {
        this.reports = reports;
        this.currentQuarter = currentQuarter;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String quarter, Model model) {
        String current = currentQuarter.isBlank() ? ReportService.quarterOf(LocalDate.now()) : currentQuarter;
        String selected = quarter == null ? current : quarter;
        Set<String> quarters = new TreeSet<>(Comparator.comparing(ReportService::quarterEnd).reversed());
        quarters.addAll(reports.quarters());
        quarters.add(current);
        quarters.add(ReportService.quarterOf(ReportService.quarterEnd(current).minusMonths(3)));
        List<ReportService.Line> lines = reports.dashboard(selected);
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String status : List.of("NOT_STARTED", "DRAFT", "SUBMITTED", "RETURNED", "APPROVED")) {
            counts.put(status, lines.stream().filter(l -> l.status().equals(status)).count());
        }
        counts.put("OVERDUE", lines.stream().filter(ReportService.Line::overdue).count());
        model.addAttribute("quarter", selected);
        model.addAttribute("quarters", quarters);
        model.addAttribute("asOn", ReportService.quarterEnd(selected).format(Annex2.DMY));
        model.addAttribute("lines", lines);
        model.addAttribute("counts", counts);
        return "dashboard";
    }

    @PostMapping("/reports")
    public String create(@RequestParam String custId, @RequestParam String quarter,
            @RequestParam(defaultValue = "") String name, @SessionAttribute("staff") StaffPrincipal staff) {
        return "redirect:/reports/" + reports.create(custId, quarter, name, staff) + "/edit";
    }

    @GetMapping("/reports/{id}")
    public String view(@PathVariable long id, Model model) {
        Report report = reports.report(id);
        Map<String, List<Row>> data = reports.data(id);
        List<Annex2.Block> blocks = Annex2.of(data, report.savedParts());
        model.addAttribute("report", report);
        model.addAttribute("asOn", ReportService.quarterEnd(report.quarter()).format(Annex2.DMY));
        reports.returned(report).ifPresent(e -> model.addAttribute("returned", e));
        model.addAttribute("blocks", blocks);
        model.addAttribute("ungraded", blocks.getLast().rows().stream().filter(r -> r.getLast().isEmpty()).count());
        model.addAttribute("history", reports.history(id));
        return "report";
    }

    @GetMapping("/reports/{id}/annex2.xlsx")
    public ResponseEntity<byte[]> excel(@PathVariable long id, @SessionAttribute("staff") StaffPrincipal staff) {
        Report report = reports.report(id);
        reports.downloaded(id, staff);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"AnnexII_" + report.custId() + "_" + report.quarter() + ".xlsx\"")
                .body(Xlsx.of(report.status(), "Customer ID " + report.custId() + " · " + report.quarter()
                        + " · Position as on " + ReportService.quarterEnd(report.quarter()).format(Annex2.DMY),
                        Annex2.of(reports.data(id), report.savedParts())));
    }

    @GetMapping("/reports/{id}/edit")
    public String edit(@PathVariable long id, @RequestParam(defaultValue = "1") int part,
            @SessionAttribute("staff") StaffPrincipal staff, Model model) {
        Report report = reports.report(id);
        if (!report.isEditable() || !StaffPrincipal.MAKER.equals(staff.role())) {
            return "redirect:/reports/" + id;
        }
        return editPage(model, report, part, reports.data(id));
    }

    private String editPage(Model model, Report report, int part, Map<String, List<Row>> data) {
        int shown = Math.clamp(part, 1, Form.PARTS.size());
        model.addAttribute("report", report);
        reports.returned(report).ifPresent(e -> model.addAttribute("returned", e));
        model.addAttribute("name", data.get("part1").isEmpty() ? ""
                : data.get("part1").getFirst().v().getOrDefault("borrower_name", ""));
        model.addAttribute("part", shown);
        model.addAttribute("parts", Form.PARTS);
        model.addAttribute("sections", Form.SECTIONS.stream().filter(s -> s.part() == shown).toList());
        model.addAttribute("derivativeLines", Form.DERIVATIVES);
        model.addAttribute("data", data);
        model.addAttribute("blank", Row.blank());
        return "edit";
    }

    /** Saves one Part. On a wrong value the page comes back with what was typed. */
    @PostMapping("/reports/{id}/save")
    public String save(@PathVariable long id, @RequestParam int part, @RequestParam int version,
            @RequestParam(defaultValue = "") String next, @SessionAttribute("staff") StaffPrincipal staff,
            HttpServletRequest request, Model model, RedirectAttributes flash) {
        Map<String, List<Row>> posted = new LinkedHashMap<>();
        Form.SECTIONS.stream().filter(s -> s.part() == part)
                .forEach(s -> posted.put(s.key(), rows(request.getParameterMap(), s, s.key() + ".")));
        List<String> errors = reports.save(id, version, part, posted, staff);
        if (!errors.isEmpty()) {
            Map<String, List<Row>> data = reports.data(id);
            data.putAll(posted);
            model.addAttribute("errors", errors);
            Report now = reports.report(id);
            return editPage(model, new Report(id, now.borrowerId(), now.custId(), now.quarter(), now.status(),
                    version, now.savedParts(), now.submittedBy(), now.checkedBy()), part, data);
        }
        flash.addFlashAttribute("message", "Part " + part + " saved.");
        if (next.isEmpty()) {
            return "redirect:/reports/" + id + "/edit?part=" + part;
        }
        return part < Form.PARTS.size() ? "redirect:/reports/" + id + "/edit?part=" + (part + 1)
                : "redirect:/reports/" + id;
    }

    /** Field names look like "facilities.3.purpose" and "facilities.3.securities.n1.description". */
    private static List<Row> rows(Map<String, String[]> params, Form.Section s, String prefix) {
        Pattern name = Pattern.compile(Pattern.quote(prefix) + "(\\w+)\\..+");
        Set<String> indexes = new LinkedHashSet<>();
        params.keySet().forEach(key -> {
            Matcher m = name.matcher(key);
            if (m.matches()) {
                indexes.add(m.group(1));
            }
        });
        List<Row> rows = new ArrayList<>();
        for (String index : indexes) {
            String start = prefix + index + ".";
            Row row = new Row(value(params, start + "id"), new LinkedHashMap<>(), new ArrayList<>());
            s.fields().forEach(f -> row.v().put(f.name(), value(params, start + f.name())));
            if (s.kind() == Form.Kind.FIXED) {
                String line = value(params, start + "line_code");
                if (!Form.DERIVATIVES.containsKey(line)) {
                    continue;
                }
                row.v().put("line_code", line);
            }
            if (s.child() != null) {
                row.kids().addAll(rows(params, s.child(), start + s.child().key() + "."));
            }
            rows.add(row);
        }
        return rows;
    }

    private static String value(Map<String, String[]> params, String key) {
        String[] values = params.get(key);
        return values == null ? "" : values[0];
    }

    @PostMapping("/reports/{id}/fetch")
    public String fetch(@PathVariable long id, @RequestParam int version,
            @SessionAttribute("staff") StaffPrincipal staff, RedirectAttributes flash) {
        reports.fetch(id, version, staff);
        flash.addFlashAttribute("message", "Finacle values updated. What you typed is kept.");
        return "redirect:/reports/" + id + "/edit";
    }

    @PostMapping("/reports/{id}/action/{action}")
    public String act(@PathVariable long id, @PathVariable Action action, @RequestParam int version,
            @RequestParam(required = false) String remarks, @SessionAttribute("staff") StaffPrincipal staff,
            RedirectAttributes flash) {
        reports.act(id, action, version, remarks, staff);
        flash.addFlashAttribute("message", switch (action) {
            case SUBMIT -> "Report submitted for approval.";
            case APPROVE -> "Report approved.";
            case RETURN -> "Report returned to the maker for correction.";
            case REOPEN -> "Report re-opened for correction.";
            case CANCEL -> "Report cancelled.";
        });
        return "redirect:/reports/" + id;
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public String duplicate(HttpServletRequest request) {
        return refused(new IllegalStateException("This report was created just now by another request. "
                + "Open it from the dashboard."), request);
    }

    /** A broken rule is shown as a message on the page the officer came from. */
    @ExceptionHandler(IllegalStateException.class)
    public String refused(IllegalStateException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        Matcher report = Pattern.compile("/reports/(\\d+)").matcher(request.getRequestURI());
        return report.find() ? "redirect:/reports/" + report.group(1) : "redirect:/dashboard";
    }
}
