<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
  <jsp:param name="title" value="즐겨찾기"/>
</jsp:include>

<c:url var="noImage" value="/images/no-image.svg"/>

<h1 class="h4 mb-3">
  ⭐ 내 레시피 북 <span class="badge text-bg-warning"><c:out value="${favorites.size()}"/></span>
</h1>

<c:choose>
  <c:when test="${empty favorites}">
    <div class="alert alert-info d-flex justify-content-between align-items-center flex-wrap gap-2">
      <span>아직 즐겨찾기한 레시피가 없어요. 맞춤 추천에서 마음에 드는 레시피를 즐겨찾기에 추가해 보세요.</span>
      <a class="btn btn-fr btn-sm" href="${pageContext.request.contextPath}/recommend">맞춤 추천 보러 가기</a>
    </div>
  </c:when>

  <c:otherwise>
    <div class="row row-cols-1 g-3">
      <c:forEach var="fav" items="${favorites}">
        <div class="col">
          <div class="card shadow-sm">
            <div class="row g-0">
              <div class="col-4 col-md-3">
                <img class="fr-thumb" alt=""
                     src="<c:out value='${empty fav.recipe.thumbnailUrl ? noImage : fav.recipe.thumbnailUrl}'/>"
                     onerror="this.onerror=null;this.src='${noImage}';">
              </div>
              <div class="col-8 col-md-9">
                <div class="card-body py-3 px-3">

                  <%-- Title: link to the detail page; "back" returns to this list --%>
                  <c:url var="detailUrl" value="/detail">
                    <c:param name="id" value="${fav.recipeId}"/>
                    <c:param name="returnUrl" value="${pageContext.request.contextPath}/favorite"/>
                  </c:url>
                  <h2 class="h6 mb-1"><a class="text-decoration-none" href="<c:out value='${detailUrl}'/>"><c:out value="${fav.recipe.name}"/></a></h2>
                  <div class="mb-2">
                    <c:if test="${not empty fav.recipe.category}"><span class="badge text-bg-light border"><c:out value="${fav.recipe.category}"/></span></c:if>
                    <c:if test="${not empty fav.recipe.cookingMethod}"><span class="badge text-bg-light border"><c:out value="${fav.recipe.cookingMethod}"/></span></c:if>
                    <span class="badge text-bg-light border"><c:out value="${fav.recipe.calories}"/> kcal</span>
                    <span class="text-muted small ms-1"><fmt:formatDate value="${fav.savedAt}" pattern="yyyy-MM-dd"/> 저장</span>
                  </div>

                  <%-- Memo: one line, 300 characters. Save / delete the memo only. --%>
                  <form method="post" action="${pageContext.request.contextPath}/favorite" class="mb-2">
                    <input type="hidden" name="recipeId" value="${fav.recipeId}">
                    <div class="input-group input-group-sm">
                      <span class="input-group-text">메모</span>
                      <input type="text" class="form-control" name="memo" maxlength="300"
                             placeholder="나만의 대체 재료나 요리 팁을 적어 보세요 (300자 이내)"
                             value="<c:out value='${fav.memo}'/>">
                      <button type="submit" name="action" value="saveMemo" class="btn btn-fr">메모 저장</button>
                      <c:if test="${not empty fav.memo}">
                        <button type="submit" name="action" value="deleteMemo" class="btn btn-outline-secondary"
                                onclick="return confirm('메모를 삭제할까요? (즐겨찾기는 그대로 남아요)');">메모 삭제</button>
                      </c:if>
                    </div>
                  </form>

                  <%-- Remove the favorite (and its memo) --%>
                  <form method="post" action="${pageContext.request.contextPath}/favorite" class="m-0 text-end"
                        onsubmit="return confirm('즐겨찾기에서 뺄까요? 작성한 메모도 함께 삭제돼요.');">
                    <input type="hidden" name="action" value="remove">
                    <input type="hidden" name="recipeId" value="${fav.recipeId}">
                    <input type="hidden" name="returnUrl" value="${pageContext.request.contextPath}/favorite">
                    <button type="submit" class="btn btn-sm btn-outline-danger">즐겨찾기 삭제</button>
                  </form>
                </div>
              </div>
            </div>
          </div>
        </div>
      </c:forEach>
    </div>
  </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
