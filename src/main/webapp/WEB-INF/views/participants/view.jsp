<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${participant.fullName}"/>
<c:set var="nav" value="participants"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1><c:out value="${participant.fullName}"/> <c:if test="${not participant.active}"><span class="badge badge-disabled">Disabled</span></c:if></h1>
        <p><a href="${ctx}/participants">← Back to participants</a></p>
    </div>
    <c:if test="${currentUser.admin}">
        <a class="btn" href="${ctx}/admin/participants/edit?id=${participant.id}">Edit account</a>
    </c:if>
</div>

<div class="stats">
    <div class="stat stat-text">
        <div class="value-text"><c:out value="${participant.email}"/></div>
        <div class="label"><c:out value="${empty participant.phone ? 'No phone number' : participant.phone}"/></div>
    </div>
    <div class="stat"><div class="value">${fn:length(reservations)}</div><div class="label">Reservations</div></div>
    <div class="stat"><div class="value">${attended}</div><div class="label">Events attended</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${spent}" maxFractionDigits="0"/> <small>DZD</small></div><div class="label">Paid</div></div>
</div>
<c:if test="${not currentUser.admin}">
    <p class="sub chart-note">Only bookings for your own events are shown.</p>
</c:if>

<section class="card">
    <h2>Reservations</h2>
    <c:choose>
        <c:when test="${empty reservations}"><p class="empty">This participant has not made any reservation.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Reservation</th><th>Event</th><th class="num">Seats</th><th class="num">Total (DZD)</th><th>Status</th></tr></thead>
                    <tbody>
                    <c:forEach var="r" items="${reservations}">
                        <tr>
                            <td><strong>${r.reference}</strong><div class="sub">${r.createdLabel}</div></td>
                            <td><c:out value="${r.eventTitle}"/><div class="sub">${r.eventStartLabel}</div></td>
                            <td class="num">${r.seats}</td>
                            <td class="num"><fmt:formatNumber value="${r.totalAmount}" maxFractionDigits="2"/></td>
                            <td>
                                <span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span>
                                <c:if test="${r.paid}"><span class="sub">Paid</span></c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="card">
    <h2>Tickets</h2>
    <c:choose>
        <c:when test="${empty tickets}"><p class="empty">No tickets have been issued to this participant.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Ticket number</th><th>Event</th><th>Status</th><th><span class="visually-hidden">Actions</span></th></tr></thead>
                    <tbody>
                    <c:forEach var="t" items="${tickets}">
                        <tr>
                            <td><strong class="code">${t.code}</strong><div class="sub">${t.reservationReference} · seat ${t.seatNumber} of ${t.seats}</div></td>
                            <td><c:out value="${t.eventTitle}"/><div class="sub">${t.eventWhenLabel}</div></td>
                            <td>
                                <span class="badge badge-ticket-${fn:toLowerCase(t.validity)}">${t.validity.label}</span>
                                <c:if test="${not empty t.usedLabel}"><div class="sub">${t.usedLabel}</div></c:if>
                            </td>
                            <td class="actions"><a class="btn btn-sm" href="${ctx}/tickets/view?id=${t.id}">View</a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="card">
    <h2>Participation history</h2>
    <c:choose>
        <c:when test="${empty history}"><p class="empty">No past events yet. Events appear here once they have started.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Event</th><th>Date</th><th class="num">Seats</th><th>Attendance</th></tr></thead>
                    <tbody>
                    <c:forEach var="h" items="${history}">
                        <tr>
                            <td><strong><c:out value="${h.eventTitle}"/></strong></td>
                            <td>${h.eventDate}</td>
                            <td class="num">${h.seats}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${h.attended}"><span class="badge badge-active">Attended</span> <span class="sub">${h.used} of ${h.seats} ticket${h.seats == 1 ? '' : 's'} used</span></c:when>
                                    <c:otherwise><span class="badge badge-declined">Did not attend</span> <span class="sub">no ticket used</span></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="card">
    <h2>Payments</h2>
    <c:choose>
        <c:when test="${empty payments}"><p class="empty">No payments recorded for this participant.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Payment</th><th>Event</th><th class="num">Amount (DZD)</th><th>Method</th><th>Status</th></tr></thead>
                    <tbody>
                    <c:forEach var="p" items="${payments}">
                        <tr>
                            <td><strong>${p.reference}</strong><div class="sub">${empty p.paidLabel ? p.createdLabel : p.paidLabel}</div></td>
                            <td><c:out value="${p.eventTitle}"/><div class="sub">${p.reservationReference}</div></td>
                            <td class="num"><fmt:formatNumber value="${p.amount}" maxFractionDigits="2"/></td>
                            <td>${p.method.label}</td>
                            <td><span class="badge badge-pay-${fn:toLowerCase(p.status)}">${p.status.label}</span></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
