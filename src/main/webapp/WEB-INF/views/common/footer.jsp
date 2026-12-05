<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%-- Common bottom part of every page (closes what header.jsp opened). --%>
</main>

<footer class="text-center text-muted small py-4">
  냉장고 파먹기 · JSP 과제 프로젝트
</footer>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>

<%-- Keeps the scroll position after a POST + redirect (add ingredient, favorite, ...).
     Before a POST form is sent, the scroll position and the current address are saved.
     On the next page it is restored only if the address is the same, so moving to another page starts at the top.
     Note: no JavaScript template literals here, ${...} would be read as JSP EL. --%>
<script>
(function () {
  var KEY = 'fr-scroll';
  var here = location.pathname + location.search;
  // restore
  try {
    var saved = sessionStorage.getItem(KEY);
    if (saved) {
      sessionStorage.removeItem(KEY);
      var data = JSON.parse(saved);
      if (data.url === here && data.y > 0) {
        var restore = function () { window.scrollTo({ top: data.y, left: 0, behavior: 'instant' }); };
        restore();
        window.addEventListener('load', restore); // images may change the page height
      }
    }
  } catch (e) { /* storage not available: simply start at the top */ }
  // save (a form that was stopped by a confirm() has defaultPrevented set and is not saved)
  document.addEventListener('submit', function (event) {
    var form = event.target;
    if (event.defaultPrevented || !form || String(form.method).toLowerCase() !== 'post') { return; }
    try {
      sessionStorage.setItem(KEY, JSON.stringify({ url: here, y: window.pageYOffset }));
    } catch (e) { /* ignore */ }
  });
  // flash message as a fixed toast (see .fr-flash in custom.css): success/info close by themselves
  var flash = document.querySelector('.fr-flash');
  if (flash && getComputedStyle(flash).position === 'fixed'
      && (flash.classList.contains('alert-success') || flash.classList.contains('alert-info'))) {
    setTimeout(function () {
      if (window.bootstrap && document.body.contains(flash)) {
        bootstrap.Alert.getOrCreateInstance(flash).close();
      }
    }, 4000);
  }
})();
</script>
</body>
</html>
