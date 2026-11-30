<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Record payment"/>
<c:set var="nav" value="payments"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Record payment</h1>
        <p><a href="${ctx}/reservations">← Back to reservations</a></p>
    </div>
</div>

<c:if test="${not empty error}">
    <div class="alert alert-error" role="alert"><c:out value="${error}"/></div>
</c:if>

<div class="card">
    <dl class="details">
        <div><dt>Reservation</dt><dd>${reservation.reference} <span class="badge badge-${fn:toLowerCase(reservation.status)}">${reservation.status.label}</span></dd></div>
        <div><dt>Participant</dt><dd><c:out value="${reservation.participantName}"/> <span class="sub">(<c:out value="${reservation.participantEmail}"/>)</span></dd></div>
        <div><dt>Event</dt><dd><c:out value="${reservation.eventTitle}"/> <span class="sub">· ${reservation.eventStartLabel}</span></dd></div>
        <div><dt>Seats</dt><dd>${reservation.seats}</dd></div>
        <div><dt>Total to pay</dt><dd><strong class="amount"><fmt:formatNumber value="${reservation.totalAmount}" maxFractionDigits="2"/> DZD</strong> <span class="sub">(seats × price per seat)</span></dd></div>
    </dl>

    <c:choose>
        <c:when test="${reservation.payable}">
            <form class="form" method="post" action="${ctx}/payments/save" novalidate>
                <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                <input type="hidden" name="reservation" value="${reservation.id}">
                <div class="field">
                    <label for="method">Payment method</label>
                    <select id="method" name="method" required>
                        <c:forEach var="m" items="${methods}">
                            <option value="${m}">${m.label}</option>
                        </c:forEach>
                    </select>
                    <div class="hint">Payment is simulated: no bank is contacted. Tickets are issued once the reservation is both confirmed and paid.</div>
                </div>
                <div class="form-actions">
                    <button type="submit" class="btn btn-primary">Record payment</button>
                    <a class="btn" href="${ctx}/reservations">Cancel</a>
                </div>
            </form>
        </c:when>
        <c:when test="${reservation.paid}">
            <p class="sub">This reservation is already paid.</p>
        </c:when>
        <c:otherwise>
            <p class="sub">This reservation is ${fn:toLowerCase(reservation.status.label)}, so it cannot be paid.</p>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
