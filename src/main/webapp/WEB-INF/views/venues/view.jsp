<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${venue.name}"/>
<c:set var="nav" value="venues"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1><c:out value="${venue.name}"/></h1>
        <p><a href="${ctx}/venues">← Back to venues</a></p>
    </div>
    <c:if test="${currentUser.admin}">
        <a class="btn" href="${ctx}/venues/edit?id=${venue.id}">Edit venue</a>
    </c:if>
</div>

<div class="stats">
    <div class="stat"><div class="value"><fmt:formatNumber value="${venue.capacity}"/></div><div class="label">Capacity</div></div>
    <div class="stat"><div class="value">${fn:length(events)}</div><div class="label">Events held here</div></div>
    <div class="stat stat-text">
        <div class="value-text"><c:out value="${venue.address}"/></div>
        <div class="label"><c:out value="${venue.city}"/></div>
    </div>
</div>

<div class="card">
    <h2>Check availability</h2>
    <form class="toolbar" method="get" action="${ctx}/venues/view">
        <input type="hidden" name="id" value="${venue.id}">
        <div class="field inline">
            <label for="from">From</label>
            <input type="datetime-local" id="from" name="from" value="<c:out value='${from}'/>" required>
        </div>
        <div class="field inline">
            <label for="to">To</label>
            <input type="datetime-local" id="to" name="to" value="<c:out value='${to}'/>" required>
        </div>
        <button type="submit" class="btn btn-primary align-end">Check</button>
    </form>

    <c:if test="${not empty checkError}">
        <div class="alert alert-error" role="alert"><c:out value="${checkError}"/></div>
    </c:if>
    <c:if test="${checked}">
        <c:choose>
            <c:when test="${empty conflicts}">
                <div class="alert alert-success" role="status">
                    Available: no event is scheduled here during this period.
                    <a href="${ctx}/events/new?venue=${venue.id}">Create an event here</a>
                </div>
            </c:when>
            <c:otherwise>
                <div class="alert alert-error" role="status">
                    Not available: ${fn:length(conflicts)} event${fn:length(conflicts) == 1 ? '' : 's'} overlap${fn:length(conflicts) == 1 ? 's' : ''} this period.
                    <ul>
                        <c:forEach var="e" items="${conflicts}">
                            <li><strong><c:out value="${e.title}"/></strong> · ${e.whenLabel}</li>
                        </c:forEach>
                    </ul>
                </div>
            </c:otherwise>
        </c:choose>
    </c:if>
</div>

<div class="card">
    <h2>Events at this venue</h2>
    <c:choose>
        <c:when test="${empty events}">
            <p class="empty">No events have been scheduled here.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr><th>Event</th><th>When</th><th class="wide-only">Organizer</th><th>Status</th></tr>
                    </thead>
                    <tbody>
                    <c:forEach var="e" items="${events}">
                        <tr>
                            <td>
                                <strong><c:out value="${e.title}"/></strong>
                                <div class="sub"><c:out value="${e.categoryName}"/></div>
                            </td>
                            <td>${e.whenLabel}</td>
                            <td class="wide-only"><c:out value="${e.organizerName}"/></td>
                            <td><span class="badge badge-${fn:toLowerCase(e.status)}">${e.status.label}</span></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
