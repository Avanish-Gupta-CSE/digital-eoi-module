<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="fragments/head.jspf" %>
<%@ include file="fragments/nav.jspf" %>

<main class="app-main app-main-narrow">
    <div class="page-head">
        <div>
            <p class="page-eyebrow">New borrower</p>
            <h1 class="page-title">Add a borrower of your branch</h1>
            <p class="page-subtitle">This quarter's empty Annex II report is opened for you.</p>
        </div>
    </div>
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>
    <form class="data-card entry-card row g-3" method="post" action="${pageContext.request.contextPath}/borrowers">
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
        <div class="col-12">
            <label class="form-label" for="name">Borrowing party's name *</label>
            <input class="form-control" id="name" name="name" maxlength="150" required value="<c:out value='${borrower.name()}'/>">
        </div>
        <div class="col-12">
            <label class="form-label" for="address">Address *</label>
            <textarea class="form-control" id="address" name="address" rows="2" maxlength="500" required><c:out value="${borrower.address()}"/></textarea>
        </div>
        <div class="col-md-6">
            <label class="form-label" for="constitution">Constitution *</label>
            <select class="form-select" id="constitution" name="constitution" required>
                <c:forEach items="Private Limited Company,Public Limited Company,Limited Liability Partnership,Partnership,Sole Proprietorship,Trust,Society" var="option">
                    <option <c:out value="${borrower.constitution() == option ? 'selected' : ''}"/>><c:out value="${option}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="col-md-6">
            <label class="form-label" for="consortiumName">Consortium or arrangement *</label>
            <input class="form-control" id="consortiumName" name="consortiumName" maxlength="150" required value="<c:out value='${borrower.consortiumName()}'/>">
        </div>
        <div class="col-12">
            <label class="form-label" for="mainActivity">Main business activity *</label>
            <input class="form-control" id="mainActivity" name="mainActivity" maxlength="200" required value="<c:out value='${borrower.mainActivity()}'/>">
        </div>
        <div class="col-12 entry-actions">
            <button type="submit" class="btn-bank-primary">Add borrower and open report</button>
            <a class="btn-print" href="${pageContext.request.contextPath}/dashboard">Cancel</a>
        </div>
    </form>
</main>

<%@ include file="fragments/foot.jspf" %>
