// Recorder (node tools/devtools/cdp.js attach/eval): who takes elements matching window.__recSelector
// (default 'video'; set it first with eval) off the page, with the stack of the page's code that did
// it (Facebook's rsrc.php scripts: fetch the named file and read the function, it's GWT-compiled
// but readable), and when they're added back; also resizes, visibility, history changes and the
// element count. Found that Facebook draws its screens again when the window's width changes, which
// unmounted a reel's video in PiP (2026-12-10). It calls the page's own functions through wrappers
// only to log: the page's behaviour is unchanged.
(function () {
  if (window.__rec) return 'already recording';
  window.__rec = [];
  Error.stackTraceLimit = 40;
  var selector = window.__recSelector || 'video';
  var t0 = Date.now();
  function log(s) { window.__rec.push((Date.now() - t0) + ' ' + s); }
  function desc(n) {
    return n.nodeName + (typeof n.className === 'string' && n.className ? '.' + n.className.split(' ').slice(0, 2).join('.') : '') +
      (n.getAttribute && n.getAttribute('data-type') ? '[' + n.getAttribute('data-type') + ']' : '');
  }
  function holds(n) { return !!n && n.nodeType === 1 && (n.matches(selector) || !!n.querySelector(selector)); }
  function stack() {
    return (new Error().stack || '').split('\n').slice(3, 23).map(function (l) {
      return l.trim().replace(/https:\/\/[^/]*fbcdn\.net\/rsrc\.php\/[^ )]*\/([^/ )]+\.js)[^:]*/, '$1');
    }).join(' < ');
  }
  function wrap(proto, name, target) {
    var original = proto[name];
    proto[name] = function () {
      var n = target(this, arguments);
      if (holds(n)) log(name + ' ' + desc(n) + ' :: ' + stack());
      return original.apply(this, arguments);
    };
  }
  wrap(Node.prototype, 'removeChild', function (self, args) { return args[0]; });
  wrap(Node.prototype, 'replaceChild', function (self, args) { return args[1]; });
  wrap(Element.prototype, 'remove', function (self) { return self; });
  wrap(Element.prototype, 'replaceChildren', function (self) { return self; });
  ['innerHTML', 'textContent'].forEach(function (prop) {
    var proto = prop === 'innerHTML' ? Element.prototype : Node.prototype;
    var d = Object.getOwnPropertyDescriptor(proto, prop);
    Object.defineProperty(proto, prop, { configurable: true, get: d.get, set: function (v) {
      if (holds(this)) log(prop + '= on ' + desc(this) + ' :: ' + stack());
      return d.set.call(this, v);
    } });
  });
  new MutationObserver(function (records) {
    records.forEach(function (m) {
      [].forEach.call(m.addedNodes, function (n) { if (holds(n)) log('added ' + desc(n) + ' to ' + desc(m.target)); });
    });
  }).observe(document.documentElement, { childList: true, subtree: true });
  ['resize', 'visibilitychange', 'popstate', 'pageshow', 'pagehide'].forEach(function (type) {
    window.addEventListener(type, function () {
      log(type + ' ' + location.pathname + ' ' + innerWidth + 'x' + innerHeight + ' ' + document.visibilityState);
    }, true);
  });
  ['pushState', 'replaceState'].forEach(function (name) {
    var original = history[name];
    history[name] = function (state, title, url) { log(name + ' ' + url); return original.apply(this, arguments); };
  });
  var count = -1;
  setInterval(function () {
    var now = document.querySelectorAll(selector).length;
    if (now !== count) { log(selector + ' on the page: ' + now); count = now; }
  }, 200);
  return 'recording removals of ' + selector + ' on ' + location.pathname;
})()
