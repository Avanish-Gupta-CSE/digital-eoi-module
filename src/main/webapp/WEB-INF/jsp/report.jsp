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
            <p class="page-subtitle">Quarter <c:out value="${view.quarter}"/> &middot; <c:out value="${view.borrower.consortiumName}"/></p>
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
            Annex II for <c:out value="${view.quarter}"/> saved.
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
            </c:choose>
        </div>
    </c:if>

    <%@ include file="fragments/report-status.jspf" %>

    <c:if test="${view.status() == 'SUBMITTED' and not empty submittedBy}">
        <p class="page-subtitle">Submitted by <c:out value="${officerNames[submittedBy]}"/> on <c:out value="${fn:replace(submittedAt, ' ', ' at ')}"/>.</p>
    </c:if>

    <%@ include file="fragments/report-workflow.jspf" %>

    <%@ include file="fragments/report-part1-3.jspf" %>
    <%@ include file="fragments/report-part4-6.jspf" %>

</main>

<%@ include file="fragments/foot.jspf" %>
