<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Payments"/>
<c:set var="nav" value="payments"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<c:set var="filtered" value="${not empty filter.search or not empty filter.status or not empty filter.method}"/>

<div class="page-head">
    <div>
        <h1>Payments</h1>
        <p>${fn:length(payments)} payment${fn:length(payments) == 1 ? '' : 's'}<c:if test="${filtered}"> matching your filters</c:if><c:if test="${not currentUser.admin}"> for your events</c:if></p>
    </div>
</div>

<div class="stats">
    <div class="stat"><div class="value"><fmt:formatNumber value="${totalPaid}" maxFractionDigits="2"/> <small>DZD</small></div><div class="label">Received</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totalPending}" maxFractionDigits="2"/> <small>DZD</small></div><div class="label">Awaiting payment</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totalRefunded}" maxFractionDigits="2"/> <small>DZD</small></div><div class="label">Refunded</div></div>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/payments" role="search">
        <input type="search" name="q" value="<c:out value='${filter.search}'/>" placeholder="Search by participant or event" aria-label="Search">
        <select name="status" aria-label="Status">
            <option value="">All statuses</option>
            <c:forEach var="s" items="${statuses}">
                <option value="${s}" ${filter.status == s ? 'selected' : ''}>${s.label}</option>
            </c:forEach>
        </select>
        <select name="method" aria-label="Payment method">
            <option value="">All methods</option>
            <c:forEach var="m" items="${methods}">
                <option value="${m}" ${filter.method == m ? 'selected' : ''}>${m.label}</option>
            </c:forEach>
        </select>
        <button type="submit" class="btn">Filter</button>
        <c:if test="${filtered}"><a class="btn" href="${ctx}/payments">Clear</a></c:if>
    </form>

    <c:choose>
        <c:when test="${empty payments}">
            <p class="empty">
                <c:choose>
                    <c:when test="${filtered}">No payments match these filters.</c:when>
                    <c:otherwise>No payments yet. Record one from the Reservations page.</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Payment</th>
                        <th>Participant</th>
                        <th class="wide-only">Event</th>
                        <th>Amount</th>
                        <th>Method</th>
                        <th>Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${payments}">
                        <tr>
                            <td>
                                <strong>${p.reference}</strong>
                                <div class="sub">${empty p.paidLabel ? p.createdLabel : p.paidLabel}</div>
                            </td>
                            <td>
                                <c:out value="${p.participantName}"/>
                                <div class="sub"><a href="${ctx}/reservations?q=${fn:escapeXml(p.participantEmail)}">${p.reservationReference}</a> · ${p.seats} seat${p.seats == 1 ? '' : 's'}</div>
                            </td>
                            <td class="wide-only"><c:out value="${p.eventTitle}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${p.free}">Free</c:when>
                                    <c:otherwise><fmt:formatNumber value="${p.amount}" maxFractionDigits="2"/> DZD</c:otherwise>
                                </c:choose>
                            </td>
                            <td>${p.method.label}</td>
                            <td><span class="badge badge-pay-${fn:toLowerCase(p.status)}">${p.status.label}</span></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
