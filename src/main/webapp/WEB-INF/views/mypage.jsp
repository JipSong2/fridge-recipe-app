<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="마이페이지"/>
</jsp:include>

<div class="row justify-content-center">
  <div class="col-lg-7">

    <h1 class="h4 mb-3">👤 마이페이지</h1>

    <%-- ===== Account information and nickname ===== --%>
    <div class="card shadow-sm mb-3">
      <div class="card-body p-4">
        <h2 class="h5 mb-3">내 정보</h2>

        <div class="mb-3">
          <label class="form-label small mb-1">아이디</label>
          <input type="text" class="form-control" value="<c:out value='${account.username}'/>" disabled>
          <div class="form-text">아이디는 바꿀 수 없어요.</div>
        </div>

        <c:if test="${not empty account.createdAt}">
          <p class="text-muted small">가입일: <fmt:formatDate value="${account.createdAt}" pattern="yyyy-MM-dd"/></p>
        </c:if>

        <form method="post" action="${pageContext.request.contextPath}/mypage">
          <input type="hidden" name="action" value="updateNickname">
          <label for="nickname" class="form-label small mb-1">닉네임</label>
          <div class="input-group">
            <input type="text" class="form-control" id="nickname" name="nickname"
                   value="<c:out value='${account.nickname}'/>" minlength="2" maxlength="20" required>
            <button type="submit" class="btn btn-fr">닉네임 변경</button>
          </div>
          <div class="form-text">2~20자 (다른 회원과 같아도 됩니다)</div>
        </form>
      </div>
    </div>

    <%-- ===== Password ===== --%>
    <div class="card shadow-sm mb-3">
      <div class="card-body p-4">
        <h2 class="h5 mb-3">비밀번호 변경</h2>
        <form method="post" action="${pageContext.request.contextPath}/mypage">
          <input type="hidden" name="action" value="changePassword">

          <div class="mb-3">
            <label for="currentPassword" class="form-label small mb-1">현재 비밀번호</label>
            <input type="password" class="form-control" id="currentPassword" name="currentPassword"
                   autocomplete="current-password" required>
          </div>
          <div class="mb-3">
            <label for="newPassword" class="form-label small mb-1">새 비밀번호</label>
            <input type="password" class="form-control" id="newPassword" name="newPassword"
                   minlength="8" autocomplete="new-password" required>
            <div class="form-text">8자 이상</div>
          </div>
          <div class="mb-3">
            <label for="newPasswordConfirm" class="form-label small mb-1">새 비밀번호 확인</label>
            <input type="password" class="form-control" id="newPasswordConfirm" name="newPasswordConfirm"
                   minlength="8" autocomplete="new-password" required>
          </div>
          <button type="submit" class="btn btn-fr">비밀번호 변경</button>
        </form>
      </div>
    </div>

    <%-- ===== Withdraw ===== --%>
    <div class="card shadow-sm border-danger-subtle">
      <div class="card-body p-4">
        <h2 class="h5 text-danger mb-2">회원 탈퇴</h2>
        <p class="text-muted small">
          탈퇴하면 계정과 함께 <strong>내 냉장고 재료, 즐겨찾기, 메모가 모두 삭제</strong>되고 되돌릴 수 없어요.
        </p>
        <form method="post" action="${pageContext.request.contextPath}/mypage"
              onsubmit="return confirm('정말 탈퇴할까요? 냉장고 재료와 즐겨찾기가 모두 삭제되고 되돌릴 수 없어요.');">
          <input type="hidden" name="action" value="withdraw">
          <label for="withdrawPassword" class="form-label small mb-1">비밀번호 확인</label>
          <div class="input-group">
            <input type="password" class="form-control" id="withdrawPassword" name="password"
                   autocomplete="current-password" placeholder="현재 비밀번호" required>
            <button type="submit" class="btn btn-outline-danger">회원 탈퇴</button>
          </div>
        </form>
      </div>
    </div>

  </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
