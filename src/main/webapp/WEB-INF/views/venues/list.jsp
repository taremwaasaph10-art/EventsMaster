<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Venues"/>
<c:set var="nav" value="venues"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Venues</h1>
        <p>${fn:length(venues)} venue${fn:length(venues) == 1 ? '' : 's'} where events can be held</p>
    </div>
    <c:if test="${currentUser.admin}">
        <a class="btn btn-primary" href="${ctx}/venues/new">Add venue</a>
    </c:if>
</div>

<div class="card">
    <c:choose>
        <c:when test="${empty venues}">
            <p class="empty">No venues yet.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Venue</th>
                        <th>Capacity</th>
                        <th>Events</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="v" items="${venues}">
                        <tr>
                            <td>
                                <strong><a href="${ctx}/venues/view?id=${v.id}"><c:out value="${v.name}"/></a></strong>
                                <div class="sub"><c:out value="${v.address}"/>, <c:out value="${v.city}"/></div>
                            </td>
                            <td><fmt:formatNumber value="${v.capacity}"/></td>
                            <td>
                                ${v.eventCount}
                                <span class="sub">(${v.upcomingCount} upcoming)</span>
                            </td>
                            <td class="actions">
                                <a class="btn btn-sm" href="${ctx}/venues/view?id=${v.id}">Availability</a>
                                <c:if test="${currentUser.admin}">
                                    <a class="btn btn-sm" href="${ctx}/venues/edit?id=${v.id}">Edit</a>
                                    <form method="post" action="${ctx}/venues/delete"
                                          onsubmit="return confirm('Delete this venue? This cannot be undone.');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${v.id}">
                                        <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                                    </form>
                                </c:if>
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
