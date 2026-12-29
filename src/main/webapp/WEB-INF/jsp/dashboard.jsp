<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="fragments/head.jspf" %>
<%@ include file="fragments/nav.jspf" %>

<main class="app-main">
    <c:set var="isMaker" value="${sessionScope.staff.role() == 'MAKER'}"/>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <section class="hero">
        <div class="hero-text">
            <p class="hero-eyebrow">Quarterly exchange &middot; <c:out value="${view.quarterLabel}"/></p>
            <h1 class="hero-title">Welcome, <c:out value="${sessionScope.staff.name}"/></h1>
            <p class="hero-sub">
                <c:choose>
                    <c:when test="${view.total == 0}">No report has been started for your branch this quarter.</c:when>
                    <c:when test="${view.pendingCount() == 0}">Every report of your branch is approved. Well done.</c:when>
                    <c:otherwise><strong><c:out value="${view.pendingCount()}"/></strong> of <c:out value="${view.total}"/> reports are still to be approved.</c:otherwise>
                </c:choose>
            </p>
            <div class="hero-actions">
                <c:if test="${isMaker and isCurrentQuarter}">
                    <a class="btn-hero" href="${pageContext.request.contextPath}/borrowers/new">+ Add borrower</a>
                </c:if>
                <button type="button" id="print-button" class="btn-hero-ghost">Print</button>
            </div>
        </div>
        <div class="deadline <c:out value="${view.daysLeft < 0 ? 'is-late' : (view.daysLeft <= 14 ? 'is-near' : '')}"/>">
            <span class="deadline-number"><c:out value="${view.daysLeft < 0 ? -view.daysLeft : view.daysLeft}"/></span>
            <span class="deadline-label"><c:out value="${view.daysLeft < 0 ? 'days overdue' : 'days left'}"/></span>
            <span class="deadline-date">Due <c:out value="${view.dueDateText}"/></span>
        </div>
    </section>

    <c:if test="${view.overdueCount > 0 or view.returnedCount > 0}">
        <div class="attention" role="status">
            <strong>Needs attention:</strong>
            <c:if test="${view.overdueCount > 0}"><span><c:out value="${view.overdueCount}"/> overdue</span></c:if>
            <c:if test="${view.returnedCount > 0}"><span><c:out value="${view.returnedCount}"/> returned by the checker</span></c:if>
        </div>
    </c:if>

    <%@ include file="fragments/kpi.jspf" %>

    <c:if test="${isCurrentQuarter and not empty view.notStarted}">
        <section class="data-card">
            <div class="data-card-head"><h2 class="data-card-title">Not started this quarter</h2></div>
            <ul class="plain-list">
                <c:forEach items="${view.notStarted}" var="b">
                    <li>
                        <span><strong><c:out value="${b.name}"/></strong> <span class="borrower-sub"><c:out value="${b.consortiumName}"/></span></span>
                        <c:if test="${isMaker}">
                            <form method="post" action="${pageContext.request.contextPath}/borrowers/${b.borrowerId}/reports">
                                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                                <button type="submit" class="btn-print">Start <c:out value="${view.quarterLabel}"/></button>
                            </form>
                        </c:if>
                    </li>
                </c:forEach>
            </ul>
        </section>
    </c:if>

    <c:choose>
        <c:when test="${empty view.rows}">
            <div class="data-card">
                <div class="empty-state">
                    <h2 class="empty-title">No reports yet for <c:out value="${view.quarterLabel}"/></h2>
                    <p class="empty-text">A maker adds a borrower or starts the quarter for one already on the list.</p>
                </div>
            </div>
        </c:when>
        <c:otherwise>
            <section class="data-card">
                <div class="data-card-head">
                    <h2 class="data-card-title">Borrowers <span class="count-pill" id="visible-count"><c:out value="${view.total}"/></span></h2>
                    <div class="toolbar">
                        <div class="search-box">
                            <input type="search" id="borrower-search" placeholder="Search borrower or consortium" aria-label="Search borrower or consortium">
                        </div>
                        <div class="filter-chips" role="group" aria-label="Filter by status">
                            <button type="button" class="chip is-active" data-filter="ALL">All</button>
                            <button type="button" class="chip" data-filter="DUE">Due</button>
                            <button type="button" class="chip" data-filter="DRAFT">Draft</button>
                            <button type="button" class="chip" data-filter="SUBMITTED">Submitted</button>
                            <button type="button" class="chip" data-filter="RETURNED">Returned</button>
                            <button type="button" class="chip" data-filter="APPROVED">Approved</button>
                            <button type="button" class="chip" data-filter="OVERDUE">Overdue</button>
                        </div>
                    </div>
                </div>
                <div class="table-responsive">
                    <table class="eoi-table">
                        <thead>
                        <tr>
                            <th scope="col">Borrower</th>
                            <th scope="col" class="text-end">Sanctioned limit</th>
                            <th scope="col" class="text-end">Outstanding</th>
                            <th scope="col">Completeness</th>
                            <th scope="col" class="text-center">Status</th>
                            <th scope="col" class="text-end action-col">Action</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${view.rows}" var="row">
                            <tr data-row data-status="<c:out value='${row.status}'/>">
                                <td>
                                    <div class="borrower-cell">
                                        <span class="borrower-initials" aria-hidden="true"><c:out value="${row.initials}"/></span>
                                        <span>
                                            <a class="borrower-name" href="${pageContext.request.contextPath}/reports/${row.reportId}"><c:out value="${row.borrowerName}"/></a>
                                            <span class="borrower-sub"><c:out value="${row.consortiumName}"/><c:if test="${row.belowThreshold}"> &middot; below reporting threshold</c:if></span>
                                        </span>
                                    </div>
                                </td>
                                <td class="text-end amount"><c:out value="${row.sanctionedLimitText}"/></td>
                                <td class="text-end amount"><c:out value="${row.outstandingText}"/></td>
                                <td>
                                    <div class="meter-cell">
                                        <progress class="meter" max="100" value="<c:out value="${row.progress}"/>"><c:out value="${row.progress}"/>%</progress>
                                        <span><c:out value="${row.progress}"/>%</span>
                                    </div>
                                </td>
                                <td class="text-center">
                                    <span class="status-pill <c:out value='${row.statusClass}'/>"><span class="dot" aria-hidden="true"></span><c:out value="${row.status}"/></span>
                                </td>
                                <td class="text-end action-col"><a class="row-open-link" href="${pageContext.request.contextPath}/reports/${row.reportId}">Open</a></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </section>
        </c:otherwise>
    </c:choose>
</main>

<%@ include file="fragments/foot.jspf" %>
