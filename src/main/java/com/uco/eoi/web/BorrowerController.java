package com.uco.eoi.web;

import com.uco.eoi.auth.StaffPrincipal;
import com.uco.eoi.borrower.BorrowerService;
import com.uco.eoi.borrower.NewBorrower;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** A maker adds a borrower, or starts this quarter's report for one already on the list. */
@Controller
public class BorrowerController {

    private static final String MAKER_ONLY = "Only a maker can add a borrower or start a report.";

    private final BorrowerService borrowerService;
    private final String quarter;

    public BorrowerController(BorrowerService borrowerService,
            @Value("${eoi.current-quarter}") String quarter) {
        this.borrowerService = borrowerService;
        this.quarter = quarter;
    }

    @GetMapping("/borrowers/new")
    public String form(@SessionAttribute(name = "staff", required = false) StaffPrincipal staff) {
        return isMaker(staff) ? "borrower-new" : "redirect:/dashboard";
    }

    @PostMapping("/borrowers")
    public String add(@ModelAttribute NewBorrower borrower,
            @SessionAttribute(name = "staff", required = false) StaffPrincipal staff,
            RedirectAttributes attributes) {
        if (!isMaker(staff)) {
            attributes.addFlashAttribute("errorMessage", MAKER_ONLY);
            return "redirect:/dashboard?error=notallowed";
        }
        try {
            long reportId = borrowerService.addBorrower(borrower, quarter, staff.solId(), staff.empNo());
            return "redirect:/reports/" + reportId + "/edit?created=1";
        } catch (IllegalArgumentException e) {
            attributes.addFlashAttribute("errorMessage", e.getMessage());
            attributes.addFlashAttribute("borrower", borrower);
            return "redirect:/borrowers/new?error=1";
        }
    }

    @PostMapping("/borrowers/{id}/reports")
    public String start(@PathVariable("id") long id,
            @SessionAttribute(name = "staff", required = false) StaffPrincipal staff,
            RedirectAttributes attributes) {
        if (!isMaker(staff)) {
            attributes.addFlashAttribute("errorMessage", MAKER_ONLY);
            return "redirect:/dashboard?error=notallowed";
        }
        try {
            long reportId = borrowerService.startReport(id, quarter, staff.solId(), staff.empNo());
            return "redirect:/reports/" + reportId + "/edit?created=1";
        } catch (DataIntegrityViolationException e) {
            attributes.addFlashAttribute("errorMessage", "This borrower or this quarter's report already exists.");
            return "redirect:/dashboard?error=notallowed";
        } catch (IllegalArgumentException e) {
            attributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/dashboard?error=notallowed";
        }
    }

    private boolean isMaker(StaffPrincipal staff) {
        return staff != null && StaffPrincipal.MAKER.equals(staff.role());
    }
}
