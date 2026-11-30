<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Events"/>
<c:set var="nav" value="events"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>
<c:set var="filtered" value="${not empty filter.search or not empty filter.categoryId or not empty filter.venueId or not empty filter.status}"/>

<div class="page-head">
    <div>
        <h1>${currentUser.admin ? 'Events' : 'My events'}</h1>
        <p>${fn:length(events)} event${fn:length(events) == 1 ? '' : 's'}<c:if test="${filtered}"> matching your filters</c:if></p>
    </div>
    <a class="btn btn-primary" href="${ctx}/events/new">Add event</a>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}/events" role="search">
        <input type="search" name="q" value="<c:out value='${filter.search}'/>" placeholder="Search by title or description" aria-label="Search">
        <select name="category" aria-label="Category">
            <option value="">All categories</option>
            <c:forEach var="cat" items="${categories}">
                <option value="${cat.id}" ${filter.categoryId == cat.id ? 'selected' : ''}><c:out value="${cat.name}"/></option>
            </c:forEach>
        </select>
        <select name="venue" aria-label="Venue">
            <option value="">All venues</option>
            <c:forEach var="v" items="${venues}">
                <option value="${v.id}" ${filter.venueId == v.id ? 'selected' : ''}><c:out value="${v.name}"/></option>
            </c:forEach>
        </select>
        <select name="status" aria-label="Status">
            <option value="">All statuses</option>
            <c:forEach var="s" items="${statuses}">
                <option value="${s}" ${filter.status == s ? 'selected' : ''}>${s.label}</option>
            </c:forEach>
        </select>
        <button type="submit" class="btn">Filter</button>
        <c:if test="${filtered}"><a class="btn" href="${ctx}/events">Clear</a></c:if>
    </form>

    <c:choose>
        <c:when test="${empty events}">
            <p class="empty">
                <c:choose>
                    <c:when test="${filtered}">No events match these filters.</c:when>
                    <c:otherwise>No events yet. Add the first one.</c:otherwise>
                </c:choose>
            </p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Event</th>
                        <th>When and where</th>
                        <th>Seats</th>
                        <th class="wide-only">Price</th>
                        <th>Status</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="e" items="${events}">
                        <tr>
                            <td>
                                <div class="with-thumb">
                                    <c:choose>
                                        <c:when test="${not empty e.imagePath}">
                                            <img class="thumb" src="${ctx}/uploads/${e.imagePath}" alt="">
                                        </c:when>
                                        <c:otherwise><div class="thumb thumb-empty" aria-hidden="true"></div></c:otherwise>
                                    </c:choose>
                                    <div>
                                        <strong><c:out value="${e.title}"/></strong>
                                        <div class="sub">
                                            <c:out value="${e.categoryName}"/><c:if test="${currentUser.admin}"> · <c:out value="${e.organizerName}"/></c:if>
                                        </div>
                                    </div>
                                </div>
                            </td>
                            <td>
                                ${e.whenLabel}
                                <div class="sub"><c:out value="${e.venueName}"/></div>
                            </td>
                            <td>
                                ${e.availableSeats} left
                                <div class="sub">of ${e.maxParticipants}</div>
                            </td>
                            <td class="wide-only">
                                <c:choose>
                                    <c:when test="${e.free}">Free</c:when>
                                    <c:otherwise><fmt:formatNumber value="${e.price}" maxFractionDigits="2"/> DZD</c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge badge-${fn:toLowerCase(e.status)}">${e.status.label}</span></td>
                            <td class="actions">
                                <a class="btn btn-sm" href="${ctx}/events/edit?id=${e.id}">Edit</a>
                                <form method="post" action="${ctx}/events/delete"
                                      onsubmit="return confirm('Delete this event? This cannot be undone.');">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="id" value="${e.id}">
                                    <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
