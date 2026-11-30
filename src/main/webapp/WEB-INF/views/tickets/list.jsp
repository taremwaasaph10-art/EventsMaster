<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Tickets"/>
<c:set var="nav" value="tickets"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<c:set var="filtered" value="${not empty filter.search or not empty filter.eventId or not empty filter.status or not empty filter.reservationId}"/>

<div class="page-head">
    <div>
        <h1>Tickets</h1>
        <p>${fn:length(tickets)} ticket${fn:length(tickets) == 1 ? '' : 's'}<c:if test="${filtered}"> matching your filters</c:if><c:if test="${not currentUser.admin}"> for your events</c:if></p>
    </div>
    <a class="btn btn-primary" href="${ctx}/tickets/check">Check a ticket</a>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/tickets" role="search">
        <input type="search" name="q" value="<c:out value='${filter.search}'/>" placeholder="Search by ticket number or participant" aria-label="Search">
        <select name="event" aria-label="Event">
            <option value="">All events</option>
            <c:forEach var="e" items="${events}">
                <option value="${e.id}" ${filter.eventId == e.id ? 'selected' : ''}><c:out value="${e.title}"/></option>
            </c:forEach>
        </select>
        <select name="status" aria-label="Status">
            <option value="">All statuses</option>
            <c:forEach var="s" items="${statuses}">
                <option value="${s}" ${filter.status == s ? 'selected' : ''}>${s.label}</option>
            </c:forEach>
        </select>
        <button type="submit" class="btn">Filter</button>
        <c:if test="${filtered}"><a class="btn" href="${ctx}/tickets">Clear</a></c:if>
    </form>

    <c:choose>
        <c:when test="${empty tickets}">
            <p class="empty">
                <c:choose>
                    <c:when test="${filtered}">No tickets match these filters.</c:when>
                    <c:otherwise>No tickets yet. Tickets are issued when a reservation is confirmed and paid.</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Ticket number</th>
                        <th>Participant</th>
                        <th>Event</th>
                        <th>Status</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${tickets}">
                        <tr>
                            <td>
                                <strong class="code">${t.code}</strong>
                                <div class="sub">${t.reservationReference} · seat ${t.seatNumber} of ${t.seats}</div>
                            </td>
                            <td>
                                <c:out value="${t.participantName}"/>
                                <div class="sub"><c:out value="${t.participantEmail}"/></div>
                            </td>
                            <td>
                                <c:out value="${t.eventTitle}"/>
                                <div class="sub">${t.eventWhenLabel}</div>
                            </td>
                            <td>
                                <span class="badge badge-ticket-${fn:toLowerCase(t.validity)}">${t.validity.label}</span>
                                <c:if test="${not empty t.usedLabel}"><div class="sub">${t.usedLabel}</div></c:if>
                            </td>
                            <td class="actions">
                                <a class="btn btn-sm" href="${ctx}/tickets/view?id=${t.id}">View</a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
