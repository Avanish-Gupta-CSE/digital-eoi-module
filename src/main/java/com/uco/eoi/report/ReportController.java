package com.uco.eoi.report;

import com.uco.eoi.auth.HrmsLookupService;
import com.uco.eoi.auth.StaffPrincipal;
import com.uco.eoi.common.Quarter;
import org.springframework.beans.factory.annotation.Value;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Thin controller: read the id, call the service, hand the view an object, return a view
 * name. No business rules and no formatting live here.
 */
@Controller
public class ReportController {

    private final ReportService reportService;
    private final WorkflowService workflowService;

    private final HrmsLookupService hrms;
    private final ReportProgress progress;
    private final boolean finacleEnabled;

    public ReportController(ReportService reportService, WorkflowService workflowService,
            HrmsLookupService hrms, ReportProgress progress,
            @Value("${eoi.finacle-enabled:false}") boolean finacleEnabled) {
        this.reportService = reportService;
        this.workflowService = workflowService;
        this.hrms = hrms;
        this.progress = progress;
        this.finacleEnabled = finacleEnabled;
    }

    @GetMapping("/reports/{id}")
    public String report(@PathVariable("id") long id, Model model) {
        ReportView view = reportService.report(id);
        if (view == null) {
            return "redirect:/dashboard?error=notfound";
        }
        model.addAttribute("view", view);
        List<WorkflowService.AuditEntry> history = workflowService.history(id);
        model.addAttribute("history", history);
        model.addAttribute("officerNames", namesOf(history));
        List<ReportProgress.Part> parts = progress.parts(id);
        model.addAttribute("parts", parts);
        model.addAttribute("percent", ReportProgress.percent(parts));
        model.addAttribute("quarterLabel", Quarter.of(view.quarter()).label());
        model.addAttribute("finacleEnabled", finacleEnabled);
        model.addAttribute("dispatchModes", WorkflowService.DISPATCH_MODES);
        return "report";
    }

    /** Employee number to name, for the history. A number HRMS does not know stays a number. */
    private Map<String, String> namesOf(List<WorkflowService.AuditEntry> history) {
        Map<String, String> names = new HashMap<>();
        for (WorkflowService.AuditEntry entry : history) {
            names.computeIfAbsent(entry.actorId(), empNo -> {
                StaffPrincipal officer = hrms.findByEmployeeNumber(empNo);
                return officer == null ? empNo : officer.name();
            });
        }
        return names;
    }
}
