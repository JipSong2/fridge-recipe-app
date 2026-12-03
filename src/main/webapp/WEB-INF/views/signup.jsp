<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="회원가입"/>
</jsp:include>

<div class="row justify-content-center">
  <div class="col-md-7 col-lg-6">
    <div class="card shadow-sm">
      <div class="card-body p-4">
        <h1 class="h4 text-center mb-4">회원가입</h1>

        <form method="post" action="${pageContext.request.contextPath}/signup">
          <div class="mb-3">
            <label for="username" class="form-label">아이디</label>
            <div class="input-group">
              <input type="text" class="form-control" id="username" name="username"
                     value="<c:out value='${param.username}'/>" maxlength="20"
                     pattern="[A-Za-z0-9]{4,20}" title="영문·숫자 4~20자" required autofocus>
              <button type="button" class="btn btn-outline-secondary" id="btnCheckUsername">중복 확인</button>
            </div>
            <div class="form-text" id="usernameResult">영문·숫자 4~20자</div>
          </div>

          <div class="mb-3">
            <label for="password" class="form-label">비밀번호</label>
            <input type="password" class="form-control" id="password" name="password" minlength="8" required>
            <div class="form-text">8자 이상</div>
          </div>

          <div class="mb-3">
            <label for="passwordConfirm" class="form-label">비밀번호 확인</label>
            <input type="password" class="form-control" id="passwordConfirm" name="passwordConfirm" minlength="8" required>
          </div>

          <div class="mb-4">
            <label for="nickname" class="form-label">닉네임</label>
            <input type="text" class="form-control" id="nickname" name="nickname"
                   value="<c:out value='${param.nickname}'/>" minlength="2" maxlength="20" required>
            <div class="form-text">2~20자 (다른 회원과 같아도 됩니다)</div>
          </div>

          <button type="submit" class="btn btn-fr w-100">가입하기</button>
        </form>

        <p class="text-center text-muted small mt-4 mb-0">
          이미 회원이신가요? <a href="${pageContext.request.contextPath}/login">로그인</a>
        </p>
      </div>
    </div>
  </div>
</div>

<%-- Username duplicate check: asks the server (GET /signup/check) and shows the answer.
     Note: do not use JavaScript template literals here, because ${...} would be read as JSP EL. --%>
<script>
(function () {
  var ctx = '${pageContext.request.contextPath}';
  var input = document.getElementById('username');
  var button = document.getElementById('btnCheckUsername');
  var result = document.getElementById('usernameResult');

  button.addEventListener('click', function () {
    fetch(ctx + '/signup/check?username=' + encodeURIComponent(input.value.trim()))
      .then(function (res) { return res.json(); })
      .then(function (data) {
        result.textContent = data.message;
        result.className = 'form-text ' + (data.available ? 'text-success' : 'text-danger');
      })
      .catch(function () {
        result.textContent = '확인 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.';
        result.className = 'form-text text-danger';
      });
  });

  input.addEventListener('input', function () {
    result.textContent = '영문·숫자 4~20자';
    result.className = 'form-text';
  });
})();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
