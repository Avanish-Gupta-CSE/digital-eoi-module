<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:page title="Something went wrong">
    <div class="card panel signin">
        <h1>Something went wrong</h1>
        <p class="sub">The request could not be completed (status <c:out value="${status}"/>).</p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/dashboard">Back to dashboard</a>
    </div>
</t:page>
