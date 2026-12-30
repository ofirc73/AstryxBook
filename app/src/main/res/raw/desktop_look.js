// Astryxbook, 2026
// "Follow the phone's dark mode" in Facebook's desktop pages (Messages, the creators; docs/decisions/0013;
// page_look.js has the mobile site's). A document-start script, after media_address.js;
// window.__astryxFollowDark, set before it, is the setting.
//
// The desktop site has both looks in every page and shows the one its classes name: __fb-dark-mode or
// __fb-light-mode on the page and again on some boxes in it. This changes them to the phone's. A box
// named otherwise than its page (a viewer that's always dark) stays, and so do the photo, video, reel
// and story pages, the story creator's with them: a story's colours are never touched.
(function () {
  if (window.top !== window || window.__astryxLook || /^m\./.test(location.hostname)) return;

  const DARK = '__fb-dark-mode', LIGHT = '__fb-light-mode';
  const NAMED = '.' + DARK + ', .' + LIGHT;
  const phone = window.matchMedia('(prefers-color-scheme: dark)');
  let follow = window.__astryxFollowDark === true;
  const root = document.documentElement;
  // Each element's look as Facebook gave it, and as it is now.
  const looks = new WeakMap();

  const named = (element) => element.classList.contains(DARK) ? DARK : element.classList.contains(LIGHT) ? LIGHT : null;
  const given = (element, current) => {
    const known = looks.get(element);
    if (known && known.now === current) return known;
    const fresh = { was: current, now: current };
    looks.set(element, fresh);
    return fresh;
  };

  const wantsLight = () => follow && !phone.matches;
  const left = () => !follow || window.__astryxMediaAddress() || /^\/messenger_media\b/.test(location.pathname);

  const setLook = (element) => {
    const current = named(element);
    const pages = named(root);
    if (!current || !pages) return;
    const look = given(element, current);
    const page = given(root, pages);
    const to = left() || look.was !== page.was ? look.was : phone.matches ? DARK : LIGHT;
    if (to === current) return;
    look.now = to;
    element.classList.replace(current, to);
  };

  // The browser's own parts (a scroll bar, a form's fields), which go by the page's <meta>.
  const scheme = new CSSStyleSheet();
  document.adoptedStyleSheets = [...document.adoptedStyleSheets, scheme];
  let schemeNow = '';
  const setScheme = () => {
    const pages = named(root);
    const css = !pages || given(root, pages).was === pages ? '' : `:root { color-scheme: ${pages === DARK ? 'dark' : 'light'} !important; }`;
    if (css === schemeNow) return;
    scheme.replaceSync(schemeNow = css);
    setTheme();
  };
  // The bars' and the gear's colour (scripts.js): the page comes with its own look's, and Facebook
  // sets it by the shown look only later in the load. Its own two values, read 2026-12-30.
  const THEME = 'meta[name="theme-color"]';
  const setTheme = () => {
    const theme = document.querySelector(THEME);
    if (theme) theme.content = named(root) === DARK ? '#252728' : '#FFFFFF';
  };

  const setAll = () => {
    setLook(root);
    document.querySelectorAll(NAMED).forEach(setLook);
    setScheme();
  };

  let address = location.pathname;
  new MutationObserver((changes) => {
    if (address !== location.pathname) {
      address = location.pathname;
      return setAll();
    }
    for (const change of changes) {
      for (const node of change.addedNodes) {
        if (node.nodeType !== Node.ELEMENT_NODE) continue;
        if (node.matches(NAMED)) setLook(node);
        if (schemeNow && node.matches(THEME)) setTheme();
        if (node.firstElementChild) node.querySelectorAll(NAMED).forEach(setLook);
      }
    }
  }).observe(document, { childList: true, subtree: true });
  // Facebook naming the page itself anew.
  new MutationObserver(setAll).observe(root, { attributes: true, attributeFilter: ['class'] });
  phone.addEventListener('change', setAll);

  window.__astryxLook = {
    /** The setting, changed with the page open. */
    follow(yes) { follow = yes; setAll(); },
    /** Whether the page should look light: amoled_black.js then leaves it alone. */
    wantsLight,
    /** Whether the page shows another look than the one Facebook sent. */
    lightens: () => { const pages = named(root); return !!pages && given(root, pages).was !== pages && pages === LIGHT; },
  };
  setAll();
})();
