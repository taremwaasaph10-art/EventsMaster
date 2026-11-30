<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="pageTitle" value="${sectionTitle}"/>
<c:set var="nav" value="${sectionTitle == 'Participants' ? 'participant accounts' : fn:toLowerCase(sectionTitle)}"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1><c:out value="${sectionTitle}"/></h1>
        <p>${fn:length(users)} account${fn:length(users) == 1 ? '' : 's'}<c:if test="${not empty q}"> matching “<c:out value="${q}"/>”</c:if></p>
    </div>
    <a class="btn btn-primary" href="${ctx}${section}/new">Add ${singular}</a>
</div>

<div class="card">
    <form class="toolbar" method="get" action="${ctx}${section}" role="search">
        <input type="search" name="q" value="<c:out value='${q}'/>" placeholder="Search by name, email or phone" aria-label="Search">
        <c:if test="${empty fixedRole}">
            <select name="role" aria-label="Role">
                <option value="">All roles</option>
                <c:forEach var="r" items="${roles}">
                    <option value="${r}" ${roleFilter == r ? 'selected' : ''}>${r.label}</option>
                </c:forEach>
            </select>
        </c:if>
        <button type="submit" class="btn">Search</button>
        <c:if test="${not empty q or (empty fixedRole and not empty roleFilter)}">
            <a class="btn" href="${ctx}${section}">Clear</a>
        </c:if>
    </form>

    <c:choose>
        <c:when test="${empty users}">
            <p class="empty">No ${fn:toLowerCase(sectionTitle)} found.</p>
        </c:when>
        <c:otherwise>
            <div class="table-wrap">
                <table>
                    <thead>
                    <tr>
                        <th>Name</th>
                        <th class="wide-only">Phone</th>
                        <c:if test="${empty fixedRole}"><th>Role</th></c:if>
                        <th>Status</th>
                        <th class="wide-only">Created</th>
                        <th><span class="sub" style="visibility:hidden">Actions</span></th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="u" items="${users}">
                        <tr>
                            <td>
                                <strong><c:out value="${u.fullName}"/></strong>
                                <c:if test="${u.id == currentUser.id}"><span class="sub">(you)</span></c:if>
                                <div class="sub"><c:out value="${u.email}"/></div>
                            </td>
                            <td class="wide-only"><c:out value="${empty u.phone ? '—' : u.phone}"/></td>
                            <c:if test="${empty fixedRole}">
                                <td><span class="badge badge-${fn:toLowerCase(u.role)}">${u.role.label}</span></td>
                            </c:if>
                            <td>
                                <span class="badge ${u.active ? 'badge-active' : 'badge-disabled'}">${u.active ? 'Active' : 'Disabled'}</span>
                            </td>
                            <td class="wide-only"><fmt:formatDate value="${u.createdAt}" pattern="dd/MM/yyyy"/></td>
                            <td class="actions">
                                <a class="btn btn-sm" href="${ctx}${section}/edit?id=${u.id}">Edit</a>
                                <c:if test="${u.id != currentUser.id}">
                                    <form method="post" action="${ctx}${section}/toggle">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${u.id}">
                                        <button type="submit" class="btn btn-sm">${u.active ? 'Disable' : 'Enable'}</button>
                                    </form>
                                    <form method="post" action="${ctx}${section}/delete"
                                          onsubmit="return confirm('Delete this account? This cannot be undone.');">
                                        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                        <input type="hidden" name="id" value="${u.id}">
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
