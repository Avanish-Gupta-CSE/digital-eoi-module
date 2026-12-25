<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="base" value="${pageContext.request.contextPath}/reports/${report.id}"/>
<t:page title="Data entry">
    <div class="d-flex flex-wrap justify-content-between align-items-end gap-2 mb-3">
        <div>
            <h1><c:out value="${empty name ? 'New borrower' : name}"/></h1>
            <p class="sub">Customer ID <c:out value="${report.custId}"/> · <c:out value="${report.quarter}"/> · <t:status value="${report.status}"/></p>
        </div>
        <form method="post" action="${base}/fetch" data-confirm="Fetch again from Finacle? Finacle fields are replaced; what you typed is kept. Unsaved changes on this page are lost.">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
            <input type="hidden" name="version" value="<c:out value='${report.version}'/>">
            <button class="btn btn-outline-primary">Fetch from Finacle</button>
        </form>
    </div>

    <c:if test="${not empty returned}"><div class="alert alert-warning d-print-none"><strong>Returned by <c:out value="${returned.who}"/> on <c:out value="${returned.at}"/>:</strong> <c:out value="${returned.remarks}"/></div></c:if>

    <c:if test="${not empty errors}">
        <div class="alert alert-danger" role="alert">
            <strong>Not saved. Please correct the following:</strong>
            <ul class="mb-0"><c:forEach items="${errors}" var="e"><li><c:out value="${e}"/></li></c:forEach></ul>
        </div>
    </c:if>

    <div class="layout">
        <nav class="rail" aria-label="Parts of Annex II">
            <c:forEach items="${parts}" var="p" varStatus="i">
                <a href="${base}/edit?part=${i.count}" class="<c:out value="${i.count == part ? 'on' : ''}"/>">
                    <span class="dot <c:out value="${fn:contains(report.savedParts, i.count) ? 'done' : ''}"/>"><c:out value="${fn:contains(report.savedParts, i.count) ? '✓' : i.count}"/></span>
                    <c:out value="${p}"/>
                </a>
            </c:forEach>
            <a class="review btn btn-outline-primary" href="${base}">Review &amp; Submit</a>
        </nav>

        <form method="post" action="${base}/save" id="entry" data-guard>
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope._csrf}'/>">
            <input type="hidden" name="version" value="<c:out value='${report.version}'/>">
            <input type="hidden" name="part" value="<c:out value='${part}'/>">

            <c:forEach items="${sections}" var="s">
                <section class="card panel">
                    <h2><c:out value="${s.title}"/></h2>
                    <c:forEach items="${s.fields}" var="f">
                        <c:if test="${f.type == 'TEXT' && not empty f.options}">
                            <datalist id="list-<c:out value='${f.name}'/>"><c:forEach items="${f.options}" var="o"><option value="<c:out value='${o.key}'/>"></option></c:forEach></datalist>
                        </c:if>
                    </c:forEach>
                    <c:choose>
                        <c:when test="${s.key == 'part6'}">
                            <p class="hint">Pick what applies under each point. The colours guide you; the grade you give each item is what the report prints.</p>
                            <c:set var="row" value="${empty data[s.key] ? blank : data[s.key][0]}"/>
                            <input type="hidden" name="part6.0.id" value="<c:out value='${row.id}'/>">
                            <c:set var="group" value=""/>
                            <c:forEach items="${s.fields}" var="f">
                                <c:if test="${f.group != group}">
                                    <c:set var="group" value="${f.group}"/>
                                    <h3><c:out value="${group}"/></h3>
                                </c:if>
                                <c:if test="${f.type == 'GRADE' || f.type == 'POINT'}">
                                    <div class="point <c:out value="${f.type == 'GRADE' ? 'final' : ''}"/>">
                                        <span class="form-label"><c:out value="${f.label}"/></span>
                                        <div class="choices" role="radiogroup" aria-label="<c:out value='${f.label}'/>">
                                            <c:forEach items="${f.options}" var="o">
                                                <label class="choice <c:out value='${o.key}'/>">
                                                    <input type="radio" name="part6.0.<c:out value='${f.name}'/>" value="<c:out value='${o.key}'/>" <c:out value="${row.v[f.name] == o.key ? 'checked' : ''}"/>>
                                                    <span><b><c:out value="${o.key == 'GOOD' ? 'Good' : o.key == 'SATISFACTORY' ? 'Satisfactory' : o.key == 'BELOW_PAR' ? 'Below Par' : 'Other'}"/></b>
                                                        <c:if test="${f.type == 'POINT'}"><c:out value="${o.value}"/></c:if></span>
                                                </label>
                                            </c:forEach>
                                        </div>
                                        <c:if test="${f.type == 'POINT'}">
                                            <c:set var="other" value="${f.name}_other"/>
                                            <input class="form-control other" name="part6.0.<c:out value='${other}'/>" value="<c:out value='${row.v[other]}'/>" maxlength="100" placeholder="Enter the value" aria-label="<c:out value='${f.label}'/>, other value">
                                        </c:if>
                                    </div>
                                </c:if>
                            </c:forEach>
                        </c:when>
                        <c:when test="${s.kind == 'FIXED'}">
                            <p class="hint">Fill only the lines that apply. Leave everything blank if the borrower has no derivatives, then save.</p>
                            <c:forEach items="${derivativeLines}" var="line">
                                <c:set var="row" value="${blank}"/>
                                <c:forEach items="${data[s.key]}" var="r"><c:if test="${r.v['line_code'] == line.key}"><c:set var="row" value="${r}"/></c:if></c:forEach>
                                <details class="item" <c:out value="${empty row.v ? '' : 'open'}"/>>
                                    <summary><c:out value="${fn:substring(line.key, 0, 1) == 'A' ? 'Plain vanilla' : 'Complex'}"/> · <c:out value="${line.value}"/></summary>
                                    <input type="hidden" name="derivatives.<c:out value='${line.key}'/>.line_code" value="<c:out value='${line.key}'/>">
                                    <t:fields s="${s}" row="${row}" prefix="derivatives.${line.key}."/>
                                </details>
                            </c:forEach>
                        </c:when>
                        <c:when test="${s.kind == 'ONE'}">
                            <t:fields s="${s}" row="${empty data[s.key] ? blank : data[s.key][0]}" prefix="${s.key}.0."/>
                        </c:when>
                        <c:otherwise>
                            <div class="list">
                                <div class="rows">
                                    <c:forEach items="${data[s.key]}" var="r" varStatus="i">
                                        <t:item s="${s}" row="${r}" prefix="${s.key}.${i.index}."/>
                                    </c:forEach>
                                </div>
                                <template data-key="<c:out value='${s.key}'/>">
                                    <t:item s="${s}" row="${blank}" prefix="${s.key}.__${s.key}__."/>
                                </template>
                                <button type="button" class="btn btn-add add">+ Add <c:out value="${s.key == 'directors' ? 'director / partner' : s.key == 'allied' ? 'activity' : s.key == 'banks' ? 'bank' : s.key == 'facilities' ? 'facility' : 'currency'}"/></button>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </section>
            </c:forEach>

            <div class="bar">
                <button class="btn btn-outline-primary">Save</button>
                <button class="btn btn-primary" name="next" value="1"><c:out value="${part < 6 ? 'Save and Continue' : 'Save and Review'}"/></button>
            </div>
        </form>
    </div>
</t:page>
