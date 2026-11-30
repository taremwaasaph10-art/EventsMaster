<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="creating" value="${category.id == 0}"/>
<c:set var="pageTitle" value="${creating ? 'Add' : 'Edit'} category"/>
<c:set var="nav" value="categories"/>
<%@ include file="/WEB-INF/views/_header.jspf" %>

<div class="page-head">
    <div>
        <h1>${creating ? 'Add' : 'Edit'} category</h1>
        <p><a href="${ctx}/categories">← Back to categories</a></p>
    </div>
</div>

<div class="card">
    <form class="form" method="post" action="${ctx}/categories/save" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
        <c:if test="${not creating}"><input type="hidden" name="id" value="${category.id}"></c:if>

        <div class="field">
            <label for="name">Name</label>
            <input type="text" id="name" name="name" maxlength="60" required
                   class="${not empty errors.name ? 'invalid' : ''}" value="<c:out value='${category.name}'/>">
            <c:if test="${not empty errors.name}"><div class="error">${errors.name}</div></c:if>
        </div>

        <div class="field">
            <label for="description">Description <span class="sub">(optional)</span></label>
            <input type="text" id="description" name="description" maxlength="255"
                   class="${not empty errors.description ? 'invalid' : ''}" value="<c:out value='${category.description}'/>">
            <c:if test="${not empty errors.description}"><div class="error">${errors.description}</div></c:if>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary">${creating ? 'Add' : 'Save changes'}</button>
            <a class="btn" href="${ctx}/categories">Cancel</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/views/_footer.jspf" %>
