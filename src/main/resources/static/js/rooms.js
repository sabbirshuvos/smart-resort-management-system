/* Room pages: linked date pickers and the room photo gallery. */
(function () {
  'use strict';

  /* Keep check-out after check-in on every pair of date fields. */
  document.querySelectorAll('[data-checkin]').forEach(function (checkIn) {
    var form = checkIn.closest('form');
    var checkOut = form ? form.querySelector('[data-checkout]') : null;
    if (!checkOut) { return; }

    function nextDay(value) {
      var d = new Date(value + 'T00:00:00');
      d.setDate(d.getDate() + 1);
      var month = String(d.getMonth() + 1).padStart(2, '0');
      var day = String(d.getDate()).padStart(2, '0');
      return d.getFullYear() + '-' + month + '-' + day;
    }

    function sync() {
      if (!checkIn.value) { return; }
      var minOut = nextDay(checkIn.value);
      checkOut.min = minOut;
      if (checkOut.value && checkOut.value < minOut) { checkOut.value = minOut; }
    }
    checkIn.addEventListener('change', sync);
    sync();
  });

  /* Click a thumbnail to show that photo in the main frame. */
  var main = document.getElementById('galleryMain');
  var thumbs = document.querySelectorAll('.gallery-thumbs__btn');
  if (main && thumbs.length) {
    thumbs[0].classList.add('is-active');
    thumbs.forEach(function (btn) {
      btn.addEventListener('click', function () {
        main.src = btn.dataset.full;
        thumbs.forEach(function (b) { b.classList.remove('is-active'); });
        btn.classList.add('is-active');
      });
    });
  }

  /* Check image sizes in the browser before uploading (the server checks again). */
  var imageInput = document.getElementById('images');
  if (imageInput) {
    imageInput.addEventListener('change', function () {
      var message = '';
      var total = 0;
      Array.prototype.forEach.call(imageInput.files, function (file) {
        total += file.size;
        if (file.size > 5 * 1024 * 1024) { message = '"' + file.name + '" is larger than 5 MB.'; }
      });
      if (!message && total > 10 * 1024 * 1024) { message = 'The selected images are larger than 10 MB in total.'; }
      var out = document.getElementById('imageError');
      if (out) { out.textContent = message; }
      if (message) { imageInput.value = ''; }
    });
  }
})();
