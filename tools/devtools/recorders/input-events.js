// Recorder (node tools/devtools/cdp.js attach/eval): every touch, pointer, context-menu, click and
// selection event the page gets, in capture, with the element it hit (its data-mcomponent, or tag)
// and whether a handler cancelled it; and each call the page makes to the app (AstryxPage). Found
// that a first long press on a post was cancelled (touchcancel, no touchend) by a selection
// Chromium started on Facebook's "See more" button (2026-12-10).
(function () {
  if (window.__rec) return 'already recording';
  window.__rec = [];
  var t0 = Date.now();
  function log(s) { window.__rec.push((Date.now() - t0) + ' ' + s); }
  function what(el) {
    var hit = el && el.closest ? (el.closest('[data-mcomponent]') || el) : el;
    return hit && hit.getAttribute ? (hit.getAttribute('data-mcomponent') || hit.tagName) : String(hit);
  }
  ['pointerdown', 'pointerup', 'pointercancel', 'touchstart', 'touchend', 'touchcancel', 'contextmenu', 'click', 'selectstart']
    .forEach(function (type) {
      window.addEventListener(type, function (e) {
        log(type + ' on ' + what(e.target) + (e.cancelable === false ? ' (uncancelable)' : ''));
        setTimeout(function () { if (e.defaultPrevented) log('  ' + type + ' cancelled by the page'); }, 0);
      }, true);
    });
  document.addEventListener('selectionchange', function () {
    var s = getSelection();
    if (s.type !== 'None') log('selection ' + s.type + ' [' + s.toString().slice(0, 30) + '] in ' + what(s.anchorNode && s.anchorNode.parentElement));
  });
  if (window.AstryxPage) {
    var post = window.AstryxPage.postMessage.bind(window.AstryxPage);
    window.AstryxPage.postMessage = function (m) { log('to the app: ' + String(m).slice(0, 80)); return post(m); };
  }
  return 'recording input events on ' + location.pathname;
})()
