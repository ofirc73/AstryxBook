// Recorder (node tools/devtools/cdp.js attach): the story creator's steps, timed from the page's
// start (performance.now()): its load, the photo showing in the editor, the editor's Add music and
// Alternative text tools turning usable, the panel and the caption (story_music.js state), and the
// slow or big requests (over 500 ms or 100 kB, uploads and GraphQL calls among them). Used to find
// what Facebook's music panel waits for when ♪ is tapped as the share screen opens (2026-12-11).
(function () {
  if (window.__rec) return 'already recording';
  window.__rec = [];
  function at(ms) { return Math.round(ms) + ' ms'; }
  function log(s, ms) { window.__rec.push(at(ms === undefined ? performance.now() : ms) + ' ' + s); }
  var nav = performance.getEntriesByType('navigation')[0];
  log('recording (wall clock ' + new Date().toISOString().slice(11, 23) + ')');
  if (nav) {
    log('page answered', nav.responseEnd);
    log('page DOMContentLoaded', nav.domContentLoadedEventEnd);
    log('page load', nav.loadEventEnd);
  }
  function usable(el) { return !!el && el.getAttribute('aria-disabled') !== 'true' && el.getAttribute('tabindex') !== '-1'; }
  function toolOf(re) {
    var tools = document.querySelectorAll('[data-astryx-story="tool"]');
    for (var i = 0; i < tools.length; i++) if (re.test(tools[i].innerText || '')) return tools[i];
    return null;
  }
  var last = {};
  function poll() {
    var main = document.querySelector('[data-astryx-story="main"]');
    var api = window.__astryxStoryMusic;
    var state = api ? api.state() : {};
    var now = {
      'editor laid out': !!main,
      'photo in the editor': !!(main && main.querySelector('img, video, canvas')),
      'music tool usable': usable(toolOf(/music/i)),
      'alt text tool usable': usable(toolOf(/alternative text|alt text/i)),
      'a panel open': !!state.panel,
      'music request captured': !!state.template,
      'caption': state.caption === null || state.caption === undefined ? '' : state.caption
    };
    Object.keys(now).forEach(function (k) {
      if (now[k] !== last[k]) log(k + ': ' + JSON.stringify(now[k]));
    });
    last = now;
  }
  poll();
  setInterval(poll, 100);
  function resource(e) {
    var big = e.transferSize > 100000 || e.encodedBodySize > 100000;
    var watched = /upload|graphql/.test(e.name);
    if (e.duration < 500 && !big && !watched) return;
    var name = e.name.replace(/\?.*$/, '').replace(/^https:\/\/[^/]+/, '');
    log(e.initiatorType + ' ' + name.slice(0, 80) + ' ' + Math.round(e.duration) + ' ms, ' +
      Math.round((e.transferSize || 0) / 1024) + ' kB (from ' + at(e.startTime) + ')', e.responseEnd);
  }
  new PerformanceObserver(function (list) { list.getEntries().forEach(resource); })
    .observe({ type: 'resource', buffered: true });
  return 'recording';
})();
