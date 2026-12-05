<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="내 냉장고"/>
</jsp:include>

<%-- Add form and quick tags --%>
<div class="card shadow-sm mb-4">
  <div class="card-body p-4">
    <h1 class="h4 mb-3">🧊 내 냉장고</h1>

    <form method="post" action="${pageContext.request.contextPath}/fridge" class="row g-2">
      <input type="hidden" name="action" value="add">
      <div class="col">
        <input type="text" class="form-control" name="name" maxlength="40"
               placeholder="재료 이름 (예: 계란)" required autofocus>
      </div>
      <div class="col-auto">
        <button type="submit" class="btn btn-fr">추가</button>
      </div>
    </form>
    <div class="form-text">한글·영문·숫자로 1~20자. 띄어쓰기는 자동으로 없어져요. (예: "다진 마늘" → 다진마늘)</div>

    <hr>

    <div class="d-flex flex-wrap align-items-center gap-2">
      <span class="text-muted small me-1">빠른 추가</span>
      <c:forEach var="tag" items="${quickTags}">
        <form method="post" action="${pageContext.request.contextPath}/fridge" class="m-0">
          <input type="hidden" name="action" value="add">
          <input type="hidden" name="name" value="<c:out value='${tag}'/>">
          <c:choose>
            <c:when test="${ownedNames.contains(tag)}">
              <button type="submit" class="btn btn-sm btn-outline-secondary" disabled>✓ <c:out value="${tag}"/></button>
            </c:when>
            <c:otherwise>
              <button type="submit" class="btn btn-sm btn-outline-warning">+ <c:out value="${tag}"/></button>
            </c:otherwise>
          </c:choose>
        </form>
      </c:forEach>
    </div>
  </div>
</div>

<%-- The ingredients the member has --%>
<div class="card shadow-sm">
  <div class="card-body p-4">
    <h2 class="h5 mb-3">
      보유 재료 <span class="badge text-bg-warning"><c:out value="${items.size()}"/></span>
    </h2>

    <c:choose>
      <c:when test="${empty items}">
        <p class="text-muted mb-0">아직 재료가 없어요. 위에서 재료를 추가하거나 빠른 추가 버튼을 눌러 보세요.</p>
      </c:when>
      <c:otherwise>
        <%-- One form around the list: the check boxes (name="ids") belong to "delete selected".
             The single "삭제" buttons use formaction, so they need no form of their own. --%>
        <form method="post" action="${pageContext.request.contextPath}/fridge">
          <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
            <div class="form-check m-0">
              <input class="form-check-input" type="checkbox" id="checkAll">
              <label class="form-check-label small" for="checkAll">전체 선택</label>
            </div>
            <div class="d-flex gap-2">
              <button type="submit" name="action" value="deleteSelected" id="btnDeleteSelected"
                      class="btn btn-sm btn-outline-danger" disabled>선택 삭제</button>
              <button type="submit" name="action" value="deleteAll" class="btn btn-sm btn-danger"
                      onclick="return confirm('재료 ${items.size()}개를 모두 삭제할까요?');">전체 삭제</button>
            </div>
          </div>

          <ul class="list-group list-group-flush">
            <c:forEach var="item" items="${items}">
              <li class="list-group-item d-flex justify-content-between align-items-center px-0">
                <label class="d-flex align-items-center gap-2 m-0 flex-grow-1" style="cursor: pointer;">
                  <input class="form-check-input fr-check m-0" type="checkbox" name="ids" value="${item.fridgeId}">
                  <span>
                    <strong><c:out value="${item.ingredientName}"/></strong>
                    <small class="text-muted ms-2"><fmt:formatDate value="${item.regDate}" pattern="yyyy-MM-dd"/> 등록</small>
                  </span>
                </label>
                <button type="submit" class="btn btn-sm btn-outline-danger"
                        formaction="${pageContext.request.contextPath}/fridge?action=delete&amp;id=${item.fridgeId}">삭제</button>
              </li>
            </c:forEach>
          </ul>
        </form>

        <%-- "전체 선택" and the "선택 삭제" button (enabled only while something is checked).
             Note: no JavaScript template literals here, ${...} would be read as JSP EL. --%>
        <script>
        (function () {
          var checkAll = document.getElementById('checkAll');
          var deleteButton = document.getElementById('btnDeleteSelected');
          var boxes = document.querySelectorAll('.fr-check');
          function refresh() {
            var checked = 0;
            boxes.forEach(function (box) { if (box.checked) { checked++; } });
            deleteButton.disabled = (checked === 0);
            deleteButton.textContent = checked > 0 ? '선택 삭제 (' + checked + ')' : '선택 삭제';
            checkAll.checked = (boxes.length > 0 && checked === boxes.length);
          }
          checkAll.addEventListener('change', function () {
            boxes.forEach(function (box) { box.checked = checkAll.checked; });
            refresh();
          });
          boxes.forEach(function (box) { box.addEventListener('change', refresh); });
        })();
        </script>
      </c:otherwise>
    </c:choose>
  </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
