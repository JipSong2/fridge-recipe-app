<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Common top part of every page: <head>, Bootstrap, navigation bar, flash message.
     Usage in a page:
       <jsp:include page="/WEB-INF/views/common/header.jsp">
         <jsp:param name="title" value="Page title"/>
       </jsp:include>
     Must be paired with footer.jsp, which closes <main>, <body> and <html>. --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:if test="${not empty param.title}"><c:out value="${param.title}"/> · </c:if>냉장고 파먹기</title>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
  <link href="${ctx}/css/custom.css" rel="stylesheet">
</head>
<body>

<nav class="navbar navbar-expand-lg fr-navbar mb-4">
  <div class="container">
    <a class="navbar-brand fw-bold" href="${ctx}/main">🍳 냉장고 파먹기</a>
    <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav"
            aria-controls="mainNav" aria-expanded="false" aria-label="메뉴 열기">
      <span class="navbar-toggler-icon"></span>
    </button>

    <div class="collapse navbar-collapse" id="mainNav">
      <c:choose>
        <c:when test="${not empty sessionScope.loginUser}">
          <ul class="navbar-nav me-auto">
            <li class="nav-item"><a class="nav-link" href="${ctx}/main">대시보드</a></li>
            <%-- The menus below are disabled until their stage is built (remove "disabled" then). --%>
            <li class="nav-item"><a class="nav-link" href="${ctx}/fridge">내 냉장고</a></li>
            <li class="nav-item"><a class="nav-link" href="${ctx}/recommend">맞춤 추천</a></li>
            <li class="nav-item"><a class="nav-link" href="${ctx}/favorite">즐겨찾기</a></li>
            <li class="nav-item">
              <%-- Starts the synchronization (POST). It takes a while, so ask first and block double clicks. --%>
              <form method="post" action="${ctx}/sync" class="m-0"
                    onsubmit="if (!confirm('식약처 레시피 전체를 동기화합니다. 시간이 걸릴 수 있습니다.\n\n레시피가 이미 있다면 자주 누를 필요는 없어요. 식약처 데이터가 바뀌었을 때만 사용하세요.\n\n진행할까요?')) { return false; }
                              var b = this.querySelector('button'); b.disabled = true; b.textContent = '동기화 중...'; return true;">
                <button type="submit" class="nav-link border-0 bg-transparent"
                        title="처음 한 번이면 충분해요. 식약처 데이터가 바뀌었을 때만 다시 누르세요.">API 데이터 동기화</button>
              </form>
            </li>
          </ul>
          <div class="d-flex align-items-center gap-2">
            <span class="navbar-text"><c:out value="${sessionScope.loginUser.nickname}"/>님</span>
            <a class="btn btn-sm btn-outline-dark" href="${ctx}/mypage">마이페이지</a>
            <form method="post" action="${ctx}/logout" class="m-0">
              <button type="submit" class="btn btn-sm btn-dark">로그아웃</button>
            </form>
          </div>
        </c:when>
        <c:otherwise>
          <div class="ms-auto d-flex gap-2">
            <a class="btn btn-sm btn-outline-dark" href="${ctx}/login">로그인</a>
            <a class="btn btn-sm btn-fr" href="${ctx}/signup">회원가입</a>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </div>
</nav>

<main class="container pb-5">

  <%-- Flash message: shown once. A session message is removed after it is displayed. --%>
  <c:if test="${not empty flashMessage}">
    <div class="alert alert-${flashType} alert-dismissible fade show fr-flash" role="alert">
      <c:out value="${flashMessage}"/>
      <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="닫기"></button>
    </div>
    <c:remove var="flashMessage" scope="session"/>
    <c:remove var="flashType" scope="session"/>
  </c:if>
