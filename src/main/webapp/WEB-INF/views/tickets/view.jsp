<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Ticket ${ticket.code}"/>
<c:set var="nav" value="tickets"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head no-print">
    <div>
        <h1>Electronic ticket</h1>
        <p><a href="${ctx}/tickets">← Back to tickets</a></p>
    </div>
    <div>
        <a class="btn" href="${ctx}/tickets/check?code=${ticket.code}">Check validity</a>
        <button type="button" class="btn btn-primary" onclick="window.print()">Print</button>
    </div>
</div>

<article class="eticket">
    <header class="eticket-head">
        <div>
            <div class="eticket-brand">EventMaster<span>DZ</span></div>
            <h2><c:out value="${ticket.eventTitle}"/></h2>
        </div>
        <span class="badge badge-ticket-${fn:toLowerCase(ticket.validity)}">${ticket.validity.label}</span>
    </header>
    <div class="eticket-body">
        <dl class="details">
            <div><dt>Date and time</dt><dd>${ticket.eventWhenLabel}</dd></div>
            <div><dt>Venue</dt><dd><c:out value="${ticket.venueName}"/><div class="sub"><c:out value="${ticket.venueAddress}"/>, <c:out value="${ticket.venueCity}"/></div></dd></div>
            <div><dt>Participant</dt><dd><c:out value="${ticket.participantName}"/><div class="sub"><c:out value="${ticket.participantEmail}"/><c:if test="${not empty ticket.participantPhone}"> · <c:out value="${ticket.participantPhone}"/></c:if></div></dd></div>
            <div><dt>Reservation</dt><dd>${ticket.reservationReference} · seat ${ticket.seatNumber} of ${ticket.seats}</dd></div>
            <div><dt>Issued</dt><dd>${ticket.issuedLabel}</dd></div>
            <c:if test="${not empty ticket.usedLabel}"><div><dt>Used</dt><dd>${ticket.usedLabel}</dd></div></c:if>
        </dl>
        <div class="eticket-qr">
            <img src="${ctx}/tickets/qr?id=${ticket.id}" alt="QR code for ticket ${ticket.code}" width="170" height="170">
            <div class="code">${ticket.code}</div>
        </div>
    </div>
    <footer class="eticket-foot">Show this ticket at the entrance. Each ticket admits one person and can be used once.</footer>
</article>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
