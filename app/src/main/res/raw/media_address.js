// Astryxbook, 2026
// Whether the page is at one of Facebook's photo, video, reel or story viewers, by its address: they're
// always black, whatever the page's theme, but paint it without anything a script could tell them by.
// For scripts.js (the bars' colour) and page_look.js (leaves them alone), each run after it.
window.__astryxMediaAddress = function () {
  var path = window.location.pathname;
  return /\/(stories|reel|highlights)\//.test(path) ||
    /^\/photo(\.php)?\/?$/.test(path) ||
    /\/photos\/(?:[^/]+\/)?\d+/.test(path) ||
    /\/videos\/(?:[^/]+\/)?\d+/.test(path);
};
