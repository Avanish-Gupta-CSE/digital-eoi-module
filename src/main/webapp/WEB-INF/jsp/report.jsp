<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="fragments/head.jspf" %>
<%@ include file="fragments/nav.jspf" %>

<main class="app-main">

    <%-- Who is looking, and what the last events were. --%>
    <c:set var="isMaker" value="${sessionScope.staff.role() == 'MAKER'}"/>
    <c:set var="isChecker" value="${sessionScope.staff.role() == 'CHECKER'}"/>
    <c:set var="editableStatus" value="${view.status() == 'DRAFT' or view.status() == 'DUE' or view.status() == 'RETURNED' or view.status() == 'OVERDUE'}"/>
    <c:set var="submittedBy" value=""/>
    <c:forEach items="${history}" var="entry">
        <c:if test="${entry.action() == 'SUBMIT'}">
            <c:set var="submittedBy" value="${entry.actorId()}"/>
            <c:set var="submittedAt" value="${entry.createdAtText()}"/>
        </c:if>
        <c:set var="lastEntry" value="${entry}"/>
    </c:forEach>

    <div class="page-head">
        <div>
            <p class="page-eyebrow">Annex II report</p>
            <h1 class="page-title"><c:out value="${view.borrower.name}"/></h1>
            <p class="page-subtitle"><c:out value="${quarterLabel}"/> &middot; <c:out value="${view.borrower.consortiumName}"/></p>
        </div>
        <div class="page-actions">
            <c:if test="${isMaker and editableStatus}">
                <a class="btn btn-primary btn-bank-primary" href="/reports/${view.reportId()}/edit">Edit Annex II</a>
            </c:if>
            <a class="btn-print" href="/reports/${view.reportId()}/export.csv">Export CSV</a>
            <a class="btn-print" href="/dashboard">Back to dashboard</a>
            <button type="button" id="print-button" class="btn-print">Print</button>
        </div>
    </div>

    <c:if test="${param.saved == '1'}">
        <div class="alert alert-success alert-dismissible fade show" role="status" data-auto-fade>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            Annex II for <c:out value="${quarterLabel}"/> saved. Reference: EOI-<c:out value="${view.reportId()}"/>.
        </div>
    </c:if>

    <c:if test="${not empty param.error}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            <c:out value="${not empty errorMessage ? errorMessage : param.error}"/>
        </div>
    </c:if>

    <c:if test="${not empty param.workflow}">
        <div class="alert alert-success alert-dismissible fade show" role="status" data-auto-fade>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            <c:set var="actorName" value="${officerNames[lastEntry.actorId()]}"/>
            <c:choose>
                <c:when test="${param.workflow == 'submitted'}">Report submitted for checking.</c:when>
                <c:when test="${param.workflow == 'approved' and lastEntry.action() == 'APPROVE'}">Report approved by <c:out value="${actorName}"/> on <c:out value="${fn:replace(lastEntry.createdAtText(), ' ', ' at ')}"/>.</c:when>
                <c:when test="${param.workflow == 'returned' and lastEntry.action() == 'RETURN'}">Report returned to <c:out value="${officerNames[submittedBy]}"/>. Reason: <c:out value="${lastEntry.remarks()}"/></c:when>
                <c:when test="${param.workflow == 'reopened'}">Report re-opened for the maker.</c:when>
                <c:when test="${param.workflow == 'synced'}">Finacle data synced.</c:when>
                <c:when test="${param.workflow == 'dispatched'}">Dispatch recorded in the history.</c:when>
            </c:choose>
        </div>
    </c:if>

    <%@ include file="fragments/report-status.jspf" %>

    <c:if test="${view.status() == 'SUBMITTED' and not empty submittedBy}">
        <p class="page-subtitle">Submitted by <c:out value="${officerNames[submittedBy]}"/> on <c:out value="${fn:replace(submittedAt, ' ', ' at ')}"/>.</p>
    </c:if>

    <%-- Where this report stands. --%>
    <c:set var="step" value="${view.status() == 'SUBMITTED' ? 2 : (view.status() == 'APPROVED' ? 3 : 1)}"/>
    <c:forEach items="${history}" var="entry">
        <c:if test="${view.status() == 'APPROVED' and entry.action() == 'APPROVE'}"><c:set var="step" value="3"/></c:if>
        <c:if test="${view.status() == 'APPROVED' and entry.action() == 'DISPATCH'}"><c:set var="step" value="4"/></c:if>
    </c:forEach>
    <ol class="stepper" aria-label="Progress of this report">
        <li class="<c:out value="${step > 1 ? 'is-done' : 'is-current'}"/>"><span>1</span>Prepare</li>
        <li class="<c:out value="${step > 2 ? 'is-done' : (step == 2 ? 'is-current' : '')}"/>"><span>2</span>Check</li>
        <li class="<c:out value="${step > 3 ? 'is-done' : (step == 3 ? 'is-current' : '')}"/>"><span>3</span>Approved</li>
        <li class="<c:out value="${step == 4 ? 'is-done' : ''}"/>"><span>4</span>Sent to lenders</li>
    </ol>

    <section class="data-card entry-card">
        <div class="meter-cell meter-wide">
            <strong>Annex II completeness</strong>
            <progress class="meter" max="100" value="<c:out value="${percent}"/>"><c:out value="${percent}"/>%</progress>
            <span><c:out value="${percent}"/>%</span>
        </div>
        <ul class="part-chips">
            <c:forEach items="${parts}" var="part">
                <li class="<c:out value="${part.complete() ? 'is-done' : (part.optional() ? 'is-optional' : 'is-todo')}"/>">
                    <a href="#view-${part.key()}">Part <c:out value="${part.roman()}"/></a>
                </li>
            </c:forEach>
        </ul>
    </section>

    <%@ include file="fragments/report-workflow.jspf" %>

    <c:if test="${view.status() == 'APPROVED' and isChecker}">
        <section class="data-card">
            <div class="data-card-head"><h2 class="data-card-title">Record dispatch to a lender</h2></div>
            <form class="entry-card row g-3 align-items-end" method="post" action="${pageContext.request.contextPath}/reports/${view.reportId()}/dispatch">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                <div class="col-md-6">
                    <label class="form-label" for="lender">Lender *</label>
                    <input class="form-control" id="lender" name="lender" maxlength="150" list="lender-list" required>
                    <datalist id="lender-list">
                        <c:forEach items="${view.otherBanks()}" var="bank"><option value="<c:out value='${bank}'/>"></option></c:forEach>
                    </datalist>
                </div>
                <div class="col-md-3">
                    <label class="form-label" for="mode">Sent by *</label>
                    <select class="form-select" id="mode" name="mode">
                        <c:forEach items="${dispatchModes}" var="mode"><option><c:out value="${mode}"/></option></c:forEach>
                    </select>
                </div>
                <div class="col-md-3"><button type="submit" class="btn-bank-primary w-100">Record</button></div>
            </form>
        </section>
    </c:if>

    <%@ include file="fragments/report-part1-3.jspf" %>
    <%@ include file="fragments/report-part4-6.jspf" %>

</main>

<%@ include file="fragments/foot.jspf" %>
