<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- The favorite button used on the list and detail pages.
     Parameters (jsp:param): recipeId, favorite ("true" = already a favorite), returnTo (where to come back to).
     Not a favorite yet: "☆ 즐겨찾기 추가" (light).  Already a favorite: "★ 즐겨찾기 해제" (filled), asks first. --%>
<c:set var="isFavorite" value="${param.favorite == 'true'}"/>
<form method="post" action="${pageContext.request.contextPath}/favorite" class="m-0"
      <c:if test="${isFavorite}">onsubmit="return confirm('즐겨찾기에서 뺄까요? 작성한 메모도 함께 삭제돼요.');"</c:if>>
  <input type="hidden" name="action" value="${isFavorite ? 'remove' : 'add'}">
  <input type="hidden" name="recipeId" value="<c:out value='${param.recipeId}'/>">
  <input type="hidden" name="returnUrl" value="<c:out value='${param.returnTo}'/>">
  <c:choose>
    <c:when test="${isFavorite}">
      <button type="submit" class="btn btn-sm btn-fav-on">★ 즐겨찾기 해제</button>
    </c:when>
    <c:otherwise>
      <button type="submit" class="btn btn-sm btn-fav-off">☆ 즐겨찾기 추가</button>
    </c:otherwise>
  </c:choose>
</form>
