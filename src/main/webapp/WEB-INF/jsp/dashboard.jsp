<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Dashboard">
    <div class="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
        <div>
            <h1>Exchange of Information</h1>
            <p class="sub">Quarter <c:out value="${quarter}"/> · Position as on <c:out value="${asOn}"/></p>
        </div>
        <form method="get" action="${root}/dashboard">
            <select class="form-select" name="quarter" aria-label="Quarter" data-submit>
                <c:forEach items="${quarters}" var="q"><option <c:out value="${q == quarter ? 'selected' : ''}"/>><c:out value="${q}"/></option></c:forEach>
            </select>
        </form>
    </div>

    <div class="tiles">
        <button type="button" class="tile on" data-filter="">All Borrowers<b><c:out value="${lines.size()}"/></b></button>
        <c:forEach items="${counts}" var="count">
            <button type="button" class="tile <c:out value='${count.key}'/>" data-filter="<c:out value='${count.key}'/>">
                <t:status value="${count.key}"/><b><c:out value="${count.value}"/></b>
            </button>
        </c:forEach>
    </div>

    <c:if test="${sessionScope.staff.role == 'MAKER'}">
        <form method="post" action="${root}/reports" class="card panel">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
            <input type="hidden" name="quarter" value="<c:out value='${quarter}'/>">
            <h2>New Report · <c:out value="${quarter}"/></h2>
            <div class="row g-2">
                <div class="col-md-3"><input class="form-control" name="custId" required pattern="[A-Za-z0-9]{3,20}" placeholder="Customer ID" aria-label="Customer ID"></div>
                <div class="col-md-6"><input class="form-control" name="name" maxlength="150" placeholder="Borrower name (only if the Customer ID is not found in Finacle)" aria-label="Borrower name"></div>
                <div class="col-md-3 d-grid"><button class="btn btn-primary">Create Report</button></div>
            </div>
        </form>
    </c:if>

    <section class="card panel">
        <input class="form-control search" type="search" placeholder="Search borrower or Customer ID" aria-label="Search" data-search>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead><tr><th>Borrower</th><th class="text-end">Sanctioned Limit</th><th class="text-end">Balance Outstanding</th><th>Completion</th><th>Status</th><th></th></tr></thead>
                <tbody>
                <c:forEach items="${lines}" var="l">
                    <tr data-row="<c:out value='${l.status}'/><c:out value="${l.overdue ? ' OVERDUE' : ''}"/>">
                        <td><strong><c:out value="${l.name}"/></strong><br><small class="text-secondary"><c:out value="${l.custId}"/></small></td>
                        <td class="text-end"><c:out value="${empty l.sanctioned ? '-' : l.sanctioned}"/></td>
                        <td class="text-end"><c:out value="${empty l.outstanding ? '-' : l.outstanding}"/></td>
                        <td><progress max="6" value="<c:out value='${l.partsSaved}'/>"></progress> <small><c:out value="${l.partsSaved}"/>/6</small></td>
                        <td><t:status value="${l.status}"/><c:if test="${l.overdue}"> <t:status value="OVERDUE"/></c:if></td>
                        <td class="text-end">
                            <c:if test="${l.status != 'NOT_STARTED'}"><a class="btn btn-sm btn-outline-primary" href="${root}/reports/${l.id}">View</a></c:if>
                            <c:if test="${l.status == 'NOT_STARTED' && sessionScope.staff.role == 'MAKER'}">
                                <form method="post" action="${root}/reports">
                                    <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                                    <input type="hidden" name="quarter" value="<c:out value='${quarter}'/>">
                                    <input type="hidden" name="custId" value="<c:out value='${l.custId}'/>">
                                    <button class="btn btn-sm btn-primary">Create Report</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
        <c:if test="${empty lines}"><p class="text-secondary text-center my-4">No reports for this quarter yet.</p></c:if>
    </section>
</t:page>
