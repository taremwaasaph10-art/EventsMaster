<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Categories"/>
<c:set var="nav" value="categories"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Categories</h1>
        <p>${fn:length(categories)} categor${fn:length(categories) == 1 ? 'y' : 'ies'} used to classify events</p>
    </div>
    <c:if test="${currentUser.admin}">
        <a class="btn btn-primary" href="${ctx}/categories/new">Add category</a>
    </c:if>
</div>

<div class="card">
    <c:choose>
        <c:when test="${empty categories}">
            <p class="empty">No categories yet.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Name</th>
                        <th class="wide-only">Description</th>
                        <th>Events</th>
                        <th><span class="visually-hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="cat" items="${categories}">
                        <tr>
                            <td><strong><c:out value="${cat.name}"/></strong></td>
                            <td class="wide-only"><c:out value="${empty cat.description ? '—' : cat.description}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${cat.eventCount > 0}">
                                        <a href="${ctx}/events?category=${cat.id}">${cat.eventCount} event${cat.eventCount == 1 ? '' : 's'}</a>
                                    </c:when>
                                    <c:otherwise><span class="sub">None</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="actions">
                                <c:if test="${currentUser.admin}">
                                    <a class="btn btn-sm" href="${ctx}/categories/edit?id=${cat.id}">Edit</a>
                                    <form method="post" action="${ctx}/categories/delete"
                                          onsubmit="return confirm('Delete this category? This cannot be undone.');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${cat.id}">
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
