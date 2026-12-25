<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:page title="Something went wrong">
    <div class="card panel signin">
        <h1>Request not completed</h1>
        <p class="sub"><c:out value="${status == 403 ? 'You are not authorised for this action.' : status == 404 ? 'The requested record was not found.' : 'The request could not be processed. If it repeats, please contact DIT.'}"/> (<c:out value="${status}"/>)</p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/dashboard">Back to Dashboard</a>
    </div>
</t:page>
