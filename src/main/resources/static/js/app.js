/* SRMS shared behaviour: sidebar, header shadow, form validation and toasts. */
(function () {
  'use strict';

  var body = document.body;

  /* ---------- Dashboard sidebar (mobile) ---------- */
  var toggle = document.getElementById('sidebarToggle');
  var backdrop = document.getElementById('sidebarBackdrop');

  function setSidebar(open) {
    body.classList.toggle('sidebar-open', open);
    if (toggle) {
      toggle.setAttribute('aria-expanded', String(open));
    }
  }

  if (toggle) {
    toggle.addEventListener('click', function () {
      setSidebar(!body.classList.contains('sidebar-open'));
    });
  }
  if (backdrop) {
    backdrop.addEventListener('click', function () { setSidebar(false); });
  }
  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') { setSidebar(false); }
  });
  window.matchMedia('(min-width: 992px)').addEventListener('change', function (event) {
    if (event.matches) { setSidebar(false); }
  });

  /* ---------- Public header shadow on scroll ---------- */
  var siteNav = document.getElementById('siteNav');
  if (siteNav) {
    var onScroll = function () {
      siteNav.classList.toggle('is-scrolled', window.scrollY > 8);
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
  }

  /* ---------- Client-side form validation (server-side validation is still required) ---------- */
  document.querySelectorAll('form.needs-validation').forEach(function (form) {
    form.addEventListener('submit', function (event) {
      if (!form.checkValidity()) {
        event.preventDefault();
        event.stopPropagation();
      }
      form.classList.add('was-validated');
    });
  });

  /* ---------- Toasts ---------- */
  function toastStack() {
    var stack = document.getElementById('toastStack');
    if (!stack) {
      stack = document.createElement('div');
      stack.id = 'toastStack';
      stack.className = 'toast-stack';
      stack.setAttribute('aria-live', 'polite');
      document.body.appendChild(stack);
    }
    return stack;
  }

  function showToast(message, type) {
    type = type || 'info';
    var toast = document.createElement('div');
    toast.className = 'toast srms-toast srms-toast--' + type;
    toast.setAttribute('role', type === 'danger' ? 'alert' : 'status');

    var row = document.createElement('div');
    row.className = 'd-flex';

    var text = document.createElement('div');
    text.className = 'toast-body';
    text.textContent = message;          // textContent keeps user-supplied text safe from XSS

    var close = document.createElement('button');
    close.type = 'button';
    close.className = 'btn-close me-2 m-auto';
    close.setAttribute('data-bs-dismiss', 'toast');
    close.setAttribute('aria-label', 'Close');

    row.appendChild(text);
    row.appendChild(close);
    toast.appendChild(row);
    toastStack().appendChild(toast);

    toast.addEventListener('hidden.bs.toast', function () { toast.remove(); });
    bootstrap.Toast.getOrCreateInstance(toast, { delay: 4500 }).show();
  }

  window.SRMS = { toast: showToast };

  // Flash messages rendered by the server
  document.querySelectorAll('.toast[data-auto-show]').forEach(function (el) {
    bootstrap.Toast.getOrCreateInstance(el, { delay: 5000 }).show();
  });

  // Any element with data-toast="message" (and optional data-toast-type) shows a toast on click
  document.querySelectorAll('[data-toast]').forEach(function (el) {
    el.addEventListener('click', function () {
      showToast(el.dataset.toast, el.dataset.toastType || 'info');
    });
  });
})();
