<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="editing" value="${not empty reservation}"/>
<c:set var="pageTitle" value="${editing ? 'Edit' : 'Add'} reservation"/>
<c:set var="nav" value="reservations"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>${editing ? 'Edit' : 'Add'} reservation</h1>
        <p><a href="${ctx}/reservations">← Back to reservations</a></p>
    </div>
</div>

<c:if test="${not empty error}">
    <div class="alert alert-error" role="alert"><c:out value="${error}"/></div>
</c:if>

<div class="card">
    <c:choose>
        <%-- ===== Change the seats of an existing reservation ===== --%>
        <c:when test="${editing}">
            <dl class="details">
                <div><dt>Reference</dt><dd>${reservation.reference}</dd></div>
                <div><dt>Participant</dt><dd><c:out value="${reservation.participantName}"/> <span class="sub">(<c:out value="${reservation.participantEmail}"/>)</span></dd></div>
                <div><dt>Event</dt><dd><c:out value="${event.title}"/> <span class="sub">· ${event.whenLabel}</span></dd></div>
                <div><dt>Price per seat</dt><dd><c:choose><c:when test="${event.free}">Free</c:when><c:otherwise><fmt:formatNumber value="${event.price}" maxFractionDigits="2"/> DZD</c:otherwise></c:choose></dd></div>
                <div><dt>Status</dt><dd><span class="badge badge-${fn:toLowerCase(reservation.status)}">${reservation.status.label}</span></dd></div>
            </dl>
            <c:choose>
                <c:when test="${reservation.pending and reservation.paid}">
                    <p class="sub">This reservation is already paid, so its seats cannot be changed. Cancel it and create a new one instead.</p>
                </c:when>
                <c:when test="${reservation.pending}">
                    <form class="form" method="post" action="${ctx}/reservations/save" novalidate>
                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                        <input type="hidden" name="id" value="${reservation.id}">
                        <div class="field">
                            <label for="seats">Number of seats</label>
                            <input type="number" id="seats" name="seats" min="1" max="${maxSeats}" step="1" required value="${seats}">
                            <div class="hint">Up to ${maxSeats} seat${maxSeats == 1 ? '' : 's'} can be reserved, including the ${reservation.seats} already held. The total is recalculated.</div>
                        </div>
                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">Save changes</button>
                            <a class="btn" href="${ctx}/reservations">Cancel</a>
                        </div>
                    </form>
                </c:when>
                <c:otherwise>
                    <p class="sub">Only pending reservations can be edited.</p>
                </c:otherwise>
            </c:choose>
        </c:when>

        <%-- ===== New reservation on behalf of a participant ===== --%>
        <c:otherwise>
            <c:choose>
                <c:when test="${empty events}">
                    <p class="empty">No event is open for booking. Publish an upcoming event first.</p>
                </c:when>
                <c:when test="${empty participants}">
                    <p class="empty">There are no active participant accounts to book for.</p>
                </c:when>
                <c:otherwise>
                    <form class="form" method="post" action="${ctx}/reservations/save" novalidate>
                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                        <div class="field">
                            <label for="eventId">Event</label>
                            <select id="eventId" name="eventId" required>
                                <option value="">Choose…</option>
                                <c:forEach var="e" items="${events}">
                                    <option value="${e.id}" ${eventId == e.id ? 'selected' : ''} ${e.availableSeats == 0 ? 'disabled' : ''}>
                                        <c:out value="${e.title}"/> · ${e.whenLabel} · ${e.availableSeats == 0 ? 'fully booked' : e.availableSeats.toString().concat(' seats left')}
                                    </option>
                                </c:forEach>
                            </select>
                            <div class="hint">Only published events that have not ended are listed.</div>
                        </div>
                        <div class="field">
                            <label for="participantId">Participant</label>
                            <select id="participantId" name="participantId" required>
                                <option value="">Choose…</option>
                                <c:forEach var="p" items="${participants}">
                                    <option value="${p.id}" ${participantId == p.id ? 'selected' : ''}><c:out value="${p.fullName}"/> (<c:out value="${p.email}"/>)</option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="field">
                            <label for="seats">Number of seats</label>
                            <input type="number" id="seats" name="seats" min="1" step="1" required value="${seats}">
                            <div class="hint">The total is the number of seats × the event's price. The reservation starts as pending.</div>
                        </div>
                        <div class="form-actions">
                            <button type="submit" class="btn btn-primary">Add reservation</button>
                            <a class="btn" href="${ctx}/reservations">Cancel</a>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
