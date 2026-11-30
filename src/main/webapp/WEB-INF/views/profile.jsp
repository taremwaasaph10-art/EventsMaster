<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My profile"/>
<c:set var="nav" value="profile"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>My profile</h1>
        <p><c:out value="${currentUser.role.label}"/> account</p>
    </div>
</div>

<div class="card">
    <h2>Personal information</h2>
    <form class="form" method="post" action="${ctx}/profile" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="form" value="info">

        <div class="field">
            <label for="fullName">Full name</label>
            <input type="text" id="fullName" name="fullName" maxlength="100" required
                   class="${not empty errors.fullName ? 'invalid' : ''}" value="<c:out value='${formUser.fullName}'/>">
            <c:if test="${not empty errors.fullName}"><div class="error">${errors.fullName}</div></c:if>
        </div>
        <div class="field">
            <label for="email">Email</label>
            <input type="email" id="email" name="email" maxlength="150" required
                   class="${not empty errors.email ? 'invalid' : ''}" value="<c:out value='${formUser.email}'/>">
            <c:if test="${not empty errors.email}"><div class="error">${errors.email}</div></c:if>
        </div>
        <div class="field">
            <label for="phone">Phone <span class="sub">(optional)</span></label>
            <input type="tel" id="phone" name="phone" maxlength="20"
                   class="${not empty errors.phone ? 'invalid' : ''}" value="<c:out value='${formUser.phone}'/>">
            <c:if test="${not empty errors.phone}"><div class="error">${errors.phone}</div></c:if>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">Save changes</button>
        </div>
    </form>
</div>

<div class="card">
    <h2>Change password</h2>
    <form class="form" method="post" action="${ctx}/profile" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <input type="hidden" name="form" value="password">

        <div class="field">
            <label for="currentPassword">Current password</label>
            <input type="password" id="currentPassword" name="currentPassword" required autocomplete="current-password"
                   class="${not empty errors.currentPassword ? 'invalid' : ''}">
            <c:if test="${not empty errors.currentPassword}"><div class="error">${errors.currentPassword}</div></c:if>
        </div>
        <div class="field">
            <label for="newPassword">New password</label>
            <input type="password" id="newPassword" name="newPassword" maxlength="72" required autocomplete="new-password"
                   class="${not empty errors.newPassword ? 'invalid' : ''}">
            <c:choose>
                <c:when test="${not empty errors.newPassword}"><div class="error">${errors.newPassword}</div></c:when>
                <c:otherwise><div class="hint">At least 8 characters.</div></c:otherwise>
            </c:choose>
        </div>
        <div class="field">
            <label for="confirmPassword">Confirm new password</label>
            <input type="password" id="confirmPassword" name="confirmPassword" maxlength="72" required autocomplete="new-password"
                   class="${not empty errors.confirmPassword ? 'invalid' : ''}">
            <c:if test="${not empty errors.confirmPassword}"><div class="error">${errors.confirmPassword}</div></c:if>
        </div>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary">Change password</button>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
