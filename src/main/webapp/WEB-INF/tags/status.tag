<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ attribute name="value" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<span class="status status-<c:out value='${value}'/>"><c:out value="${value == 'SUBMITTED' ? 'Pending Approval' : value == 'APPROVED' ? 'Approved' : value == 'RETURNED' ? 'Returned' : value == 'OVERDUE' ? 'Overdue' : value == 'NOT_STARTED' ? 'Not Started' : value == 'CANCELLED' ? 'Cancelled' : 'Draft'}"/></span>
