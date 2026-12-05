<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    // Stage 1: temporarily goes to the test page. It will point to /main later.
    // response.sendRedirect(request.getContextPath() + "/test");
	response.sendRedirect(request.getContextPath() + "/main");
%>
