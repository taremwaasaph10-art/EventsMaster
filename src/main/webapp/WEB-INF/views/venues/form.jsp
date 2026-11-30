<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="creating" value="${venue.id == 0}"/>
<c:set var="pageTitle" value="${creating ? 'Add' : 'Edit'} venue"/>
<c:set var="nav" value="venues"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>${creating ? 'Add' : 'Edit'} venue</h1>
        <p><a href="${ctx}/venues">← Back to venues</a></p>
    </div>
</div>

<div class="card">
    <form class="form" method="post" action="${ctx}/venues/save" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <c:if test="${not creating}"><input type="hidden" name="id" value="${venue.id}"></c:if>

        <div class="field">
            <label for="name">Name</label>
            <input type="text" id="name" name="name" maxlength="120" required
                   class="${not empty errors.name ? 'invalid' : ''}" value="<c:out value='${venue.name}'/>">
            <c:if test="${not empty errors.name}"><div class="error">${errors.name}</div></c:if>
        </div>

        <div class="field">
            <label for="address">Address</label>
            <input type="text" id="address" name="address" maxlength="255" required
                   class="${not empty errors.address ? 'invalid' : ''}" value="<c:out value='${venue.address}'/>">
            <c:if test="${not empty errors.address}"><div class="error">${errors.address}</div></c:if>
        </div>

        <div class="field-row">
            <div class="field">
                <label for="city">City</label>
                <input type="text" id="city" name="city" maxlength="80" required
                       class="${not empty errors.city ? 'invalid' : ''}" value="<c:out value='${venue.city}'/>">
                <c:if test="${not empty errors.city}"><div class="error">${errors.city}</div></c:if>
            </div>
            <div class="field">
                <label for="capacity">Capacity</label>
                <input type="number" id="capacity" name="capacity" min="1" step="1" required
                       class="${not empty errors.capacity ? 'invalid' : ''}" value="${venue.capacity > 0 ? venue.capacity : ''}">
                <c:choose>
                    <c:when test="${not empty errors.capacity}"><div class="error"><c:out value="${errors.capacity}"/></div></c:when>
                    <c:otherwise><div class="hint">Maximum number of people.</div></c:otherwise>
                </c:choose>
            </div>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">${creating ? 'Add' : 'Save changes'}</button>
            <a class="btn" href="${ctx}/venues">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
