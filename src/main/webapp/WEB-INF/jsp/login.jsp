<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:page title="Sign in">
    <div class="card panel signin">
        <h1>Sign in</h1>
        <p class="sub">Please open Digital EoI from the UCO Bank intranet (single sign-on).</p>
        <c:if test="${not empty errorMessage}"><p class="alert alert-danger" role="alert"><c:out value="${errorMessage}"/></p></c:if>
        <c:if test="${devLogin}">
        <form method="post" action="${pageContext.request.contextPath}/login">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
            <label class="form-label" for="empNo">Employee number</label>
            <input class="form-control mb-3" id="empNo" name="empNo" autocomplete="username" maxlength="20" required value="<c:out value='${param.empNo}'/>">
            <label class="form-label" for="otp">One-time password</label>
            <input class="form-control mb-3" type="password" id="otp" name="otp" autocomplete="one-time-code" maxlength="12" required>
            <label class="form-label" for="as">Sign in as (only where there is no HRMS)</label>
            <select class="form-select mb-4" id="as" name="as"><option value="MAKER">Maker (Scale 3 and below)</option><option value="CHECKER">Checker (Scale 4 and above)</option></select>
            <button class="btn btn-primary w-100">Sign in</button>
        </form>
        </c:if>
    </div>
</t:page>
