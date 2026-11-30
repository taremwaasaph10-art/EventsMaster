<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Log in · EventMasterDZ</title>
    <link rel="stylesheet" href="${ctx}/assets/app.css?v=6">
</head>
<body>
<div class="center-page">
    <div class="card login-card">
        <div class="brand">EventMaster<span>DZ</span></div>
        <p class="lead">Administrator and organizer access</p>

        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="${ctx}/login">
            <input type="hidden" name="_csrf" value="${sessionScope.csrf}">
            <div class="field">
                <label for="email">Email</label>
                <input type="email" id="email" name="email" value="<c:out value='${email}'/>" required autofocus autocomplete="username">
            </div>
            <div class="field">
                <label for="password">Password</label>
                <input type="password" id="password" name="password" required autocomplete="current-password">
            </div>
            <button type="submit" class="btn btn-primary btn-block">Log in</button>
        </form>
    </div>
</div>
</body>
</html>
