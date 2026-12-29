package com.uco.eoi.report;

import com.uco.eoi.common.Quarter;
import com.uco.eoi.report.ReportView.*;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * The Annex II entry screen: open the form, save it, fill it from the previous quarter,
 * and export the report as CSV.
 *
 * Thin controller: read the input, call the service or the repository, put the objects in
 * the model, return the view name. The required-field rule lives here because it is a
 * screen rule, and it says in plain words what the officer has to type.
 */
@Controller
public class ReportEditController {

    private static final List<String> REPORT_HEADERS = List.of(
            "Borrower Name", "Quarter", "Status", "Address", "Constitution",
            "Business Activity (Main)", "Group Affiliation", "Associate Concerns",
            "IRAC Classification", "Internal Rating", "Internal Rating Narration",
            "External Rating", "Annual Report Latest", "Annual Report As On",
            "Changes in Shareholding", "Special Information");

    private static final List<String> FACILITY_HEADERS = List.of(
            "Facility Type", "Purpose", "Facility Date", "Sanctioned Amount",
            "Balance Outstanding", "Repayment Terms", "Defaults / Term Commitments",
            "Security Offered");

    private final ReportService reportService;
    private final ReportWriteRepository writeRepository;
    private final ReportChildRepository childRepository;
    private final ReportProgress progress;

    public ReportEditController(ReportService reportService,
            ReportWriteRepository writeRepository,
            ReportChildRepository childRepository, ReportProgress progress) {
        this.reportService = reportService;
        this.writeRepository = writeRepository;
        this.childRepository = childRepository;
        this.progress = progress;
    }

    /** The entry screen of one report, with the values already in it. */
    @GetMapping("/reports/{id}/edit")
    public String edit(@PathVariable("id") long id, Model model) {
        ReportView view = reportService.report(id);
        if (view == null) {
            return "redirect:/dashboard?error=notfound";
        }
        model.addAttribute("view", view);
        model.addAttribute("form", writeRepository.loadForm(id));
        model.addAttribute("editChildren", childRepository.loadAll(id));
        addScreenFacts(id, view, model);
        return "report-edit";
    }

    /** Saves the entry. A blank required field brings the officer back to the form. */
    @PostMapping("/reports/{id}/edit")
    public String save(@PathVariable("id") long id,
            @ModelAttribute("form") ReportEditForm form,
            BindingResult binding, Model model) {
        ReportView view = reportService.report(id);
        if (view == null) {
            return "redirect:/dashboard?error=notfound";
        }
        rejectBlankFields(form, binding);
        if (binding.hasErrors()) {
            model.addAttribute("view", view);
            model.addAttribute("editChildren", childRepository.loadAll(id));
            addScreenFacts(id, view, model);
            return "report-edit";
        }
        writeRepository.updatePart1And2(id, form);
        return "redirect:/reports/" + id + "?saved=1";
    }

    /** Fills the report from the last approved quarter of the same borrower. */
    @PostMapping("/reports/{id}/prefill")
    public String prefill(@PathVariable("id") long id) {
        ReportView view = reportService.report(id);
        if (view == null) {
            return "redirect:/dashboard?error=notfound";
        }
        long borrowerId = writeRepository.findBorrowerId(id);
        long sourceId = writeRepository.findLatestApprovedReportId(borrowerId, view.quarter());
        if (sourceId == 0L) {
            return "redirect:/reports/" + id + "/edit?prefill=none";
        }
        writeRepository.prefillFromReport(id, sourceId);
        return "redirect:/reports/" + id + "/edit?prefilled=1";
    }

    /** The report as a CSV file, for the officer to keep or to send on. */
    @GetMapping("/reports/{id}/export.csv")
    public void export(@PathVariable("id") long id, HttpServletResponse response)
            throws IOException {
        ReportView view = reportService.report(id);
        if (view == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"annex-ii-report-" + id + ".csv\"");
        writeCsv(view, response.getWriter());
    }

    /** What the tabs, the progress bar and the pick lists of the entry screen need. */
    private void addScreenFacts(long id, ReportView view, Model model) {
        List<ReportProgress.Part> parts = progress.parts(id);
        model.addAttribute("parts", parts);
        model.addAttribute("percent", ReportProgress.percent(parts));
        model.addAttribute("quarterLabel", Quarter.of(view.quarter()).label());
        model.addAttribute("securityTypes", ReportExposureRepository.SECURITY_TYPES);
    }

    /** The three fields the bank asks for every time. The message says what to type. */
    private void rejectBlankFields(ReportEditForm form, BindingResult binding) {
        rejectIfBlank(binding, "address", form.getAddress(),
                "Address is required. Enter the address of the borrower.");
        rejectIfBlank(binding, "constitution", form.getConstitution(),
                "Constitution is required. Enter the constitution of the company, "
                        + "for example Private Limited Company.");
        rejectIfBlank(binding, "mainActivity", form.getMainActivity(),
                "Business activity is required. Enter the main business activity "
                        + "of the company.");
    }

    private void rejectIfBlank(BindingResult binding, String field, String value,
            String message) {
        if (value == null || value.isBlank()) {
            binding.rejectValue(field, "required", message);
        }
    }

    /**
     * The report on one sheet: the borrower and Part II first, the facilities below.
     *
     * The amounts are the same figures the screen shows, because both come from the one
     * money formatter.
     */
    private void writeCsv(ReportView view, PrintWriter out) {
        out.println(csvRow(REPORT_HEADERS.toArray(new String[0])));
        out.println(csvRow(view.borrower().name(), view.quarter(), view.status(),
                view.borrower().address(), view.borrower().constitution(),
                view.borrower().mainActivity(), view.borrower().groupAffiliation(),
                view.borrower().associateConcerns(), view.report().iracClassification(),
                view.report().internalRating(), view.report().internalRatingNarration(),
                view.report().externalRating(), view.report().annualReportLatest(),
                view.report().annualReportAsOn(), view.report().changesShareholding(),
                view.report().specialInformation()));
        out.println();
        out.println(csvRow(FACILITY_HEADERS.toArray(new String[0])));
        for (FacilityRow facility : view.facilities()) {
            out.println(csvRow(facility.type(), facility.purpose(),
                    facility.facilityDateText(), facility.sanctionedText(),
                    facility.outstandingText(), facility.repaymentTerms(), facility.defaults(),
                    String.join("; ", facility.securities())));
        }
        out.println();
        out.println(csvRow("Director / Partner", "Designation", "Net worth"));
        view.directors().forEach(d -> out.println(csvRow(d.name(), d.designation(), d.netWorthText())));
        out.println();
        out.println(csvRow("Allied activities", String.join("; ", view.alliedActivities())));
        out.println(csvRow("Other financing banks", String.join("; ", view.otherBanks())));
        out.println();
        out.println(csvRow("Sr", "Nature of derivative", "Notional", "Weighted maturity",
                "Positive MTM", "NPA amount", "Restructured notional", "Reasons"));
        view.derivatives().forEach(d -> out.println(csvRow(d.serialNo(), d.nature(), d.notionalText(),
                d.maturityText(), d.positiveMtmText(), d.npaText(), d.restructuredText(), d.reasons())));
        out.println();
        out.println(csvRow("Currency", "Short-term long", "Short-term short", "Short-term net",
                "Long-term long", "Long-term short", "Long-term net", "Overall net"));
        view.currencyPositions().forEach(c -> out.println(csvRow(c.currency(), text(c.shortLong()),
                text(c.shortShort()), text(c.shortNet()), text(c.longLong()), text(c.longShort()),
                text(c.longNet()), text(c.overallNet()))));
        out.println();
        out.println(csvRow("Part VI item", "Grade"));
        view.experience().forEach(e -> out.println(csvRow(e.itemCode(), e.grade())));
    }

    /** A net figure as plain digits; a leading minus is a number here, not a formula. */
    private static String text(java.math.BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    /** One line of the file. A cell with a comma, a quote or a line break is quoted. */
    private static String csvRow(String... cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(csvCell(cells[i]));
        }
        return line.toString();
    }

    private static String csvCell(String value) {
        String text = value == null ? "" : value;
        // A cell that starts like a formula is run by Excel when the maker opens the file.
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0
                && !text.matches("-\\d+(\\.\\d+)?")) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
