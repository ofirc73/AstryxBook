// Facebook's tab bar (Home, Friends, Messages...) on a group's, a profile's, a Page's or a post's
// screen (main view, mobile site). m.facebook.com draws those as screens of their own, with their
// own top bar (Back, the name, its buttons) and no tab bar, opened from a notification or as a
// link alike (read on the emulator, 2026-12-08; a profile and a Page have their sections' tabs
// instead: Posts, About, Photos, Reels). The tabs there can't be Facebook's own (a tab's tap is an action of the
// screen it was drawn for), so this script keeps a copy of the tab bar from the pages that have one
// (each tab's key, its icon and their order) and, on such a screen, draws it just below its top
// bar: each tab a link to its page, loaded in full, and no badges (a copy's numbers would only go
// stale). ES5, like the other main-view scripts.
(function () {
  if (window.__astryxTabBarCopy) return;
  window.__astryxTabBarCopy = true;
  if (location.hostname !== 'm.facebook.com') return;

  var STORE = 'astryxTabBar';
  var BAR_ID = 'astryx-tab-bar-copy';
  var PAD = 'data-astryx-tab-pad';
  // A tab's page by its key, the last word of its aria-label's name ("Notifications, 3 new, 4 of 5",
  // "Home feed, 1 of 5": "feed"; lower case and one-word "feed, 1 of 5" until 2026-12-15),
  // English whatever Facebook's language. A tab whose key isn't here is left out of the copy. Reels'
  // tab opens a reel (/reel/<id>); /reels/ is Facebook's way into it by a load (read on a phone, 2026-12-09).
  var PAGES = {
    feed: '/', friends: '/friends/', messages: '/messages/', reels: '/reels/', notifications: '/notifications/',
    marketplace: '/marketplace/', menu: '/bookmarks/', bookmarks: '/bookmarks/', video: '/watch/',
    watch: '/watch/', groups: '/groups/', profile: '/profile.php', dating: '/dating/', gaming: '/gaming/'
  };

  var style = document.createElement('style');
  (document.head || document.documentElement).appendChild(style);

  function tabKey(tab) {
    return (tab.getAttribute('aria-label') || '').split(',')[0].toLowerCase().replace(/[^a-z_ ]/g, '').trim().split(/ +/).pop();
  }

  // The tab's icon: its first glyph outside the badges (a badge's number is under a "hidden" key).
  function tabIcon(tab) {
    var spans = tab.querySelectorAll('span');
    for (var i = 0; i < spans.length; i++) {
      if ((spans[i].textContent || '').trim() && !spans[i].closest('[data-hidden-ref-key]')) return spans[i];
    }
    return null;
  }

  // Facebook's tab bar: the tab list with Home in it (a profile's or a Page's sections are a tab
  // list too).
  function mainTabBar() {
    var tabs = document.querySelectorAll('[role="tablist"] [role="tab"][aria-label]');
    for (var i = 0; i < tabs.length; i++) {
      if (tabKey(tabs[i]) === 'feed') return tabs[i].closest('[role="tablist"]');
    }
    return null;
  }

  // A group's screen (/groups/<id>/...), a post's (/story.php?story_fbid=..., as the feed's and a
  // Page's posts open, /permalink.php, /<name>/posts/<id>/), or a profile's or a Page's: its own
  // address (/profile.php?id=..., /people/<name>/<id>/, /<name>/) and its sections' tabs. Search
  // results (/search_results/) have a tab list too, without the main one: not a profile.
  function wantsCopy() {
    var path = location.pathname;
    if (/^\/(groups\/[^/]+|(story|permalink)\.php$|[^/]+\/posts\/[^/]+\/?$)/.test(path)) return true;
    return /^\/(profile\.php|people\/[^/]+\/[^/]+\/?|[^/]+\/?)$/.test(path) && !/^\/search/.test(path) &&
      !!document.querySelector('[role="tablist"] [role="tab"]');
  }

  // The page's theme (Facebook's light or dark mode), its background colour.
  function theme() {
    return (document.querySelector('meta[name="theme-color"]') || {}).content || '#ffffff';
  }

  // The icons' colour in the page's theme: as kept from a tab bar in that theme, else Facebook's
  // (grey on light, white on dark, read 2026-12-09) by the background's brightness.
  function iconColor(copy) {
    var color = (copy.colors || {})[theme()];
    if (color) return color;
    var m = /^#?([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})/i.exec(theme());
    var dark = m && parseInt(m[1], 16) * 0.299 + parseInt(m[2], 16) * 0.587 + parseInt(m[3], 16) * 0.114 < 128;
    return dark ? 'rgb(255, 255, 255)' : 'rgb(101, 103, 107)';
  }

  function saved() {
    try { return JSON.parse(localStorage.getItem(STORE)); } catch (e) { return null; }
  }

  // Facebook's tab bar as drawn, kept. A selected tab shows another glyph (Home's filled house,
  // blue): its plain one is kept from a page where it wasn't selected, else the selected one is.
  // The icons' colour is kept for each theme (Facebook's dark mode is chosen in its menu).
  function remember(list) {
    var tabs = [].slice.call(list.querySelectorAll('[role="tab"][aria-label]'));
    tabs.sort(function (a, b) { return a.getBoundingClientRect().left - b.getBoundingClientRect().left; });
    var old = saved() || {};
    var oldGlyphs = {};
    (old.tabs || []).forEach(function (t) { if (t.plain) oldGlyphs[t.key] = t.glyph; });
    // The tabs' height: the list's box can be taller (94 px on Notifications, its tabs 50).
    var height = Math.max.apply(null, [0].concat(tabs.map(function (t) { return Math.round(t.getBoundingClientRect().height); })));
    var bar = { height: height || old.height || 50, tabs: [] };
    tabs.forEach(function (tab) {
      var key = tabKey(tab);
      var icon = tabIcon(tab);
      if (!PAGES[key] || !icon) return;
      var selected = tab.getAttribute('aria-selected') === 'true';
      if (!selected && !bar.font) {
        var css = getComputedStyle(icon);
        bar.colors = {};
        Object.keys(old.colors || {}).forEach(function (t) { bar.colors[t] = old.colors[t]; });
        bar.colors[theme()] = css.color;
        bar.font = css.fontFamily;
        bar.size = css.fontSize;
      }
      var glyph = selected ? (oldGlyphs[key] || icon.textContent) : icon.textContent;
      bar.tabs.push({ key: key, glyph: glyph, plain: !selected || !!oldGlyphs[key] });
    });
    if (bar.tabs.length < 2) return;
    bar.colors = bar.colors || old.colors;
    bar.font = bar.font || old.font;
    bar.size = bar.size || old.size;
    var json = JSON.stringify(bar);
    if (json !== localStorage.getItem(STORE)) localStorage.setItem(STORE, json);
  }

  // The screen's fixed top bar (Back, the group's name, its buttons), found from its Back button
  // (scripts.js, as for its Settings gear): not by what's at the top of the screen, which is
  // Facebook's dimming layer while a sheet (the group's ⋯) is open.
  // Kept while it's on the page: finding it reads every span, and the page changes on every frame
  // while it scrolls.
  var header = null;
  function topBar() {
    if (header && header.isConnected && header.getClientRects().length) return header;
    header = null;
    var el = window.__astryxPageTopBar && window.__astryxPageTopBar();
    for (; el && el !== document.body; el = el.parentElement) {
      if (getComputedStyle(el).position === 'fixed') return (header = el);
    }
    return null;
  }

  // The page's list below the top bar, moved down by the copy's height. Facebook writes the list's
  // inline padding (the top bar's height) itself, so the copy's room is added by a rule of ours.
  function padList(screenBar, height) {
    var lists = screenBar.parentNode.querySelectorAll(':scope > [data-type="vscroller"]');
    var rules = [];
    for (var i = 0; i < lists.length; i++) {
      var own = parseFloat(lists[i].style.paddingTop) || 0;
      var pad = String(Math.round(own + height));
      if (lists[i].getAttribute(PAD) !== pad) lists[i].setAttribute(PAD, pad);
      rules.push('[' + PAD + '="' + pad + '"] { padding-top: ' + pad + 'px !important; }');
    }
    var css = rules.join('\n');
    if (style.textContent !== css) style.textContent = css;
  }

  function remove() {
    var bar = document.getElementById(BAR_ID);
    if (bar) bar.remove();
    var padded = document.querySelectorAll('[' + PAD + ']');
    for (var i = 0; i < padded.length; i++) padded[i].removeAttribute(PAD);
    if (style.textContent) style.textContent = '';
  }

  // "rgb(r, g, b)" at [alpha], for the line under the bar.
  function faded(color, alpha) {
    var m = /^rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(color || '');
    return m ? 'rgba(' + m[1] + ', ' + m[2] + ', ' + m[3] + ', ' + alpha + ')' : 'rgba(0, 0, 0, ' + alpha + ')';
  }

  function build(copy) {
    var bar = document.createElement('div');
    bar.id = BAR_ID;
    bar.setAttribute('role', 'navigation');
    bar.setAttribute('data-astryx-theme', theme());
    var color = iconColor(copy);
    // Next to the screen's bar, in Facebook's screen box, which takes no touches itself
    // (pointer-events: none, inherited): a tap went through to the post under the copy.
    // z-index 1 and placed right after the screen's bar: Facebook's sheets and their dimming,
    // later in the box at the same z-index, are drawn over it.
    bar.setAttribute('style', 'position: fixed; left: 0; width: 100%; height: ' + copy.height + 'px;' +
      ' display: flex; direction: ltr; z-index: 1; box-sizing: border-box; pointer-events: auto; background: ' + theme() + ';' +
      ' border-bottom: 1px solid ' + faded(color, 0.2) + ';');
    copy.tabs.forEach(function (t) {
      var a = document.createElement('a');
      a.href = PAGES[t.key];
      a.setAttribute('aria-label', t.key);
      a.setAttribute('data-astryx-tab', t.key);
      a.setAttribute('style', 'flex: 1; display: flex; align-items: center; justify-content: center;' +
        ' text-decoration: none; -webkit-tap-highlight-color: transparent;');
      var icon = document.createElement('span');
      icon.textContent = t.glyph;
      icon.setAttribute('style', 'font-family: ' + copy.font + '; font-size: ' + copy.size + ';' +
        ' color: ' + color + '; line-height: 1;');
      a.appendChild(icon);
      bar.appendChild(a);
    });
    return bar;
  }

  var remembered = 0;
  function update() {
    var list = mainTabBar();
    if (list) {
      // Read once a second at most: the feed changes on every frame while it scrolls.
      var now = Date.now();
      if (now - remembered >= 1000) {
        remembered = now;
        remember(list);
      }
      remove();
      return;
    }
    var copy = saved();
    var screenBar = copy && copy.tabs && wantsCopy() && topBar();
    if (!screenBar) {
      remove();
      return;
    }
    var bar = document.getElementById(BAR_ID);
    // Drawn again in a new theme: AMOLED black (amoled_black.js) turns the dark theme's colour
    // black after the page is drawn.
    if (!bar || bar.parentNode !== screenBar.parentNode || bar.getAttribute('data-astryx-theme') !== theme()) {
      if (bar) bar.remove();
      bar = build(copy);
      screenBar.parentNode.insertBefore(bar, screenBar.nextSibling);
    }
    var top = Math.round(screenBar.getBoundingClientRect().bottom) + 'px';
    if (bar.style.top !== top) bar.style.top = top;
    padList(screenBar, copy.height);
  }

  // A touch on the copy is the copy's. m.facebook.com handles every touch itself and cancels the
  // browser's click (a tap on a tab's link opened nothing): the copy's touches are taken first,
  // kept from Facebook's page, and a tab's tap (or click) opens its page. Started by the tap, the
  // load is a page Back comes back to.
  function inBar(e) {
    return e.target && e.target.closest ? e.target.closest('#' + BAR_ID) : null;
  }
  ['touchstart', 'touchmove', 'pointerdown', 'pointermove', 'pointerup', 'mousedown', 'mouseup'].forEach(function (type) {
    window.addEventListener(type, function (e) { if (inBar(e)) e.stopImmediatePropagation(); }, true);
  });
  // The tab is the one under the finger: Facebook's stylesheet takes touches off links and spans
  // (pointer-events: none), so the touch's target is the bar itself.
  function open(e) {
    var bar = inBar(e);
    if (!bar) return;
    e.stopImmediatePropagation();
    e.preventDefault();
    var point = e.changedTouches ? e.changedTouches[0] : e;
    var tabs = bar.querySelectorAll('[data-astryx-tab]');
    for (var i = 0; i < tabs.length; i++) {
      var box = tabs[i].getBoundingClientRect();
      if (point.clientX >= box.left && point.clientX < box.right) {
        location.href = tabs[i].href;
        return;
      }
    }
  }
  window.addEventListener('touchend', open, true);
  window.addEventListener('click', open, true);

  // Once a frame at most, after any change to the page (a new screen comes in-page).
  var scheduled = false;
  function schedule() {
    if (scheduled) return;
    scheduled = true;
    requestAnimationFrame(function () { scheduled = false; update(); });
  }
  update();
  new MutationObserver(schedule).observe(document.documentElement, { childList: true, subtree: true });
  window.addEventListener('popstate', schedule);
})();
