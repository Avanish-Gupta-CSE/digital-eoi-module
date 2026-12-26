<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="s" required="true" type="com.uco.eoi.report.Form.Section" %>
<%@ attribute name="row" required="true" type="com.uco.eoi.report.Store.Row" %>
<%@ attribute name="prefix" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- One removable row of a repeating section, with its child rows (a facility and its securities). --%>
<div class="item">
    <button type="button" class="btn-close remove" aria-label="Remove"></button>
    <t:fields s="${s}" row="${row}" prefix="${prefix}"/>
    <c:if test="${not empty s.child}">
        <div class="children">
            <h3><c:out value="${s.child.title}"/></h3>
            <div class="rows">
                <c:forEach items="${row.kids}" var="kid" varStatus="k">
                    <div class="item">
                        <button type="button" class="btn-close remove" aria-label="Remove"></button>
                        <t:fields s="${s.child}" row="${kid}" prefix="${prefix}${s.child.key}.${k.index}."/>
                    </div>
                </c:forEach>
            </div>
            <template data-key="<c:out value='${s.child.key}'/>">
                <div class="item">
                    <button type="button" class="btn-close remove" aria-label="Remove"></button>
                    <t:fields s="${s.child}" row="${blank}" prefix="${prefix}${s.child.key}.__${s.child.key}__."/>
                </div>
            </template>
            <button type="button" class="btn btn-sm btn-add add">+ Add security</button>
        </div>
    </c:if>
</div>
