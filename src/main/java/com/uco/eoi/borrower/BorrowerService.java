package com.uco.eoi.borrower;

import com.uco.eoi.common.IndianMoney;
import com.uco.eoi.common.Quarter;
import com.uco.eoi.report.ReportProgress;
import com.uco.eoi.report.ReportWriteRepository;
import com.uco.eoi.report.WorkflowService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one place where the dashboard rule lives.
 *
 * The borrower threshold is a property (eoi.borrower-threshold-amount) because the
 * bank has not yet confirmed that the Rs 5 crore limit selects the population
 * (open question, board issue #5). When they answer, this file does not change.
 */
@Service
public class BorrowerService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final BorrowerRepository repository;
    private final BigDecimal threshold;

    private final ReportProgress progress;
    private final ReportWriteRepository writeRepository;
    private final WorkflowService workflowService;
    private final int dueDays;

    public BorrowerService(BorrowerRepository repository, ReportProgress progress,
                           ReportWriteRepository writeRepository, WorkflowService workflowService,
                           @Value("${eoi.borrower-threshold-amount}") BigDecimal threshold,
                           @Value("${eoi.due-days:30}") int dueDays) {
        this.repository = repository;
        this.progress = progress;
        this.writeRepository = writeRepository;
        this.workflowService = workflowService;
        this.threshold = threshold;
        this.dueDays = dueDays;
    }

    public DashboardView dashboard(String quarterCode, String solId) {
        List<BorrowerRow> rows = new ArrayList<>();
        Map<String, Integer> byStatus = new HashMap<>();
        for (Borrower borrower : repository.findByQuarter(quarterCode, solId)) {
            boolean below = borrower.sanctionedLimit().compareTo(threshold) < 0;
            // A limit of zero means no facility is typed yet, so the report stays on the list.
            if (below && borrower.sanctionedLimit().signum() > 0) {
                continue;
            }
            rows.add(toRow(borrower, below));
            byStatus.merge(borrower.status(), 1, Integer::sum);
        }
        Quarter quarter = Quarter.of(quarterCode);
        LocalDate due = quarter.end().plusDays(dueDays);
        return new DashboardView(quarterCode, quarter.label(), due.format(DATE),
                ChronoUnit.DAYS.between(LocalDate.now(), due), rows,
                repository.findNotStarted(quarterCode, solId), rows.size(),
                byStatus.getOrDefault("DUE", 0), byStatus.getOrDefault("DRAFT", 0),
                byStatus.getOrDefault("SUBMITTED", 0), byStatus.getOrDefault("APPROVED", 0),
                byStatus.getOrDefault("RETURNED", 0), byStatus.getOrDefault("OVERDUE", 0));
    }

    /** Adds a borrower of the maker's branch with this quarter's empty report. */
    @Transactional
    public long addBorrower(NewBorrower form, String quarter, String solId, String actorId) {
        for (String value : new String[] {form.name(), form.address(), form.constitution(),
                form.mainActivity(), form.consortiumName()}) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Fill every field marked *.");
            }
        }
        if (form.name().length() > 150 || form.address().length() > 500
                || form.constitution().length() > 50 || form.mainActivity().length() > 200
                || form.consortiumName().length() > 150) {
            throw new IllegalArgumentException("One of the fields is too long.");
        }
        if (repository.nameExists(solId, form.name().trim())) {
            throw new IllegalArgumentException("This borrower is already on your branch list.");
        }
        long borrowerId = repository.insertBorrower(form.name().trim(), form.address().trim(),
                form.constitution().trim(), form.mainActivity().trim(),
                form.consortiumName().trim(), solId);
        long reportId = repository.insertReport(borrowerId, quarter);
        workflowService.recordCreate(reportId, actorId);
        return reportId;
    }

    /** Starts the quarter for a borrower already known, copying the last approved figures. */
    @Transactional
    public long startReport(long borrowerId, String quarter, String solId, String actorId) {
        if (!repository.ownedBy(borrowerId, solId)) {
            throw new IllegalArgumentException("This borrower is not on your branch list.");
        }
        long reportId = repository.insertReport(borrowerId, quarter);
        long source = writeRepository.findLatestApprovedReportId(borrowerId, quarter);
        if (source != 0L) {
            writeRepository.prefillFromReport(reportId, source);
        }
        workflowService.recordCreate(reportId, actorId);
        return reportId;
    }

    private BorrowerRow toRow(Borrower borrower, boolean below) {
        return new BorrowerRow(
                borrower.reportId(),
                initialsOf(borrower.borrowerName()),
                borrower.borrowerName(),
                borrower.consortiumName(),
                IndianMoney.format(borrower.sanctionedLimit()),
                IndianMoney.format(borrower.outstanding()),
                borrower.status(),
                statusClass(borrower.status()),
                ReportProgress.percent(progress.parts(borrower.reportId())),
                below && borrower.sanctionedLimit().signum() > 0);
    }

    private String initialsOf(String name) {
        String[] words = name.trim().split("\\s+");
        String first = words[0].substring(0, 1);
        String second = words.length > 1 ? words[1].substring(0, 1) : "";
        return (first + second).toUpperCase();
    }

    private String statusClass(String status) {
        return switch (status) {
            case "SUBMITTED" -> "status-submitted";
            case "OVERDUE" -> "status-overdue";
            case "DRAFT" -> "status-draft";
            case "APPROVED" -> "status-approved";
            case "RETURNED" -> "status-returned";
            default -> "status-due";
        };
    }
}
