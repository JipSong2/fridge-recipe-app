<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="대시보드"/>
</jsp:include>

<c:url var="noImage" value="/images/no-image.svg"/>

<%-- ===== Greeting and shortcuts ===== --%>
<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
  <div>
    <h1 class="h4 mb-0">안녕하세요, <c:out value="${sessionScope.loginUser.nickname}"/>님! 👋</h1>
    <div class="text-muted small">냉장고 속 재료로 오늘은 뭘 만들어 볼까요?</div>
  </div>
  <div class="d-flex gap-2">
    <a class="btn btn-fr" href="${pageContext.request.contextPath}/recommend">맞춤 추천 보기</a>
    <a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/fridge">내 냉장고</a>
  </div>
</div>

<c:if test="${noRecipes}">
  <div class="alert alert-warning">
    레시피 데이터가 없습니다. 상단 [API 데이터 동기화] 버튼을 눌러 주세요.
  </div>
</c:if>

<%-- ===== Four numbers ===== --%>
<div class="row g-3 mb-3">
  <div class="col-6 col-md-3">
    <div class="card shadow-sm h-100"><div class="card-body">
      <div class="fr-stat-label">전체 레시피</div>
      <div class="fr-stat-number"><c:out value="${stats.totalRecipes}"/><span class="fr-stat-unit">건</span></div>
    </div></div>
  </div>
  <div class="col-6 col-md-3">
    <div class="card shadow-sm h-100"><div class="card-body">
      <div class="fr-stat-label">평균 칼로리</div>
      <div class="fr-stat-number">
        <c:choose>
          <c:when test="${stats.averageCalories > 0}"><c:out value="${stats.averageCalories}"/><span class="fr-stat-unit">kcal</span></c:when>
          <c:otherwise>-</c:otherwise>
        </c:choose>
      </div>
      <div class="text-muted small">칼로리 정보가 있는 레시피 기준</div>
    </div></div>
  </div>
  <div class="col-6 col-md-3">
    <div class="card shadow-sm h-100"><div class="card-body">
      <div class="fr-stat-label">내 냉장고 재료</div>
      <div class="fr-stat-number"><c:out value="${stats.fridgeCount}"/><span class="fr-stat-unit">개</span></div>
    </div></div>
  </div>
  <div class="col-6 col-md-3">
    <div class="card shadow-sm h-100"><div class="card-body">
      <div class="fr-stat-label">내 즐겨찾기</div>
      <div class="fr-stat-number"><c:out value="${stats.favoriteCount}"/><span class="fr-stat-unit">개</span></div>
    </div></div>
  </div>
</div>

<%-- ===== Preview: the 3 best recipes ===== --%>
<c:if test="${not noRecipes}">
  <div class="d-flex justify-content-between align-items-center mb-2">
    <h2 class="h5 mb-0">🍳 지금 만들기 좋은 요리 TOP 3</h2>
    <a class="small" href="${pageContext.request.contextPath}/recommend">더 보기 →</a>
  </div>

  <c:choose>
    <c:when test="${emptyFridge}">
      <div class="alert alert-info d-flex justify-content-between align-items-center flex-wrap gap-2">
        <span>냉장고에 재료를 등록하면 만들 수 있는 요리를 추천해 드려요.</span>
        <a class="btn btn-fr btn-sm" href="${pageContext.request.contextPath}/fridge">내 냉장고로 이동</a>
      </div>
    </c:when>

    <c:when test="${empty topRecipes}">
      <div class="alert alert-secondary">
        냉장고 재료와 맞는 레시피가 아직 없어요. 재료를 더 추가해 보세요.
      </div>
    </c:when>

    <c:otherwise>
      <div class="row row-cols-1 row-cols-md-3 g-3 mb-4">
        <c:forEach var="recipe" items="${topRecipes}">
          <div class="col">
            <div class="card h-100 shadow-sm">
              <img class="fr-thumb-top" alt=""
                   src="<c:out value='${empty recipe.thumbnailUrl ? noImage : recipe.thumbnailUrl}'/>"
                   onerror="this.onerror=null;this.src='${noImage}';">
              <div class="card-body d-flex flex-column">
                <h3 class="h6 mb-1"><c:out value="${recipe.name}"/></h3>
                <div class="small mb-1">
                  매칭률 <strong><c:out value="${recipe.matchRate}"/>%</strong>
                  <span class="text-muted">(보유 <c:out value="${recipe.ownedIngredients.size()}"/> / 필수 <c:out value="${recipe.requiredCount}"/>)</span>
                </div>
                <div class="progress mb-2" role="progressbar" aria-label="매칭률"
                     aria-valuenow="${recipe.matchRate}" aria-valuemin="0" aria-valuemax="100">
                  <div class="progress-bar ${recipe.matchRate >= 80 ? 'fr-bar-high' : (recipe.matchRate >= 50 ? 'fr-bar-mid' : 'fr-bar-low')}"
                       style="width: ${recipe.matchRate}%"></div>
                </div>
                <div class="small mb-2">
                  <c:choose>
                    <c:when test="${empty recipe.missingIngredients}">
                      <span class="text-success fw-semibold">필요한 재료를 모두 가지고 있어요!</span>
                    </c:when>
                    <c:otherwise>
                      <span class="text-muted">부족한 재료:</span>
                      <c:forEach var="missing" items="${recipe.missingIngredients}" varStatus="st">
                        <c:out value="${missing}"/><c:if test="${!st.last}">, </c:if>
                      </c:forEach>
                    </c:otherwise>
                  </c:choose>
                </div>
                <div class="mt-auto">
                  <%-- "back" from the detail page returns to the dashboard --%>
                  <c:url var="detailUrl" value="/detail">
                    <c:param name="id" value="${recipe.recipeId}"/>
                    <c:param name="returnUrl" value="${currentUrl}"/>
                  </c:url>
                  <a class="btn btn-sm btn-fr" href="<c:out value='${detailUrl}'/>">상세 보기</a>
                </div>
              </div>
            </div>
          </div>
        </c:forEach>
      </div>
    </c:otherwise>
  </c:choose>

  <%-- ===== Distribution of the recipes ===== --%>
  <div class="row g-3">
    <div class="col-md-6">
      <div class="card shadow-sm h-100"><div class="card-body">
        <h2 class="h6 mb-3">요리 종류별 레시피</h2>
        <c:forEach var="item" items="${stats.byCategory}">
          <div class="mb-2">
            <div class="d-flex justify-content-between small">
              <span><c:out value="${item.label}"/></span>
              <span class="text-muted"><c:out value="${item.count}"/>건 · <c:out value="${item.percent}"/>%</span>
            </div>
            <div class="progress" role="progressbar" aria-label="<c:out value='${item.label}'/>"
                 aria-valuenow="${item.percent}" aria-valuemin="0" aria-valuemax="100">
              <div class="progress-bar fr-bar-high" style="width: ${item.percent}%"></div>
            </div>
          </div>
        </c:forEach>
      </div></div>
    </div>

    <div class="col-md-6">
      <div class="card shadow-sm h-100"><div class="card-body">
        <h2 class="h6 mb-3">조리 방법별 레시피</h2>
        <c:forEach var="item" items="${stats.byCookingMethod}">
          <div class="mb-2">
            <div class="d-flex justify-content-between small">
              <span><c:out value="${item.label}"/></span>
              <span class="text-muted"><c:out value="${item.count}"/>건 · <c:out value="${item.percent}"/>%</span>
            </div>
            <div class="progress" role="progressbar" aria-label="<c:out value='${item.label}'/>"
                 aria-valuenow="${item.percent}" aria-valuemin="0" aria-valuemax="100">
              <div class="progress-bar fr-bar-mid" style="width: ${item.percent}%"></div>
            </div>
          </div>
        </c:forEach>
      </div></div>
    </div>
  </div>
</c:if>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
