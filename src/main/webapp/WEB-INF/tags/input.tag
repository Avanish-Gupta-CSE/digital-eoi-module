<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="f" required="true" type="com.uco.eoi.report.Form.Field" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="value" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- One control for one field of the form, by its type. --%>
<c:choose>
    <c:when test="${f.type == 'AREA'}">
        <textarea class="form-control" rows="2" name="<c:out value='${name}'/>" maxlength="<c:out value='${f.max}'/>"
                  aria-label="<c:out value='${f.label}'/>"><c:out value="${value}"/></textarea>
    </c:when>
    <c:when test="${f.type == 'SELECT'}">
        <select class="form-select" name="<c:out value='${name}'/>" aria-label="<c:out value='${f.label}'/>">
            <option value="">Choose…</option>
            <c:forEach items="${f.options}" var="o">
                <option value="<c:out value='${o.key}'/>" <c:out value="${o.key == value ? 'selected' : ''}"/>><c:out value="${o.value}"/></option>
            </c:forEach>
        </select>
    </c:when>
    <c:when test="${f.type == 'DATE'}">
        <input class="form-control" type="date" name="<c:out value='${name}'/>" value="<c:out value='${value}'/>"
               aria-label="<c:out value='${f.label}'/>">
    </c:when>
    <c:when test="${f.type == 'MONEY' || f.type == 'NUMBER'}">
        <input class="form-control num" inputmode="decimal" name="<c:out value='${name}'/>" value="<c:out value='${value}'/>"
               pattern="<c:out value="${f.name == 'outstanding_amount' ? '-?' : ''}"/>[0-9,]+(\.[0-9]{1,2})?" title="A number, at most 2 decimals" data-type="<c:out value='${f.type}'/>"
               aria-label="<c:out value='${f.label}'/>">
    </c:when>
    <c:otherwise>
        <input class="form-control" name="<c:out value='${name}'/>" value="<c:out value='${value}'/>"
               maxlength="<c:out value='${f.max}'/>" aria-label="<c:out value='${f.label}'/>"
               <c:if test="${not empty f.options}">list="list-<c:out value='${f.name}'/>"</c:if>>
    </c:otherwise>
</c:choose>
