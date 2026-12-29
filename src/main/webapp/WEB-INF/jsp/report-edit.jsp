<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ include file="fragments/head.jspf" %>
<%@ include file="fragments/nav.jspf" %>

<main class="app-main">

    <div class="page-head">
        <div>
            <p class="page-eyebrow">Annex II report</p>
            <h1 class="page-title">Annex II Entry</h1>
            <p class="page-subtitle"><c:out value="${view.borrower.name}"/> &middot; <c:out value="${quarterLabel}"/></p>
        </div>
        <div class="page-actions">
            <form method="post" action="${pageContext.request.contextPath}/reports/${view.reportId()}/prefill">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                <button type="submit" class="btn-print">Prefill from Previous Quarter</button>
            </form>
            <a class="btn-bank-primary" href="${pageContext.request.contextPath}/reports/${view.reportId()}">Review and submit</a>
        </div>
    </div>

    <%@ include file="fragments/report-status.jspf" %>

    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            <c:out value="${errorMessage}"/>
        </div>
    </c:if>

    <c:if test="${param.saved == '1'}">
        <div class="alert alert-success alert-dismissible fade show" role="status">
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            Entry saved.
        </div>
    </c:if>

    <c:if test="${param.prefilled == '1'}">
        <div class="alert alert-success alert-dismissible fade show" role="status">
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
            Details copied from the report for the last approved quarter. Check every value before saving.
        </div>
    </c:if>

    <c:if test="${param.created == '1'}">
        <div class="alert alert-success" role="status">Report opened. Fill each part, then submit it for checking.</div>
    </c:if>

    <c:if test="${param.prefill == 'none'}">
        <div class="alert alert-warning" role="status">
            No previous quarter report exists for this borrower. Enter the details for this quarter.
        </div>
    </c:if>

    <div class="data-card entry-card">
        <div class="meter-cell meter-wide">
            <strong>Completeness</strong>
            <progress class="meter" max="100" value="<c:out value="${percent}"/>"><c:out value="${percent}"/>%</progress>
            <span><c:out value="${percent}"/>%</span>
        </div>
    </div>

    <ul class="nav part-tabs" id="part-tabs" role="tablist">
        <c:forEach items="${parts}" var="part" varStatus="loop">
            <li class="nav-item" role="presentation">
                <button class="nav-link <c:out value="${loop.first ? 'active' : ''}"/>" id="tab-${part.key()}" data-bs-toggle="tab"
                        data-bs-target="#pane-<c:out value="${part.key()}"/>" type="button" role="tab" aria-controls="pane-<c:out value="${part.key()}"/>">
                    <span class="tab-mark <c:out value="${part.complete() ? 'is-done' : ''}"/>"><c:choose><c:when test="${part.complete()}">&#10003;</c:when><c:otherwise><c:out value="${part.roman()}"/></c:otherwise></c:choose></span>
                    <span>Part <c:out value="${part.roman()}"/><small><c:out value="${part.title()}"/></small></span>
                </button>
            </li>
        </c:forEach>
    </ul>

    <form:form id="report-edit-form" method="post" modelAttribute="form"
               action="${pageContext.request.contextPath}/reports/${view.reportId()}/edit">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
    </form:form>

    <spring:nestedPath path="form">
    <div class="tab-content">
        <div class="tab-pane fade show active" id="pane-part1" role="tabpanel">
            <div class="data-card entry-card">
                <h2 class="data-card-title">Part I &mdash; Bio Data of the Company</h2>
                <div class="row g-3">
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="address">Address *</label>
                        <form:input path="address" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="address" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="constitution">Constitution *</label>
                        <form:input path="constitution" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="constitution" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="mainActivity">Business activity &mdash; Main *</label>
                        <form:input path="mainActivity" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="mainActivity" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="groupAffiliation">Group affiliation</label>
                        <form:input path="groupAffiliation" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="groupAffiliation" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 ">
                        <label class="form-label" for="associateConcerns">Associate concerns</label>
                        <form:textarea path="associateConcerns" rows="3" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="associateConcerns" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 ">
                        <label class="form-label" for="changesShareholding">Changes in shareholding and management</label>
                        <form:textarea path="changesShareholding" rows="3" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="changesShareholding" cssClass="text-danger small d-block"/>
                    </div>
                </div>
                <div class="entry-actions">
                    <button type="submit" class="btn-bank-primary save-button" form="report-edit-form">Save Draft</button>
                    <a class="btn-print" href="${pageContext.request.contextPath}/reports/${view.reportId()}">Cancel</a>
                </div>
            </div>
            <%@ include file="fragments/edit-part1-children.jspf" %>
        </div>
        <div class="tab-pane fade" id="pane-part2" role="tabpanel">
            <div class="data-card entry-card">
                <h2 class="data-card-title">Part II &mdash; Major credit quality indicators</h2>
                <div class="row g-3">
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="iracClassification">IRAC classification</label>
                        <form:select path="iracClassification" cssClass="form-select" form="report-edit-form">
                            <form:option value="">Choose</form:option>
                            <form:options items="${fn:split('Standard,SMA-0,SMA-1,SMA-2,Sub-Standard,Doubtful 1,Doubtful 2,Doubtful 3,Loss', ',')}"/>
                        </form:select>
                        <form:errors path="iracClassification" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="internalRating">Internal rating</label>
                        <form:input path="internalRating" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="internalRating" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="externalRating">External rating</label>
                        <form:input path="externalRating" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="externalRating" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="annualReportLatest">Latest annual report</label>
                        <form:input path="annualReportLatest" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="annualReportLatest" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 col-md-6">
                        <label class="form-label" for="annualReportAsOn">Annual report as on</label>
                        <form:input path="annualReportAsOn" type="date" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="annualReportAsOn" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 ">
                        <label class="form-label" for="internalRatingNarration">Internal rating narration</label>
                        <form:textarea path="internalRatingNarration" rows="3" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="internalRatingNarration" cssClass="text-danger small d-block"/>
                    </div>
                    <div class="col-12 ">
                        <label class="form-label" for="specialInformation">Special information (court cases, statutory dues, audit observations)</label>
                        <form:textarea path="specialInformation" rows="3" cssClass="form-control" form="report-edit-form"/>
                        <form:errors path="specialInformation" cssClass="text-danger small d-block"/>
                    </div>
                </div>
                <div class="entry-actions">
                    <button type="submit" class="btn-bank-primary save-button" form="report-edit-form">Save Draft</button>
                    <a class="btn-print" href="${pageContext.request.contextPath}/reports/${view.reportId()}">Cancel</a>
                </div>
            </div>
        </div>
        <div class="tab-pane fade" id="pane-part3" role="tabpanel"><%@ include file="fragments/edit-part3.jspf" %></div>
        <div class="tab-pane fade" id="pane-part4" role="tabpanel"><%@ include file="fragments/edit-part4.jspf" %></div>
        <div class="tab-pane fade" id="pane-part5" role="tabpanel"><%@ include file="fragments/edit-part5-6.jspf" %></div>
        <div class="tab-pane fade" id="pane-part6" role="tabpanel"><%@ include file="fragments/edit-part6-rubric.jspf" %></div>
    </div>
    </spring:nestedPath>

</main>

<%@ include file="fragments/foot.jspf" %>
