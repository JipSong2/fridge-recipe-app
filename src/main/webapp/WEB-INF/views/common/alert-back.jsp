<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Shows an alert and goes back to the previous page.
     The servlet sets: alertMessage (text) and fallbackUrl (where to go when there is no previous page). --%>
<!DOCTYPE html>
<html lang="ko">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>알림</title>
</head>
<body>
  <%-- The text and the address are stored in elements and read by the script,
       so nothing from the server is pasted into JavaScript code. --%>
  <p id="alertMessage" hidden><c:out value="${alertMessage}"/></p>
  <p id="fallbackUrl" hidden><c:out value="${fallbackUrl}"/></p>

  <noscript>
    <p><c:out value="${alertMessage}"/></p>
    <p><a href="<c:out value='${fallbackUrl}'/>">돌아가기</a></p>
  </noscript>

  <script>
    alert(document.getElementById('alertMessage').textContent);
    if (history.length > 1) {
      history.back();
    } else {
      location.href = document.getElementById('fallbackUrl').textContent;
    }
  </script>
</body>
</html>
