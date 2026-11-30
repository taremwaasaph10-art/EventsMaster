<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Participants"/>
<c:set var="nav" value="participants"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Participants</h1>
        <p>${fn:length(participants)} participant${fn:length(participants) == 1 ? '' : 's'}<c:if test="${not empty q}"> matching “<c:out value="${q}"/>”</c:if><c:if test="${not currentUser.admin}"> who booked your events</c:if></p>
    </div>
    <c:if test="${currentUser.admin}">
        <a class="btn" href="${ctx}/admin/participants">Manage accounts</a>
    </c:if>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/participants" role="search">
        <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Search by name, email or phone" aria-label="Search">
        <button type="submit" class="btn">Search</button>
        <c:if test="${not empty q}"><a class="btn" href="${ctx}/participants">Clear</a></c:if>
    </form>

    <c:choose>
        <c:when test="${empty participants}">
            <p class="empty">
                <c:choose>
                    <c:when test="${not empty q}">No participant matches this search.</c:when>
                    <c:otherwise>No participants yet.</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Participant</th>
                        <th class="wide-only">Phone</th>
                        <th class="num">Reservations</th>
                        <th class="num">Tickets</th>
                        <th class="num">Paid (DZD)</th>
                        <th class="wide-only">Last booking</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${participants}">
                        <tr>
                            <td>
                                <strong><a href="${ctx}/participants/view?id=${p.id}"><c:out value="${p.fullName}"/></a></strong>
                                <c:if test="${not p.active}"><span class="badge badge-disabled">Disabled</span></c:if>
                                <div class="sub"><c:out value="${p.email}"/></div>
                            </td>
                            <td class="wide-only"><c:out value="${empty p.phone ? '—' : p.phone}"/></td>
                            <td class="num">${p.reservations}</td>
                            <td class="num">${p.tickets}</td>
                            <td class="num"><fmt:formatNumber value="${p.spent}" maxFractionDigits="2"/></td>
                            <td class="wide-only">${empty p.lastBooking ? '—' : p.lastBooking}</td>
                            <td class="actions"><a class="btn btn-sm" href="${ctx}/participants/view?id=${p.id}">View</a></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
