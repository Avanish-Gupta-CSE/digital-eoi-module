<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="s" required="true" type="com.uco.eoi.report.Form.Section" %>
<%@ attribute name="row" required="true" type="com.uco.eoi.report.Store.Row" %>
<%@ attribute name="prefix" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- The inputs of one row, laid out on the Bootstrap grid. --%>
<input type="hidden" name="<c:out value='${prefix}id'/>" value="<c:out value='${row.id}'/>">
<div class="row g-3">
    <c:forEach items="${s.fields}" var="f">
        <div class="<c:out value="${f.type == 'AREA' || fn:length(s.fields) == 1 ? 'col-12' : s.key == 'part1' || s.key == 'securities' && f.name == 'description' ? 'col-md-6' : s.key == 'currencies' ? 'col-md' : 'col-md-4'}"/>">
            <label class="form-label"><c:out value="${f.label}"/>
                <c:if test="${f.src != 'M'}"><span class="src src-<c:out value='${f.src}'/>"><c:out value="${f.src == 'F' ? 'Finacle' : 'Finacle / manual'}"/></span></c:if>
            </label>
            <t:input f="${f}" name="${prefix}${f.name}" value="${row.v[f.name]}"/>
        </div>
    </c:forEach>
</div>
