<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Reservations"/>
<c:set var="nav" value="reservations"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<c:set var="filtered" value="${not empty filter.search or not empty filter.eventId or not empty filter.status}"/>
<%-- Query string of the current list, so actions return to the same filtered view --%>
<c:url var="backUrl" value="">
    <c:if test="${not empty filter.search}"><c:param name="q" value="${filter.search}"/></c:if>
    <c:if test="${not empty filter.eventId}"><c:param name="event" value="${filter.eventId}"/></c:if>
    <c:if test="${not empty filter.status}"><c:param name="status" value="${filter.status}"/></c:if>
</c:url>

<div class="page-head">
    <div>
        <h1>Reservations</h1>
        <p>${fn:length(reservations)} reservation${fn:length(reservations) == 1 ? '' : 's'}<c:if test="${filtered}"> matching your filters</c:if><c:if test="${not currentUser.admin}"> for your events</c:if></p>
    </div>
    <a class="btn btn-primary" href="${ctx}/reservations/new">Add reservation</a>
</div>

<div class="stats">
    <a class="stat stat-link" href="${ctx}/reservations?status=PENDING"><div class="value">${counts.PENDING}</div><div class="label">Pending</div></a>
    <a class="stat stat-link" href="${ctx}/reservations?status=CONFIRMED"><div class="value">${counts.CONFIRMED}</div><div class="label">Confirmed</div></a>
    <a class="stat stat-link" href="${ctx}/reservations?status=DECLINED"><div class="value">${counts.DECLINED}</div><div class="label">Declined</div></a>
    <a class="stat stat-link" href="${ctx}/reservations?status=CANCELLED"><div class="value">${counts.CANCELLED}</div><div class="label">Cancelled</div></a>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/reservations" role="search">
        <input type="search" name="q" value="<c:out value='${filter.search}'/>" placeholder="Search by participant or event" aria-label="Search">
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
        <c:if test="${filtered}"><a class="btn" href="${ctx}/reservations">Clear</a></c:if>
    </form>

    <c:if test="${not empty selectedEvent}">
        <div class="seat-summary">
            <strong><c:out value="${selectedEvent.title}"/></strong>:
            ${selectedEvent.availableSeats} of ${selectedEvent.maxParticipants} seats available
            (${selectedEvent.reservedSeats} held by pending and confirmed reservations)
        </div>
    </c:if>

    <c:choose>
        <c:when test="${empty reservations}">
            <p class="empty">
                <c:choose>
                    <c:when test="${filtered}">No reservations match these filters.</c:when>
                    <c:otherwise>No reservations yet.</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Participant</th>
                        <th>Event</th>
                        <th>Seats</th>
                        <th class="wide-only">Total</th>
                        <th>Status</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="r" items="${reservations}">
                        <tr>
                            <td>
                                <strong><c:out value="${r.participantName}"/></strong>
                                <div class="sub"><c:out value="${r.participantEmail}"/></div>
                                <div class="sub">${r.reference} · booked ${r.createdLabel}</div>
                            </td>
                            <td>
                                <c:out value="${r.eventTitle}"/>
                                <div class="sub">${r.eventStartLabel}</div>
                            </td>
                            <td>${r.seats}</td>
                            <td class="wide-only">
                                <c:choose>
                                    <c:when test="${r.totalAmount.signum() == 0}">Free</c:when>
                                    <c:otherwise><fmt:formatNumber value="${r.totalAmount}" maxFractionDigits="2"/> DZD</c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span>
                                <c:choose>
                                    <c:when test="${r.paid}"><div class="sub">Paid</div></c:when>
                                    <c:when test="${r.payable and r.totalAmount.signum() > 0}"><div class="sub">Not paid</div></c:when>
                                </c:choose>
                            </td>
                            <td class="actions actions-wrap">
                                <c:if test="${r.ticketCount > 0}">
                                    <a class="btn btn-sm" href="${ctx}/tickets?reservation=${r.id}">${r.ticketCount} ticket${r.ticketCount == 1 ? '' : 's'}</a>
                                </c:if>
                                <c:if test="${r.payable and r.totalAmount.signum() > 0}">
                                    <a class="btn btn-sm" href="${ctx}/payments/new?reservation=${r.id}">Record payment</a>
                                </c:if>
                                <c:if test="${r.pending}">
                                    <form method="post" action="${ctx}/reservations/confirm">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${r.id}">
                                        <input type="hidden" name="back" value="<c:out value='${backUrl}'/>">
                                        <button type="submit" class="btn btn-sm btn-primary">Confirm</button>
                                    </form>
                                    <form method="post" action="${ctx}/reservations/decline"
                                          onsubmit="return confirm('Decline this reservation? The seats will be released.');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${r.id}">
                                        <input type="hidden" name="back" value="<c:out value='${backUrl}'/>">
                                        <button type="submit" class="btn btn-sm">Decline</button>
                                    </form>
                                    <c:if test="${not r.paid}"><a class="btn btn-sm" href="${ctx}/reservations/edit?id=${r.id}">Edit</a></c:if>
                                </c:if>
                                <c:if test="${r.pending or r.confirmed}">
                                    <form method="post" action="${ctx}/reservations/cancel"
                                          onsubmit="return confirm('Cancel this reservation? The seats are released, its tickets are cancelled and any payment is refunded. This cannot be undone.');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${r.id}">
                                        <input type="hidden" name="back" value="<c:out value='${backUrl}'/>">
                                        <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                                    </form>
                                </c:if>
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
