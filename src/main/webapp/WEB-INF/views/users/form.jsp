<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="creating" value="${formUser.id == 0}"/>
<c:set var="self" value="${not creating and formUser.id == currentUser.id}"/>
<c:set var="pageTitle" value="${creating ? 'Add' : 'Edit'} ${singular}"/>
<c:set var="nav" value="${sectionTitle == 'Participants' ? 'participant accounts' : fn:toLowerCase(sectionTitle)}"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>${creating ? 'Add' : 'Edit'} ${singular}</h1>
        <p><a href="${ctx}${section}">← Back to ${fn:toLowerCase(sectionTitle)}</a></p>
    </div>
</div>

<div class="card">
    <form class="form" method="post" action="${ctx}${section}/save" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <c:if test="${not creating}"><input type="hidden" name="id" value="${formUser.id}"></c:if>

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

        <c:if test="${empty fixedRole and not self}">
            <div class="field">
                <label for="role">Role</label>
                <select id="role" name="role">
                    <c:forEach var="r" items="${roles}">
                        <option value="${r}" ${formUser.role == r ? 'selected' : ''}>${r.label}</option>
                    </c:forEach>
                </select>
                <c:if test="${not empty errors.role}"><div class="error">${errors.role}</div></c:if>
            </div>
        </c:if>

        <c:if test="${not self}">
            <div class="field">
                <label for="status">Status</label>
                <select id="status" name="status">
                    <option value="ACTIVE" ${formUser.active ? 'selected' : ''}>Active</option>
                    <option value="DISABLED" ${formUser.active ? '' : 'selected'}>Disabled (cannot sign in)</option>
                </select>
            </div>
        </c:if>

        <div class="field">
            <label for="password">${creating ? 'Password' : 'New password'}</label>
            <input type="password" id="password" name="password" maxlength="72" autocomplete="new-password"
                   class="${not empty errors.password ? 'invalid' : ''}" ${creating ? 'required' : ''}>
            <c:choose>
                <c:when test="${not empty errors.password}"><div class="error">${errors.password}</div></c:when>
                <c:otherwise>
                    <div class="hint">At least 8 characters.<c:if test="${not creating}"> Leave empty to keep the current password.</c:if></div>
                </c:otherwise>
            </c:choose>
        </div>

        <c:if test="${self}">
            <p class="sub">You cannot change your own role or status.</p>
        </c:if>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">${creating ? 'Add' : 'Save changes'}</button>
            <a class="btn" href="${ctx}${section}">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
