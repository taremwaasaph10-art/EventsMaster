<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Notifications"/>
<c:set var="nav" value="notifications"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>Notifications</h1>
        <p>
            <c:choose>
                <c:when test="${showAll}">The ${fn:length(notifications)} most recent notifications sent to anyone.</c:when>
                <c:otherwise>${unreadNotifications} unread of ${fn:length(notifications)}</c:otherwise>
            </c:choose>
        </p>
    </div>
    <div>
        <c:if test="${not showAll and unreadNotifications > 0}">
            <form method="post" action="${ctx}/notifications/read-all" class="inline-form">
                <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                <button type="submit" class="btn">Mark all as read</button>
            </form>
        </c:if>
        <a class="btn btn-primary" href="${ctx}/notifications/new">Send a notification</a>
    </div>
</div>

<c:if test="${currentUser.admin}">
    <div class="tabs" role="tablist">
        <a href="${ctx}/notifications" class="${showAll ? '' : 'active'}" role="tab" aria-selected="${not showAll}">My notifications</a>
        <a href="${ctx}/notifications?view=all" class="${showAll ? 'active' : ''}" role="tab" aria-selected="${showAll}">All sent</a>
    </div>
</c:if>

<div class="card">
    <c:choose>
        <c:when test="${empty notifications}">
            <p class="empty">No notifications.</p>
        </c:when>
        <c:otherwise>
            <ul class="notif-list">
                <c:forEach var="n" items="${notifications}">
                    <li class="${n.read or showAll ? '' : 'unread'}">
                        <div class="notif-body">
                            <strong><c:out value="${n.title}"/></strong>
                            <c:if test="${not n.read and not showAll}"><span class="badge badge-pending">New</span></c:if>
                            <p><c:out value="${n.message}"/></p>
                            <div class="sub">
                                ${n.createdLabel}
                                <c:if test="${showAll}"> · to <c:out value="${n.recipientName}"/> (${n.recipientRole.label}) · ${n.read ? 'read' : 'not read yet'}</c:if>
                            </div>
                        </div>
                        <div class="notif-actions">
                            <c:if test="${not n.read and not showAll}">
                                <form method="post" action="${ctx}/notifications/read">
                                    <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                    <input type="hidden" name="id" value="${n.id}">
                                    <button type="submit" class="btn btn-sm">Mark as read</button>
                                </form>
                            </c:if>
                            <form method="post" action="${ctx}/notifications/delete"
                                  onsubmit="return confirm('Delete this notification?');">
                                <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
                                <input type="hidden" name="id" value="${n.id}">
                                <c:if test="${showAll}"><input type="hidden" name="view" value="all"></c:if>
                                <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                            </form>
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
