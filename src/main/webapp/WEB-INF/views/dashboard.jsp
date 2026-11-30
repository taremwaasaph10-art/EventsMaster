<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Dashboard"/>
<c:set var="nav" value="dashboard"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Dashboard</h1>
        <p>Welcome back, <c:out value="${currentUser.fullName}"/>.<c:if test="${not currentUser.admin}"> These figures cover your own events.</c:if></p>
    </div>
    <a class="btn" href="${ctx}/reports">Full reports</a>
</div>

<c:if test="${pendingCount > 0}">
    <div class="alert alert-info" role="status">
        ${pendingCount} reservation${pendingCount == 1 ? ' is' : 's are'} waiting for your decision.
        <a href="${ctx}/reservations?status=PENDING">Review ${pendingCount == 1 ? 'it' : 'them'}</a>
    </div>
</c:if>

<div class="stats">
    <a class="stat stat-link" href="${ctx}/events"><div class="value"><fmt:formatNumber value="${totals.events}"/></div><div class="label">Events</div></a>
    <a class="stat stat-link" href="${ctx}/participants"><div class="value"><fmt:formatNumber value="${totals.participants}"/></div><div class="label">Participants</div></a>
    <a class="stat stat-link" href="${ctx}/reservations"><div class="value"><fmt:formatNumber value="${totals.reservations}"/></div><div class="label">Reservations</div></a>
    <a class="stat stat-link" href="${ctx}/tickets"><div class="value"><fmt:formatNumber value="${totals.ticketsSold}"/></div><div class="label">Tickets sold</div></a>
    <a class="stat stat-link" href="${ctx}/payments"><div class="value"><fmt:formatNumber value="${totals.revenue}" maxFractionDigits="0"/> <small>DZD</small></div><div class="label">Revenue</div></a>
</div>

<div class="chart-grid-2">
    <section class="card">
        <h2>Reservations per month</h2>
        <p class="sub chart-sub">Number of reservations made, last 12 months</p>
        <div class="chart">
            <div class="chart-plot">
                <div class="chart-line" style="bottom:100%"><span><fmt:formatNumber value="${reservationsMax}"/></span></div>
                <div class="chart-line" style="bottom:50%"><span><fmt:formatNumber value="${reservationsHalf}"/></span></div>
                <div class="chart-line chart-base" style="bottom:0"><span>0</span></div>
                <div class="chart-bars">
                    <c:forEach var="m" items="${monthly}">
                        <div class="chart-col" tabindex="0"
                             aria-label="${m.label}: ${m.reservations} reservation${m.reservations == 1 ? '' : 's'}">
                            <div class="chart-bar" style="height:${m.reservationsPercent}%"></div>
                            <div class="chart-tip"><strong>${m.reservations}</strong> reservation${m.reservations == 1 ? '' : 's'}<br>${m.label}</div>
                        </div>
                    </c:forEach>
                </div>
            </div>
            <div class="chart-x" aria-hidden="true">
                <c:forEach var="m" items="${monthly}"><span>${m.shortLabel}</span></c:forEach>
            </div>
        </div>
    </section>

    <section class="card">
        <h2>Revenue per month</h2>
        <p class="sub chart-sub">Payments received in DZD, last 12 months</p>
        <div class="chart">
            <div class="chart-plot">
                <div class="chart-line" style="bottom:100%"><span><fmt:formatNumber value="${revenueMax}"/></span></div>
                <div class="chart-line" style="bottom:50%"><span><fmt:formatNumber value="${revenueHalf}"/></span></div>
                <div class="chart-line chart-base" style="bottom:0"><span>0</span></div>
                <div class="chart-bars">
                    <c:forEach var="m" items="${monthly}">
                        <fmt:formatNumber var="rev" value="${m.revenue}" maxFractionDigits="0"/>
                        <div class="chart-col" tabindex="0" aria-label="${m.label}: ${rev} DZD">
                            <div class="chart-bar" style="height:${m.revenuePercent}%"></div>
                            <div class="chart-tip"><strong>${rev} DZD</strong><br>${m.label}</div>
                        </div>
                    </c:forEach>
                </div>
            </div>
            <div class="chart-x" aria-hidden="true">
                <c:forEach var="m" items="${monthly}"><span>${m.shortLabel}</span></c:forEach>
            </div>
        </div>
    </section>
</div>
<p class="sub chart-note">Hover or focus a bar for its exact value. The same figures are available as a table in <a href="${ctx}/reports#monthly">Reports</a>.</p>

<section class="card">
    <h2>Most popular events</h2>
    <c:choose>
        <c:when test="${empty popular}">
            <p class="empty">No seats have been reserved yet.</p>
        </c:when>
        <c:otherwise>
            <p class="sub chart-sub">By seats reserved (pending and confirmed reservations)</p>
            <ol class="rank">
                <c:forEach var="e" items="${popular}">
                    <li>
                        <div class="rank-head">
                            <span class="rank-title"><c:out value="${e.title}"/></span>
                            <span class="rank-value"><strong>${e.seats}</strong> seat${e.seats == 1 ? '' : 's'} <span class="sub">· ${e.fillPercent}% of ${e.capacity}</span></span>
                        </div>
                        <div class="rank-track"><div class="rank-bar" style="width:${e.barPercent}%"></div></div>
                    </li>
                </c:forEach>
            </ol>
        </c:otherwise>
    </c:choose>
</section>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
