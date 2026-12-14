// Home that Facebook sent with no posts, loaded again once (main view).
// Now and then m.facebook.com draws Home as for an account with nothing to show: no posts, the
// stories row with only Create story, and its "Add friends to see more" card (the user's phone,
// 2026-12-14 08:01; the feed was back by the evening). A reload brings the feed. Home's posts are
// rows of its list (data-type="vscroller") with a data-tracking-duration-id (a post's card, or each of
// its rows), drawn a moment after the page loads (0.2-1 s on the emulator,
// 2026-12-14); the rows above them (the tab bar, the composer, the stories row) have none, and
// the cards at the feed's end ("Something went wrong", "Add friends to see more") carry a
// data-on-first-visibility-action-id, which posts don't. So Home whose list has had no post and
// hasn't changed for QUIET_MS on screen is loaded again, once in AGAIN_MS at most: a Home that's
// really empty isn't loaded over and over. Only time on screen counts: a Home loaded with the
// screen off gets its posts only once it's shown, and v1.64.1 reloaded such a Home the moment the
// phone was unlocked (the user's phone, 2026-12-14 20:28; window shown, reload 0.45 s later). Posts hidden by the app's own settings (Remove ads, Hide
// suggested posts) are still rows, so a Home whose every post is hidden is left as it is. The app
// logs each reload (AstryxPage call emptyHome). Needs scripts.js (isFeed). ES5, like the other
// main-view scripts.
(function () {
  if (window.__astryxEmptyHome) return;
  var POSTS = '[data-type="vscroller"] > [data-tracking-duration-id]:not([data-on-first-visibility-action-id])';
  var KEY = 'astryxEmptyHomeReload'; // sessionStorage: when it last loaded Home again
  var AGAIN_MS = 10 * 60 * 1000;
  var CHECK_MS = 1000;
  // The tests set a shorter wait and their own reload; the live check reads what counts as a post.
  var self = window.__astryxEmptyHome = {
    posts: POSTS,
    quietMs: 10000,
    reload: function () { location.reload(); }
  };

  var list = null, rows = -1, since = 0;
  var timer = setInterval(check, CHECK_MS);

  function lastReload() {
    try { return Number(sessionStorage.getItem(KEY)) || 0; } catch (e) { return 0; }
  }

  function check() {
    if (location.pathname !== '/' || !window.isFeed || !window.isFeed()) { list = null; return; }
    if (document.querySelector(POSTS)) { clearInterval(timer); return; } // Home has posts: done
    var now = Date.now();
    var shown = document.querySelector('[data-type="vscroller"]');
    var count = shown ? shown.children.length : -1;
    var hidden = document.visibilityState !== 'visible';
    if (shown !== list || count !== rows || hidden) { list = shown; rows = count; since = now; return; }
    if (!list || now - since < self.quietMs) return;
    if (now - lastReload() < AGAIN_MS) { clearInterval(timer); return; }
    clearInterval(timer);
    try { sessionStorage.setItem(KEY, String(now)); } catch (e) {}
    if (window.AstryxPage) window.AstryxPage.postMessage(JSON.stringify({ call: 'emptyHome', rows: count }));
    self.reload();
  }
})();
