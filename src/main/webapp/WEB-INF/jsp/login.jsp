<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="fragments/head.jspf" %>

<main class="auth">
    <section class="auth-hero" aria-hidden="true">
        <div class="auth-orb auth-orb-a"></div>
        <div class="auth-orb auth-orb-b"></div>
        <div class="auth-hero-inner">
            <p class="auth-kicker">UCO Bank &middot; Honours Your Trust</p>
            <h2 class="auth-headline">Credit information exchange, <span>done right.</span></h2>
            <p class="auth-lead">Prepare, check and record the quarterly Annex II return for consortium and multiple banking borrowers in one place.</p>
            <ul class="auth-points">
                <li><strong>All six parts</strong> of RBI Annex II with live completeness</li>
                <li><strong>Maker and checker</strong> control with a full audit trail</li>
                <li><strong>Deadline watch</strong> so no quarter slips past due</li>
            </ul>
        </div>
    </section>

    <section class="auth-panel">
        <div class="auth-card">
            <img class="auth-logo" src="${pageContext.request.contextPath}/assets/images/uco_bank_logo.png" alt="UCO Bank">
            <h1 class="auth-title">Digital EoI Module</h1>
            <p class="auth-sub">Sign in with your employee number</p>

            <c:if test="${not empty errorMessage}">
                <p class="login-error" role="alert"><c:out value="${errorMessage}"/></p>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/login" id="login-form">
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
                <label class="form-label" for="empNo">Employee number</label>
                <input type="text" class="form-control form-control-lg" id="empNo" name="empNo" autocomplete="username"
                       maxlength="20" required value="<c:out value='${param.empNo}'/>">

                <div id="otp-step" class="otp-step">
                    <label class="form-label mt-3" for="otp">One-time password</label>
                    <input type="password" class="form-control form-control-lg" id="otp" name="otp"
                           autocomplete="one-time-code" maxlength="12" required>
                </div>

                <button type="button" class="btn-cta d-none" id="otp-request">Generate OTP and continue</button>
                <button type="submit" class="btn-cta" id="sign-in">Sign in</button>
            </form>

            <c:if test="${not empty testUsers}">
                <div class="test-login">
                    <p class="test-login-title">Test login &middot; OTP <c:out value="${testOtp}"/></p>
                    <div class="test-users" data-otp="<c:out value='${testOtp}'/>">
                        <c:forEach items="${testUsers}" var="u">
                            <button type="button" class="test-user" data-emp="<c:out value='${u[0]}'/>">
                                <strong><c:out value="${u[0]}"/></strong><span><c:out value="${u[1]}"/></span>
                            </button>
                        </c:forEach>
                    </div>
                </div>
            </c:if>
            <p class="login-note">In production, officers come in through the bank single sign-on link.</p>
        </div>
    </section>
</main>

<%@ include file="fragments/foot.jspf" %>
