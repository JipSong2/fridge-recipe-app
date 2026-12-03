<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Common error page (web.xml: <error-page>). It does not use header.jsp on purpose:
     the error may have happened while the header was being built, and nobody may be logged in. --%>
<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>오류 · 냉장고 파먹기</title>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
  <link href="${pageContext.request.contextPath}/css/custom.css" rel="stylesheet">
</head>
<body>
  <div class="container py-5 text-center" style="max-width: 560px;">
    <div class="display-3 mb-3">🍳</div>
    <c:choose>
      <c:when test="${pageContext.errorData.statusCode == 404}">
        <h1 class="h4 mb-2">페이지를 찾을 수 없어요</h1>
        <p class="text-muted">주소가 바뀌었거나 없는 페이지예요. 주소를 다시 확인해 주세요.</p>
      </c:when>
      <c:otherwise>
        <h1 class="h4 mb-2">문제가 생겼어요</h1>
        <p class="text-muted">요청을 처리하는 중 오류가 발생했어요. 잠시 후 다시 시도해 주세요.</p>
      </c:otherwise>
    </c:choose>
    <p class="text-muted small">오류 코드: <c:out value="${pageContext.errorData.statusCode}"/></p>

    <div class="d-flex justify-content-center gap-2 mt-4">
      <a class="btn btn-fr" href="${pageContext.request.contextPath}/main">처음으로</a>
      <a class="btn btn-outline-secondary" href="javascript:history.back()">이전 페이지</a>
    </div>
  </div>
</body>
</html>
