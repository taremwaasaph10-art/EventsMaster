<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Send a notification"/>
<c:set var="nav" value="notifications"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Send a notification</h1>
        <p><a href="${ctx}/notifications">← Back to notifications</a></p>
    </div>
</div>

<div class="card">
    <form class="form" method="post" action="${ctx}/notifications/send" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">

        <div class="field">
            <label for="audience">Send to</label>
            <select id="audience" name="audience" class="${not empty errors.audience ? 'invalid' : ''}" required>
                <option value="">Choose…</option>
                <c:if test="${currentUser.admin}">
                    <optgroup label="Groups">
                        <option value="participants" ${audience == 'participants' ? 'selected' : ''}>All participants</option>
                        <option value="organizers" ${audience == 'organizers' ? 'selected' : ''}>All organizers</option>
                        <option value="everyone" ${audience == 'everyone' ? 'selected' : ''}>Everyone</option>
                    </optgroup>
                </c:if>
                <optgroup label="Participants of an event">
                    <c:forEach var="e" items="${events}">
                        <c:set var="value" value="event:${e.id}"/>
                        <option value="${value}" ${audience == value ? 'selected' : ''}><c:out value="${e.title}"/> (${e.reservedSeats} seats reserved)</option>
                    </c:forEach>
                </optgroup>
            </select>
            <c:choose>
                <c:when test="${not empty errors.audience}"><div class="error">${errors.audience}</div></c:when>
                <c:otherwise><div class="hint">For an event, everyone with a pending or confirmed reservation receives it. It appears in their mobile app and, for staff, on this site.</div></c:otherwise>
            </c:choose>
        </div>

        <div class="field">
            <label for="title">Title</label>
            <input type="text" id="title" name="title" maxlength="120" required
                   class="${not empty errors.title ? 'invalid' : ''}" value="<c:out value='${title}'/>">
            <c:if test="${not empty errors.title}"><div class="error">${errors.title}</div></c:if>
        </div>

        <div class="field">
            <label for="message">Message</label>
            <textarea id="message" name="message" rows="4" maxlength="500" required
                      class="${not empty errors.message ? 'invalid' : ''}"><c:out value="${message}"/></textarea>
            <c:choose>
                <c:when test="${not empty errors.message}"><div class="error">${errors.message}</div></c:when>
                <c:otherwise><div class="hint">Up to 500 characters.</div></c:otherwise>
            </c:choose>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">Send</button>
            <a class="btn" href="${ctx}/notifications">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
