<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Reports"/>
<c:set var="nav" value="reports"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Reports and statistics</h1>
        <p><c:choose><c:when test="${currentUser.admin}">Figures for all events.</c:when><c:otherwise>Figures for your own events.</c:otherwise></c:choose></p>
    </div>
    <div class="no-print">
        <a class="btn" href="${ctx}/reports/events.csv">Export events (CSV)</a>
        <button type="button" class="btn btn-primary" onclick="window.print()">Print</button>
    </div>
</div>

<div class="stats">
    <div class="stat"><div class="value"><fmt:formatNumber value="${totals.events}"/></div><div class="label">Events</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totals.participants}"/></div><div class="label">Participants</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totals.reservations}"/></div><div class="label">Reservations</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totals.ticketsSold}"/></div><div class="label">Tickets sold</div></div>
    <div class="stat"><div class="value"><fmt:formatNumber value="${totals.revenue}" maxFractionDigits="0"/> <small>DZD</small></div><div class="label">Revenue</div></div>
</div>

<section class="card" id="monthly">
    <h2>Monthly statistics</h2>
    <div class="table-wrap">
        <table>
            <thead><tr><th>Month</th><th class="num">Reservations</th><th class="num">Tickets sold</th><th class="num">Revenue (DZD)</th></tr></thead>
            <tbody>
            <c:forEach var="m" items="${monthly}">
                <tr class="${m.reservations == 0 and m.tickets == 0 ? 'row-quiet' : ''}">
                    <td>${m.label}</td>
                    <td class="num">${m.reservations}</td>
                    <td class="num">${m.tickets}</td>
                    <td class="num"><fmt:formatNumber value="${m.revenue}" maxFractionDigits="2"/></td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
    <p class="sub">Reservations are counted in the month they were made, tickets in the month they were issued, and revenue in the month it was paid.</p>
</section>

<section class="card">
    <h2>By event</h2>
    <c:choose>
        <c:when test="${empty events}"><p class="empty">No events yet.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Event</th>
                        <th class="num">Reservations</th>
                        <th class="num">Seats reserved</th>
                        <th class="num">Tickets sold</th>
                        <th class="num wide-only">Tickets used</th>
                        <th class="num">Revenue (DZD)</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="e" items="${events}">
                        <tr>
                            <td>
                                <strong><c:out value="${e.title}"/></strong>
                                <div class="sub"><c:out value="${e.category}"/> · ${e.date} · <span class="badge badge-${fn:toLowerCase(e.status)}">${fn:toUpperCase(fn:substring(e.status, 0, 1))}${fn:toLowerCase(fn:substring(e.status, 1, -1))}</span></div>
                            </td>
                            <td class="num">${e.reservations}</td>
                            <td class="num">${e.seats} <span class="sub">of ${e.capacity} (${e.fillPercent}%)</span></td>
                            <td class="num">${e.tickets}</td>
                            <td class="num wide-only">${e.used}</td>
                            <td class="num"><fmt:formatNumber value="${e.revenue}" maxFractionDigits="2"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<section class="card">
    <h2>By category</h2>
    <c:choose>
        <c:when test="${empty categories}"><p class="empty">No events yet.</p></c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead><tr><th>Category</th><th class="num">Events</th><th class="num">Seats reserved</th><th class="num">Tickets sold</th><th class="num">Revenue (DZD)</th></tr></thead>
                    <tbody>
                    <c:forEach var="row" items="${categories}">
                        <tr>
                            <td><strong><c:out value="${row.category}"/></strong></td>
                            <td class="num">${row.events}</td>
                            <td class="num">${row.seats}</td>
                            <td class="num">${row.tickets}</td>
                            <td class="num"><fmt:formatNumber value="${row.revenue}" maxFractionDigits="2"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
