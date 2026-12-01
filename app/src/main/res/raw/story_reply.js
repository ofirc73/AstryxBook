// Main view. m.facebook.com no longer takes replies to stories: a tap on a story's "Send message"
// bar gets a sheet instead, "Reply to Stories on the app" with an Open app button (Facebook's own
// screen, read on a Galaxy A56, 2026-12-01). The desktop site's stories viewer still has the reply
// box: the same story is opened there, in the Messages layer (AstryxPage `layerUrl`, its address on
// www.facebook.com marked #astryx-reply for layer_story_viewer.js), and the sheet is left by Back,
// which takes the main view out of the story too, so it doesn't play on under the layer. The sheet
// is told by its Open app button's label or its English text: in another language it stays, as
// before. ES5, like the PiP scripts.
(function () {
  if (window.__astryxStoryReplyInstalled) return;
  window.__astryxStoryReplyInstalled = true;

  // A story's address: /stories/<its owner's bucket>/<the story card>/.
  var STORY = /^\/stories\/([^\/]+)\/([^\/]+)/;
  var handled = null;

  function isReplySheet(screen) {
    return !!screen.querySelector('[aria-label="Open app"]') || /on the app/i.test(screen.innerText || '');
  }

  function openInLayer(story) {
    var url = 'https://www.facebook.com/stories/' + story[1] + '/' + story[2] + '/#astryx-reply';
    if (window.AstryxPage) window.AstryxPage.postMessage(JSON.stringify({ call: 'layerUrl', url: url }));
    history.back();
  }

  function check() {
    var story = STORY.exec(location.pathname);
    if (!story) return;
    var screens = document.querySelectorAll('.dialog-screen');
    for (var i = 0; i < screens.length; i++) {
      if (screens[i] === handled || !isReplySheet(screens[i])) continue;
      handled = screens[i];
      openInLayer(story);
      return;
    }
  }

  check();
  new MutationObserver(check).observe(document.documentElement, { childList: true, subtree: true });
})();
