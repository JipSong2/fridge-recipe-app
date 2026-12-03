<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="${recipe.name}"/>
</jsp:include>

<c:url var="noImage" value="/images/no-image.svg"/>

<div class="mb-3">
  <a class="btn btn-sm btn-outline-secondary" href="<c:out value='${backUrl}'/>">← 목록으로</a>
</div>

<%-- ===== Summary: image, name, calories, match rate ===== --%>
<div class="card shadow-sm mb-3">
  <div class="row g-0">
    <div class="col-md-4">
      <img class="fr-detail-img" alt=""
           src="<c:out value='${empty recipe.thumbnailUrl ? noImage : recipe.thumbnailUrl}'/>"
           onerror="this.onerror=null;this.src='${noImage}';">
    </div>
    <div class="col-md-8">
      <div class="card-body p-4">
        <h1 class="h3 mb-2"><c:out value="${recipe.name}"/></h1>
        <div class="mb-3">
          <c:if test="${not empty recipe.category}"><span class="badge text-bg-light border"><c:out value="${recipe.category}"/></span></c:if>
          <c:if test="${not empty recipe.cookingMethod}"><span class="badge text-bg-light border"><c:out value="${recipe.cookingMethod}"/></span></c:if>
          <span class="badge text-bg-light border"><c:out value="${recipe.calories}"/> kcal</span>
        </div>

        <c:choose>
          <c:when test="${recipe.requiredCount > 0}">
            <div class="mb-1">
              매칭률 <strong><c:out value="${recipe.matchRate}"/>%</strong>
              <span class="text-muted small">(보유 <c:out value="${recipe.ownedIngredients.size()}"/> / 필수 <c:out value="${recipe.requiredCount}"/>)</span>
            </div>
            <div class="progress mb-2" role="progressbar" aria-label="매칭률"
                 aria-valuenow="${recipe.matchRate}" aria-valuemin="0" aria-valuemax="100">
              <div class="progress-bar ${recipe.matchRate >= 80 ? 'fr-bar-high' : (recipe.matchRate >= 50 ? 'fr-bar-mid' : 'fr-bar-low')}"
                   style="width: ${recipe.matchRate}%"></div>
            </div>
            <c:if test="${empty recipe.missingIngredients}">
              <div class="text-success fw-semibold">필요한 재료를 모두 가지고 있어요!</div>
            </c:if>
          </c:when>
          <c:otherwise>
            <div class="text-muted">재료 정보가 없는 레시피예요.</div>
          </c:otherwise>
        </c:choose>

        <c:if test="${emptyFridge}">
          <div class="alert alert-info py-2 mt-3 mb-0 small">
            냉장고가 비어 있어서 모든 재료가 부족으로 표시돼요.
            <a href="${pageContext.request.contextPath}/fridge">내 냉장고에 재료 넣기</a>
          </div>
        </c:if>

        <div class="mt-3">
          <jsp:include page="/WEB-INF/views/common/favorite-button.jsp">
            <jsp:param name="recipeId" value="${recipe.recipeId}"/>
            <jsp:param name="favorite" value="${favorite}"/>
            <jsp:param name="returnTo" value="${currentUrl}"/>
          </jsp:include>
        </div>
      </div>
    </div>
  </div>
</div>

<%-- ===== Ingredients: owned (green) / missing (gray) / basic seasonings assumed (dashed) ===== --%>
<div class="card shadow-sm mb-3">
  <div class="card-body p-4">
    <h2 class="h5 mb-3">재료</h2>

    <c:if test="${not empty recipe.ownedIngredients}">
      <div class="mb-3">
        <div class="small text-muted mb-1">보유한 재료 (<c:out value="${recipe.ownedIngredients.size()}"/>)</div>
        <c:forEach var="name" items="${recipe.ownedIngredients}">
          <span class="badge rounded-pill fr-chip fr-chip-own"><c:out value="${name}"/></span>
        </c:forEach>
      </div>
    </c:if>

    <c:if test="${not empty recipe.missingIngredients}">
      <div class="mb-3">
        <div class="small text-muted mb-1">부족한 재료 (<c:out value="${recipe.missingIngredients.size()}"/>)</div>
        <c:forEach var="name" items="${recipe.missingIngredients}">
          <span class="badge rounded-pill fr-chip fr-chip-miss"><c:out value="${name}"/></span>
        </c:forEach>
      </div>
    </c:if>

    <c:if test="${not empty recipe.assumedBasicIngredients}">
      <div class="mb-3">
        <div class="small text-muted mb-1">기본 양념 · 있다고 가정 (<c:out value="${recipe.assumedBasicIngredients.size()}"/>)</div>
        <c:forEach var="name" items="${recipe.assumedBasicIngredients}">
          <span class="badge rounded-pill fr-chip fr-chip-basic"><c:out value="${name}"/></span>
        </c:forEach>
      </div>
    </c:if>

    <c:if test="${empty recipe.ingredients}">
      <p class="text-muted mb-0">이 레시피에는 재료 정보가 없어요.</p>
    </c:if>

    <c:if test="${not empty recipe.ingredientsRaw}">
      <details class="mt-3">
        <summary class="small text-muted">재료 원문 보기</summary>
        <pre class="fr-raw small mb-0 mt-2"><c:out value="${recipe.ingredientsRaw}"/></pre>
      </details>
    </c:if>

    <c:if test="${not assumeBasic}">
      <p class="small text-muted mt-3 mb-0">기본 양념도 필수 재료로 계산하고 있어요. (맞춤 추천 화면에서 체크를 바꿀 수 있어요.)</p>
    </c:if>
  </div>
</div>

<%-- ===== Cooking steps: the screen numbers them (1단계, 2단계, ...) ===== --%>
<div class="card shadow-sm">
  <div class="card-body p-4">
    <h2 class="h5 mb-3">조리 순서</h2>
    <c:choose>
      <c:when test="${empty recipe.manualStepList}">
        <p class="text-muted mb-0">조리 순서 정보가 없어요.</p>
      </c:when>
      <c:otherwise>
        <ol class="fr-steps mb-0">
          <c:forEach var="step" items="${recipe.manualStepList}">
            <li><c:out value="${step}"/></li>
          </c:forEach>
        </ol>
      </c:otherwise>
    </c:choose>
  </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
