<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Check a ticket"/>
<c:set var="nav" value="check"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Check a ticket</h1>
        <p>Enter the ticket number printed under the QR code.</p>
    </div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/tickets/check">
        <input type="search" name="code" value="<c:out value='${code}'/>" placeholder="EMDZ-000000-XXXXXX" aria-label="Ticket number"
               class="code" autocomplete="off" autocapitalize="characters" required autofocus>
        <button type="submit" class="btn btn-primary">Check</button>
    </form>

    <c:if test="${checked}">
        <c:choose>
            <c:when test="${empty ticket}">
                <div class="verdict verdict-bad" role="status">
                    <strong>Not found</strong>
                    <span>No ticket has the number “<c:out value="${code}"/>”. Check for typing mistakes.</span>
                </div>
            </c:when>
            <c:otherwise>
                <div class="verdict ${ticket.usable ? 'verdict-ok' : 'verdict-bad'}" role="status">
                    <strong>${ticket.validity.label}</strong>
                    <span>${ticket.validity.explanation}<c:if test="${not empty ticket.usedLabel}"> (${ticket.usedLabel})</c:if></span>
                </div>
                <dl class="details">
                    <div><dt>Ticket number</dt><dd class="code">${ticket.code}</dd></div>
                    <div><dt>Participant</dt><dd><c:out value="${ticket.participantName}"/><div class="sub"><c:out value="${ticket.participantEmail}"/><c:if test="${not empty ticket.participantPhone}"> · <c:out value="${ticket.participantPhone}"/></c:if></div></dd></div>
                    <div><dt>Event</dt><dd><c:out value="${ticket.eventTitle}"/><div class="sub">${ticket.eventWhenLabel} · <c:out value="${ticket.venueName}"/></div></dd></div>
                    <div><dt>Reservation</dt><dd>${ticket.reservationReference} · seat ${ticket.seatNumber} of ${ticket.seats}</dd></div>
                </dl>
                <div class="form-actions">
                    <c:if test="${ticket.usable}">
                        <form method="post" action="${ctx}/tickets/use">
                            <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="id" value="${ticket.id}">
                            <button type="submit" class="btn btn-primary">Mark as used (admit)</button>
                        </form>
                    </c:if>
                    <a class="btn" href="${ctx}/tickets/view?id=${ticket.id}">View ticket</a>
                </div>
            </c:otherwise>
        </c:choose>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
