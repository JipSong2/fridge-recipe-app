<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="로그인"/>
</jsp:include>

<div class="row justify-content-center">
  <div class="col-md-6 col-lg-5">
    <div class="card shadow-sm">
      <div class="card-body p-4">
        <h1 class="h4 text-center mb-4">로그인</h1>

        <form method="post" action="${pageContext.request.contextPath}/login">
          <div class="mb-3">
            <label for="username" class="form-label">아이디</label>
            <input type="text" class="form-control" id="username" name="username"
                   value="<c:out value='${param.username}'/>" maxlength="20" required autofocus>
          </div>
          <div class="mb-4">
            <label for="password" class="form-label">비밀번호</label>
            <input type="password" class="form-control" id="password" name="password" required>
          </div>
          <button type="submit" class="btn btn-fr w-100">로그인</button>
        </form>

        <p class="text-center text-muted small mt-4 mb-0">
          아직 회원이 아니신가요? <a href="${pageContext.request.contextPath}/signup">회원가입</a>
        </p>
      </div>
    </div>
  </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
