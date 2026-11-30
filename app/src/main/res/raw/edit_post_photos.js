// "Edit photos" on m.facebook.com's Edit post screen (main view). That screen edits a posted post's
// text and audience only: its photos show as a strip under a "Photos/videos" heading, with no way to
// add or remove one (read on the user's phone, 2026-12-01), which the desktop site's Edit post has.
// The button opens the user's profile on the desktop site in the Messages layer
// (www.facebook.com/me; AstryxPage `layerUrl`, which the main view allows for that address), where
// the post's ⋯ > Edit post adds and removes photos. The post itself can't be opened there: the
// mobile site never gives the page its id.
// The screen is told by its shape, in any language: an MScreen outside the new-post composer
// (/composer/) holding a text box and a strip of the post's pictures (a sideways-scrolling box of
// server images), whose heading is the text block right above the strip. The button's word comes
// from the app (window.__astryxStrings.editPhotos). ES5, like the PiP scripts.
(function () {
  if (window.__astryxEditPostPhotos) return;
  window.__astryxEditPostPhotos = true;
  var PROFILE_URL = 'https://www.facebook.com/me';
  var MARK = 'data-astryx-edit-photos';

  function label() {
    return (window.__astryxStrings && window.__astryxStrings.editPhotos) || 'Edit photos';
  }

  // The strip of the post's pictures on an Edit post screen, or null.
  function photoStrip(screen) {
    if (!screen.querySelector('textarea, [contenteditable="true"]')) return null;
    var boxes = screen.querySelectorAll('[data-mcomponent="MContainer"]');
    for (var i = 0; i < boxes.length; i++) {
      var box = boxes[i];
      var overflow = getComputedStyle(box).overflowX;
      if (overflow !== 'auto' && overflow !== 'scroll') continue;
      if (box.querySelector('[data-mcomponent="ServerImageArea"] img')) return box;
    }
    return null;
  }

  // The strip's heading ("Photos/videos"): the last text block that ends above the strip's top.
  function heading(screen, strip) {
    var top = strip.getBoundingClientRect().top;
    var best = null;
    var texts = screen.querySelectorAll('[data-mcomponent="ServerTextArea"]');
    for (var i = 0; i < texts.length; i++) {
      var r = texts[i].getBoundingClientRect();
      if (r.height > 0 && r.bottom <= top + 2 && top - r.bottom < 40) best = texts[i];
    }
    return best;
  }

  function addButton(row) {
    var button = document.createElement('div');
    button.setAttribute(MARK, '');
    button.setAttribute('role', 'button');
    button.textContent = label();
    // On the heading's row, at the screen's right edge (the heading's block is only as wide as its
    // text): its right side 12 px from the screen's.
    var left = document.documentElement.clientWidth - row.getBoundingClientRect().left - 12;
    button.style.cssText = 'position:absolute;top:50%;left:' + left + 'px;transform:translate(-100%,-50%);' +
      'padding:4px 12px;border-radius:16px;background:#1877F2;color:#fff;font:600 14px/20px sans-serif;' +
      'white-space:nowrap;cursor:pointer;z-index:2';
    button.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      if (window.AstryxPage) window.AstryxPage.postMessage(JSON.stringify({ call: 'layerUrl', url: PROFILE_URL }));
    }, true);
    if (getComputedStyle(row).position === 'static') row.style.position = 'relative';
    row.style.overflow = 'visible';
    row.appendChild(button);
  }

  function check() {
    if (location.pathname.indexOf('/composer') === 0) return;
    var screens = document.querySelectorAll('[data-mcomponent="MScreen"]');
    for (var i = 0; i < screens.length; i++) {
      var screen = screens[i];
      if (screen.querySelector('[' + MARK + ']')) continue;
      var strip = photoStrip(screen);
      var row = strip && heading(screen, strip);
      if (row) addButton(row);
    }
  }

  var pending = false;
  new MutationObserver(function () {
    if (pending) return;
    pending = true;
    setTimeout(function () { pending = false; check(); }, 200);
  }).observe(document.documentElement, { childList: true, subtree: true });
  check();
})();
