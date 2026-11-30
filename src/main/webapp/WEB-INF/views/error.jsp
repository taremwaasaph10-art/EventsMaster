<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Error ${code} · EventMasterDZ</title>
    <link rel="stylesheet" href="${ctx}/assets/app.css?v=6">
</head>
<body>
<div class="center-page">
    <div class="card login-card">
        <h1>
            <c:choose>
                <c:when test="${code == 403}">Access denied</c:when>
                <c:when test="${code == 404}">Page not found</c:when>
                <c:otherwise>Something went wrong</c:otherwise>
            </c:choose>
        </h1>
        <p class="lead">
            <c:choose>
                <c:when test="${code == 403 and not empty requestScope['jakarta.servlet.error.message']}">
                    <c:out value="${requestScope['jakarta.servlet.error.message']}"/>
                </c:when>
                <c:when test="${code == 404}">The page you asked for does not exist.</c:when>
                <c:otherwise>The request could not be completed. Check that MySQL is running in XAMPP and try again.</c:otherwise>
            </c:choose>
        </p>
        <a class="btn btn-primary" href="${ctx}/dashboard">Back to the dashboard</a>
    </div>
</div>
</body>
</html>
