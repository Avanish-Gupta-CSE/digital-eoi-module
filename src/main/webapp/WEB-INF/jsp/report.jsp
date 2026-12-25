<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="base" value="${pageContext.request.contextPath}/reports/${report.id}"/>
<c:set var="maker" value="${sessionScope.staff.role == 'MAKER'}"/>
<t:page title="Annex II">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3 d-print-none">
        <p class="sub m-0">Customer ID <c:out value="${report.custId}"/> · <c:out value="${report.quarter}"/> · <t:status value="${report.status}"/></p>
        <div class="d-flex gap-2">
            <c:if test="${maker && report.isEditable()}"><a class="btn btn-outline-primary" href="${base}/edit">Edit Report</a></c:if>
            <a class="btn btn-outline-primary" href="${base}/annex2.xlsx">Download Excel</a>
            <button type="button" class="btn btn-outline-primary" data-print>Print / Save as PDF</button>
        </div>
    </div>

    <c:if test="${not empty returned}"><div class="alert alert-warning d-print-none"><strong>Returned by <c:out value="${returned.who}"/> on <c:out value="${returned.at}"/>:</strong> <c:out value="${returned.remarks}"/></div></c:if>

    <c:if test="${(maker && report.isEditable()) || (!maker && (report.status == 'SUBMITTED' || report.status == 'APPROVED'))}">
        <form method="post" class="card panel d-print-none">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
            <input type="hidden" name="version" value="<c:out value='${report.version}'/>">
            <%-- Enter in a text box presses the first button of a form: this one, which does nothing. --%>
            <button type="submit" disabled hidden></button>
            <c:choose>
                <c:when test="${maker}">
                    <c:if test="${ungraded > 0}"><p class="alert alert-warning">Part VI: <c:out value="${ungraded}"/> item(s) have no grade yet. All six are required to submit.</p></c:if>
                    <div class="d-flex justify-content-between align-items-center gap-3">
                        <span>Verify the report below, then submit it for approval.</span>
                        <button class="btn btn-primary" formaction="${base}/action/SUBMIT" data-confirm="Submit this report for approval? It cannot be edited unless it is returned." <c:out value="${fn:length(report.savedParts) < 6 || ungraded > 0 ? 'disabled' : ''}"/>>Submit for Approval</button>
                    </div>
                    <c:if test="${fn:length(report.savedParts) < 6}"><small class="text-secondary">Save all six Parts to enable submission.</small></c:if>
                    <c:if test="${report.status == 'DRAFT'}">
                        <div class="d-flex flex-wrap gap-2 mt-3">
                            <input class="form-control flex-grow-1 w-auto" name="remarks" maxlength="500" placeholder="Created by mistake? Give the reason" aria-label="Reason for cancelling">
                            <button class="btn btn-outline-danger" formaction="${base}/action/CANCEL" data-confirm="Cancel this report? It leaves the dashboard; creating it again brings it back.">Cancel Report</button>
                        </div>
                    </c:if>
                </c:when>
                <c:otherwise>
                    <label class="form-label" for="remarks">Remarks (mandatory to return or re-open)</label>
                    <div class="d-flex flex-wrap gap-2">
                        <input class="form-control flex-grow-1 w-auto" id="remarks" name="remarks" maxlength="500">
                        <c:if test="${report.status == 'SUBMITTED'}">
                            <button class="btn btn-outline-danger" formaction="${base}/action/RETURN">Return for Correction</button>
                            <button class="btn btn-success" formaction="${base}/action/APPROVE" data-confirm="Approve this report? It will be locked.">Approve</button>
                        </c:if>
                        <c:if test="${report.status == 'APPROVED'}">
                            <button class="btn btn-outline-danger" formaction="${base}/action/REOPEN">Re-open for Correction</button>
                        </c:if>
                    </div>
                </c:otherwise>
            </c:choose>
        </form>
    </c:if>

    <article class="sheet">
        <header class="letterhead">
            <img src="${pageContext.request.contextPath}/assets/images/uco_bank_logo.png" alt="UCO Bank">
            <div><strong>CONFIDENTIAL</strong>
                <span>Customer ID <c:out value="${report.custId}"/> · <c:out value="${report.quarter}"/> · Position as on <c:out value="${asOn}"/></span></div>
        </header>
        <c:if test="${report.status != 'APPROVED'}"><p class="draft"><c:out value="${report.status == 'CANCELLED' ? 'CANCELLED' : 'DRAFT - NOT APPROVED'}"/></p></c:if>
        <p class="annex">Annex II</p>
        <h1>Format for Credit Information Exchange</h1>
        <c:forEach items="${blocks}" var="b">
            <c:if test="${not empty b.part}"><h2><c:out value="${b.part}"/></h2></c:if>
            <c:if test="${not empty b.title}"><h3><c:out value="${b.title}"/></h3></c:if>
            <c:if test="${not empty b.unit}"><p class="unit"><c:out value="${b.unit}"/></p></c:if>
            <table class="<c:out value="${fn:length(b.rows[0]) > 3 ? 'grid' : 'pairs'}"/>">
                <c:forEach items="${b.rows}" var="row">
                    <tr><c:forEach items="${row}" var="cell"><td><c:out value="${cell}"/></td></c:forEach></tr>
                </c:forEach>
            </table>
        </c:forEach>
        <c:if test="${report.status == 'APPROVED'}">
            <div class="signoff">
                <span>Prepared by (Maker)<strong>Employee No. <c:out value="${report.submittedBy}"/></strong></span>
                <span>Approved by (Checker)<strong>Employee No. <c:out value="${report.checkedBy}"/></strong></span>
            </div>
        </c:if>
    </article>

    <details class="card panel d-print-none mt-4">
        <summary>Audit Trail (<c:out value="${fn:length(history)}"/>)</summary>
        <div class="table-responsive">
            <table class="table table-sm mt-3">
                <tr><th>Date and Time</th><th>Employee No.</th><th>Activity</th><th>Field</th><th>Previous Value</th><th>Revised Value / Remarks</th></tr>
                <c:forEach items="${history}" var="e">
                    <tr>
                        <td class="text-nowrap"><c:out value="${e.at}"/></td>
                        <td><c:out value="${e.who}"/> <small class="text-secondary"><c:out value="${e.role}"/></small></td>
                        <td><c:out value="${e.action}"/></td>
                        <td><c:out value="${e.field}"/></td>
                        <td><c:out value="${e.oldValue}"/></td>
                        <td><c:out value="${e.newValue}"/><c:out value="${e.remarks}"/></td>
                    </tr>
                </c:forEach>
            </table>
        </div>
    </details>
</t:page>
