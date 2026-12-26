<%@ tag pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="title" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/> · UCO Bank Digital EoI</title>
    <link rel="icon" type="image/png" href="${pageContext.request.contextPath}/assets/images/favicon.png">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap/bootstrap.min.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
    <script src="${pageContext.request.contextPath}/assets/js/app.js" defer></script>
</head>
<body>
<header class="top d-print-none">
    <a class="brand" href="${pageContext.request.contextPath}/dashboard">
        <img src="${pageContext.request.contextPath}/assets/images/uco_bank_logo.png" alt="UCO Bank">
        <span><strong>Digital EoI</strong><small>Credit Information Exchange · Consortium / Multiple Banking Arrangement</small></span>
    </a>
    <c:if test="${not empty sessionScope.staff}">
        <div class="who">
            <span><strong><c:out value="${sessionScope.staff.name}"/></strong>
                <small>Emp <c:out value="${sessionScope.staff.empNo}"/> · SOL <c:out value="${sessionScope.staff.solId}"/></small></span>
            <span class="role"><c:out value="${sessionScope.staff.role}"/></span>
            <form method="post" action="${pageContext.request.contextPath}/logout">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                <button class="btn btn-sm btn-outline-light">Sign Out</button>
            </form>
        </div>
    </c:if>
</header>
<main class="container-xl py-4">
    <c:if test="${not empty message}"><div class="alert alert-success d-print-none" role="status"><c:out value="${message}"/></div></c:if>
    <c:if test="${not empty error}"><div class="alert alert-danger d-print-none" role="alert"><c:out value="${error}"/></div></c:if>
    <jsp:doBody/>
</main>
<footer class="d-print-none">UCO Bank · Department of Information Technology · Confidential, internal use only</footer>
<dialog id="confirm" class="d-print-none">
    <h2>Please confirm</h2>
    <p></p>
    <form method="dialog" class="d-flex justify-content-end gap-2">
        <button class="btn btn-outline-primary" value="no">Go Back</button>
        <button class="btn btn-primary" value="yes">Confirm</button>
    </form>
</dialog>
</body>
</html>
