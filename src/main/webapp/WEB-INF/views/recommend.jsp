<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="맞춤 추천"/>
</jsp:include>

<c:url var="noImage" value="/images/no-image.svg"/>

<h1 class="h4 mb-3">🍳 내 냉장고로 만들 수 있는 요리</h1>

<%-- ===== Filter form (GET): the same conditions are kept in the page buttons ===== --%>
<div class="card shadow-sm mb-3">
  <div class="card-body">
    <form method="get" action="${pageContext.request.contextPath}/recommend" class="row g-2 align-items-end">
      <input type="hidden" name="filtered" value="1">

      <div class="col-12 col-md-4">
        <label for="keyword" class="form-label small mb-1">요리명 검색</label>
        <input type="text" class="form-control" id="keyword" name="keyword" maxlength="50"
               value="<c:out value='${keyword}'/>" placeholder="예: 두부">
      </div>

      <div class="col-6 col-md-2">
        <label for="category" class="form-label small mb-1">요리 종류</label>
        <select class="form-select" id="category" name="category">
          <option value="">전체</option>
          <c:forEach var="item" items="${categories}">
            <option value="<c:out value='${item}'/>" ${item == category ? 'selected' : ''}><c:out value="${item}"/></option>
          </c:forEach>
        </select>
      </div>

      <div class="col-6 col-md-2">
        <label for="cookingMethod" class="form-label small mb-1">조리 방법</label>
        <select class="form-select" id="cookingMethod" name="cookingMethod">
          <option value="">전체</option>
          <c:forEach var="item" items="${cookingMethods}">
            <option value="<c:out value='${item}'/>" ${item == cookingMethod ? 'selected' : ''}><c:out value="${item}"/></option>
          </c:forEach>
        </select>
      </div>

      <div class="col-6 col-md-2">
        <label for="sort" class="form-label small mb-1">정렬</label>
        <select class="form-select" id="sort" name="sort">
          <option value="match" ${sort == 'match' ? 'selected' : ''}>매칭률 높은순</option>
          <option value="calorie" ${sort == 'calorie' ? 'selected' : ''}>칼로리 낮은순</option>
        </select>
      </div>

      <div class="col-6 col-md-2">
        <label for="minRate" class="form-label small mb-1">최소 매칭률</label>
        <select class="form-select" id="minRate" name="minRate">
          <option value="0" ${minRate == 0 ? 'selected' : ''}>제한 없음</option>
          <option value="30" ${minRate == 30 ? 'selected' : ''}>30% 이상</option>
          <option value="50" ${minRate == 50 ? 'selected' : ''}>50% 이상</option>
          <option value="70" ${minRate == 70 ? 'selected' : ''}>70% 이상</option>
          <option value="100" ${minRate == 100 ? 'selected' : ''}>100% (다 있는 것만)</option>
        </select>
      </div>

      <div class="col-12 col-md-8">
        <div class="form-check">
          <input class="form-check-input" type="checkbox" id="assumeBasic" name="assumeBasic" ${assumeBasic ? 'checked' : ''}>
          <label class="form-check-label" for="assumeBasic">
            기본 양념은 있다고 가정 <span class="text-muted small">(소금, 간장, 설탕, 참기름 등은 재료에서 뺍니다)</span>
          </label>
        </div>
      </div>
      <div class="col-12 col-md-4 text-md-end">
        <button type="submit" class="btn btn-fr px-4">검색</button>
      </div>
    </form>
  </div>
</div>

<c:choose>

  <%-- ===== Nothing synchronized yet ===== --%>
  <c:when test="${noRecipes}">
    <div class="alert alert-warning">
      레시피 데이터가 없습니다. 상단 [API 데이터 동기화] 버튼을 눌러 주세요.
    </div>
  </c:when>

  <%-- ===== Empty fridge ===== --%>
  <c:when test="${emptyFridge}">
    <div class="alert alert-info d-flex justify-content-between align-items-center flex-wrap gap-2">
      <span>냉장고에 재료를 먼저 등록해 주세요. 재료가 있어야 만들 수 있는 요리를 찾아 드려요.</span>
      <a class="btn btn-fr btn-sm" href="${pageContext.request.contextPath}/fridge">내 냉장고로 이동</a>
    </div>
  </c:when>

  <c:otherwise>

    <%-- ===== Page buttons URL: all conditions except the page number ===== --%>
    <c:url var="baseUrl" value="/recommend">
      <c:param name="keyword" value="${keyword}"/>
      <c:param name="category" value="${category}"/>
      <c:param name="cookingMethod" value="${cookingMethod}"/>
      <c:param name="sort" value="${sort}"/>
      <c:param name="minRate" value="${minRate}"/>
    </c:url>

    <c:choose>
      <c:when test="${result.totalCount == 0}">
        <div class="alert alert-secondary">
          조건에 맞는 레시피가 없어요. 검색어나 필터를 줄이거나, 냉장고에 재료를 더 추가해 보세요.
        </div>
      </c:when>

      <c:otherwise>
        <p class="text-muted small mb-2">
          조건에 맞는 레시피 <strong><c:out value="${result.totalCount}"/></strong>개
          (<c:out value="${result.page}"/> / <c:out value="${result.totalPages}"/> 페이지)
        </p>

        <div class="row row-cols-1 row-cols-md-2 g-3">
          <c:forEach var="recipe" items="${result.recipes}">
            <div class="col">
              <div class="card h-100 shadow-sm">
                <div class="row g-0 h-100">
                  <div class="col-4">
                    <img class="fr-thumb" alt=""
                         src="<c:out value='${empty recipe.thumbnailUrl ? noImage : recipe.thumbnailUrl}'/>"
                         onerror="this.onerror=null;this.src='${noImage}';">
                  </div>
                  <div class="col-8">
                    <div class="card-body py-2 px-3 d-flex flex-column h-100">
                      <h2 class="h6 mb-1"><c:out value="${recipe.name}"/></h2>
                      <div class="mb-2">
                        <c:if test="${not empty recipe.category}"><span class="badge text-bg-light border"><c:out value="${recipe.category}"/></span></c:if>
                        <c:if test="${not empty recipe.cookingMethod}"><span class="badge text-bg-light border"><c:out value="${recipe.cookingMethod}"/></span></c:if>
                        <span class="badge text-bg-light border"><c:out value="${recipe.calories}"/> kcal</span>
                      </div>

                      <%-- Match rate bar: green 80%+, yellow 50%+, gray below --%>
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

                      <div class="mt-auto d-flex gap-2">
                        <%-- The current list address is passed on, so "back to the list" returns to the same page. --%>
                        <c:url var="detailUrl" value="/detail">
                          <c:param name="id" value="${recipe.recipeId}"/>
                          <c:param name="returnUrl" value="${currentUrl}"/>
                        </c:url>
                        <a class="btn btn-sm btn-fr" href="<c:out value='${detailUrl}'/>">상세 보기</a>
                        <jsp:include page="/WEB-INF/views/common/favorite-button.jsp">
                          <jsp:param name="recipeId" value="${recipe.recipeId}"/>
                          <jsp:param name="favorite" value="${favoriteIds.contains(recipe.recipeId)}"/>
                          <jsp:param name="returnTo" value="${currentUrl}"/>
                        </jsp:include>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </c:forEach>
        </div>

        <%-- ===== [Previous] [numbers] [Next] ===== --%>
        <nav class="mt-4" aria-label="페이지 이동">
          <ul class="pagination justify-content-center flex-wrap">
            <li class="page-item ${result.page <= 1 ? 'disabled' : ''}">
              <a class="page-link" href="<c:out value='${baseUrl}'/>&amp;page=${result.page - 1}">이전</a>
            </li>
            <c:forEach var="n" begin="${result.firstPage}" end="${result.lastPage}">
              <li class="page-item ${n == result.page ? 'active' : ''}">
                <a class="page-link" href="<c:out value='${baseUrl}'/>&amp;page=${n}">${n}</a>
              </li>
            </c:forEach>
            <li class="page-item ${result.page >= result.totalPages ? 'disabled' : ''}">
              <a class="page-link" href="<c:out value='${baseUrl}'/>&amp;page=${result.page + 1}">다음</a>
            </li>
          </ul>
        </nav>
      </c:otherwise>
    </c:choose>

  </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
