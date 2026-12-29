/* Progressive enhancements. Bookings, prices and access rules stay on the server. */
(() => {
  'use strict';
  const one = (s, root = document) => root.querySelector(s);
  const all = (s, root = document) => Array.from(root.querySelectorAll(s));
  const on = (selector, event, fn) => all(selector).forEach(el => el.addEventListener(event, e => fn(el, e)));
  const menu = one('#menuFilter');
  if (menu) {
    const links = all('.app-nav li');
    menu.parentElement.hidden = false;
    function filter() {
      const term = menu.value.trim().toLowerCase();
      let count = 0;
      for (const item of links) {
        item.hidden = !!term && (item.classList.contains('app-nav__heading') ||
          !item.textContent.toLowerCase().includes(term));
        if (!item.hidden && one('a', item)) count++;
      }
      one('#menuEmpty').hidden = !term || count > 0;
    }
    menu.addEventListener('input', filter);
    menu.addEventListener('keydown', e => {
      if (e.key === 'Enter') one('.app-nav li:not([hidden]) a')?.click();
      if (e.key === 'Escape' && menu.value) {
        e.preventDefault();
        e.stopPropagation();
        menu.value = '';
        filter();
      }
    });
    document.addEventListener('keydown', e => {
      if (e.key !== '/' || e.ctrlKey || e.metaKey || e.altKey ||
          e.target.matches('input, select, textarea, [contenteditable]') || one('dialog[open], .modal.show')) return;
      e.preventDefault();
      if (matchMedia('(max-width:991.98px)').matches && !document.body.classList.contains('sidebar-open')) {
        one('#sidebarToggle').click();
      }
      menu.focus();
    });
    return;
  }
  if (!one('#savedDialog')) return;

  const route = location.pathname;
  all('#siteMenu a').forEach(link => {
    if (link.pathname === route || (link.pathname.endsWith('/rooms') && route.startsWith(link.pathname + '/'))) {
      link.classList.add('active');
      link.setAttribute('aria-current', 'page');
    }
  });
  on('[data-close]', 'click', b => b.closest('dialog').close());
  on('dialog', 'click', (d,e) => {
    if (e.target !== d) return;
    const r = d.getBoundingClientRect();
    if (e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom) d.close();
  });
  let timer;
  function feedback(msg) {
    const bar = one('.sr-feedback');
    clearTimeout(timer);
    bar.textContent = msg;
    bar.hidden = false;
    timer = setTimeout(() => { bar.hidden = true; }, 2500);
  }

  // Keep a chosen stay through room results, the shortlist and the booking detail page.
  const search = one('.stay-search, .filter-panel');
  const query = new URLSearchParams(location.search);
  const day = 86400000;
  const iso = /^\d{4}-\d{2}-\d{2}$/;
  function selection() {
    const get = k => search ? search.elements.namedItem(k)?.value : query.get(k);
    const start = get('checkIn'), end = get('checkOut');
    const nights = (Date.parse(end) - Date.parse(start)) / day;
    const guests = Number(get('guests'));
    const result = {};
    if (iso.test(start) && iso.test(end) && nights > 0 && nights <= 30) {
      result.checkIn = start;
      result.checkOut = end;
    }
    if (Number.isInteger(guests) && guests >= 1 && guests <= 12) result.guests = guests;
    return result;
  }
  function withDates(base) {
    const url = new URL(base, location.href);
    Object.entries(selection()).forEach(([k,v]) => url.searchParams.set(k,v));
    return url.href;
  }
  const dated = all('a[data-keep-dates]').map(a => [a, a.href]);
  function syncDates() {
    dated.forEach(([a,original]) => { a.href = withDates(original); });
    if (!search) return;
    const start = one('[data-checkin]', search), end = one('[data-checkout]', search);
    if (!start || !end) return;
    const both = !!(start.value || end.value);
    start.required = end.required = both;
    if (start.value) {
      end.max = new Date(start.valueAsNumber + 30 * day).toISOString().slice(0,10);
    } else {
      end.removeAttribute('max');
      end.min = start.min;
    }
    for (const field of [start,end]) {
      const caption = one('.date-caption',field.parentElement);
      if (!caption || typeof field.showPicker !== 'function') continue;
      caption.textContent = field.value ? field.valueAsDate.toLocaleDateString('en-GB',
        { day:'numeric', month:'short', year:'numeric', timeZone:'UTC' }) : 'Select date';
      caption.hidden = false;
      field.classList.add('enhanced');
    }
  }
  on('.stay-field input[type=date]', 'click', input => {
    try { input.showPicker?.(); } catch { /* Native tap still works on touch devices. */ }
  });
  search?.addEventListener('change',syncDates);
  window.addEventListener('pageshow',syncDates);
  syncDates();

  // Only a draft is prepared. No message leaves the browser until the user submits the form.
  on('[data-enquire]', 'click', (a,e) => {
    if (e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
    const category = one('#fCategory');
    const name = a.dataset.enquire || (category?.value ? category.selectedOptions[0].textContent : 'a room');
    const stay = selection();
    const dates = stay.checkIn ? ' from ' + stay.checkIn + ' to ' + stay.checkOut : '';
    const party = stay.guests ? ' for ' + stay.guests + (stay.guests === 1 ? ' guest' : ' guests') : '';
    const draft = {
      subject: ('Availability request for ' + name).slice(0,120),
      message:'Hello, could you confirm availability and the full price for ' + name + dates + party + '? Thank you.'
    };
    try {
      sessionStorage.setItem('sr.inquiry',JSON.stringify(draft));
      a.hash = 'inquiry';
    } catch { /* The plain contact form works without storage. */ }
  });
  if (location.hash === '#inquiry' && one('#subject') && one('#message')) {
    try {
      const draft = JSON.parse(sessionStorage.getItem('sr.inquiry'));
      sessionStorage.removeItem('sr.inquiry');
      if (draft && !one('#subject').value && !one('#message').value) {
        one('#subject').value = draft.subject;
        one('#message').value = draft.message;
      }
    } catch { /* No stored draft. */ }
  }

  // Local favourites store public identifiers and labels only, never URLs or HTML.
  const savedDialog = one('#savedDialog');
  const storageKey = 'sr.shortlist.v1';
  let saved = new Map(), persistent = true;
  function loadSaved() {
    try {
      const rows = JSON.parse(localStorage.getItem(storageKey) || '[]');
      saved = new Map(rows.filter(row => Array.isArray(row) && /^(category|room):[0-9]+$/.test(row[0])
        && typeof row[1] === 'string'));
    } catch { persistent = false; }
  }
  function updateSaved() {
    all('[data-save]').forEach(btn => {
      const active = saved.has(btn.dataset.save);
      btn.hidden = false;
      btn.setAttribute('aria-pressed',String(active));
      btn.setAttribute('aria-label',(active ? 'Remove ' : 'Save ') + btn.dataset.title);
      one('i',btn).className = active ? 'bi bi-heart-fill' : 'bi bi-heart';
    });
    const count = one('[data-count]');
    count.hidden = !saved.size;
    count.textContent = saved.size;
    const list = one('#savedList');
    list.replaceChildren();
    one('#savedNote').textContent = !saved.size ? 'Tap a heart on a room or room type to save it here.' :
      persistent ? 'Saved in this browser. Open a listing to check availability.' : 'Saved for this page only. Browser storage is unavailable.';
    for (const [key,title] of saved) {
      const [type,id] = key.split(':');
      const entry = document.createElement('div');
      entry.className = 'saved-entry';
      const a = document.createElement('a');
      a.href = withDates(type === 'room' ? '/rooms/' + id : '/rooms?categoryId=' + id);
      a.textContent = title;
      const label = document.createElement('small');
      label.textContent = type === 'room' ? 'View room' : 'View room type';
      a.append(label);
      const remove = document.createElement('button');
      remove.className = 'round-control';
      remove.type = 'button';
      remove.setAttribute('aria-label','Remove ' + title);
      remove.textContent = '×';
      remove.addEventListener('click', () => {
        toggleSaved(key,title);
        (one('#savedList button') || one('[data-close]', savedDialog)).focus();
      });
      entry.append(a,remove);
      list.append(entry);
    }
  }
  function toggleSaved(key,title) {
    if (saved.has(key)) saved.delete(key); else saved.set(key,title);
    try { localStorage.setItem(storageKey,JSON.stringify(Array.from(saved))); }
    catch { persistent = false; }
    updateSaved();
    if (!savedDialog.open) feedback(!saved.has(key) ? 'Removed from saved rooms' :
      persistent ? 'Saved on this browser' : 'Saved for this page only');
  }
  loadSaved();
  updateSaved();
  window.addEventListener('storage',e => {
    if (e.key === storageKey || e.key === null) { loadSaved(); updateSaved(); }
  });
  on('[data-save]', 'click', b => toggleSaved(b.dataset.save,b.dataset.title));
  one('[data-saved-open]').hidden = false;
  on('[data-saved-open]', 'click', () => { updateSaved(); savedDialog.showModal(); });

  const photos = all('[data-photo]');
  const viewer = one('#photoDialog');
  let current = 0;
  function showPhoto(i) {
    current = (i + photos.length) % photos.length;
    const source = photos[current];
    const large = one('#largePhoto');
    large.src = source.src;
    large.alt = source.dataset.photo;
    one('#photoLabel').textContent = (current + 1) + ' / ' + photos.length + '   ·   ' + source.dataset.photo;
    if (!viewer.open) viewer.showModal();
  }
  if (photos.length) {
    all('[data-gallery]').forEach(b => { b.hidden = false; });
    on('[data-gallery]', 'click', () => showPhoto(0));
    on('.preview-photo', 'click', b => showPhoto(photos.indexOf(one('img',b))));
    on('[data-step]', 'click', b => showPhoto(current + Number(b.dataset.step)));
    viewer.addEventListener('keydown', e => {
      if (e.key === 'ArrowLeft') showPhoto(current - 1);
      if (e.key === 'ArrowRight') showPhoto(current + 1);
    });
    let touch;
    viewer.addEventListener('touchstart', e => { touch = e.touches[0].clientX; }, {passive:true});
    viewer.addEventListener('touchend', e => {
      const distance = e.changedTouches[0].clientX - touch;
      if (Math.abs(distance) > 55) showPhoto(current + (distance < 0 ? 1 : -1));
    });
  }

  // Always ask the same calculator that prices the booking form.
  const planner = one('#planner'), budget = one('#budgetDialog');
  const planStatus = one('#planStatus'), total = one('.plan-total');
  const fields = planner.elements;
  let pending, delay;
  function resetEstimate() {
    pending?.abort();
    clearTimeout(delay);
    total.hidden = true;
    planStatus.textContent = '';
  }
  function money(value) {
    return planner.dataset.symbol + ' ' + value.toLocaleString('en-US',{minimumFractionDigits:2,maximumFractionDigits:2});
  }
  async function calculate() {
    resetEstimate();
    if (!planner.checkValidity()) return;
    const request = new AbortController();
    pending = request;
    const params = new URLSearchParams({rate:fields.rate.valueAsNumber.toFixed(2), nights:fields.nights.valueAsNumber});
    planStatus.textContent = 'Calculating…';
    try {
      const response = await fetch(planner.action + '?' + params, {signal:request.signal, cache:'no-store'});
      if (!response.ok) throw new Error();
      const data = await response.json();
      if (request.signal.aborted) return;
      data.share = data.total / fields.guests.valueAsNumber;
      all('[data-cost]').forEach(dd => { dd.textContent = money(data[dd.dataset.cost]); });
      total.hidden = false;
      planStatus.textContent = '';
    } catch {
      if (!request.signal.aborted) planStatus.textContent = 'Estimate unavailable. Please try again.';
    }
  }
  all('[data-estimate]').forEach(b => { b.hidden = false; });
  on('[data-estimate]', 'click', b => {
    const stay = selection();
    if (stay.checkIn) fields.nights.value = (Date.parse(stay.checkOut) - Date.parse(stay.checkIn)) / day;
    if (stay.guests) fields.guests.value = stay.guests;
    if (b.dataset.estimate) fields.rate.value = b.dataset.estimate;
    budget.showModal();
    fields.rate.focus();
    calculate();
  });
  planner.addEventListener('input', () => {
    resetEstimate();
    if (planner.checkValidity()) delay = setTimeout(calculate,350);
  });
  budget.addEventListener('close',resetEstimate);
  planner.addEventListener('submit', e => { e.preventDefault(); calculate(); });
})();
