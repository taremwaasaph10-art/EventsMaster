<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%-- AuthFilter redirects "/" to the dashboard or the login page before this runs. --%>
<% response.sendRedirect(request.getContextPath() + "/dashboard"); %>
