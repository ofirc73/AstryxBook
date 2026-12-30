// Astryxbook, 2026
// "Follow the phone's dark mode" in m.facebook.com's pages (docs/decisions/0013). A document-start
// script, after media_address.js; window.__astryxFollowDark, set before it, is the setting.
//
// Facebook's server sends every page in the look the account has chosen: light, or dark with the class
// dark-mode on its screens. The phone light and the page dark: this lightens the page, with one style
// sheet of its own that gives each of the page's dark greys Facebook's light one, before the page is
// drawn. The phone dark and the page light: the WebView darkens the page itself (algorithmic
// darkening, PageLook.kt); this only keeps it off pages that are dark already, photos and logos, and
// darkens the grey bands between posts, which it takes for dark.
// Nothing in the page or the account is changed, so without the sheet the page is Facebook's again.
//
// The viewers (photo, reel, story) stay black. A screen whose text turns out unreadable ends the
// lightening until the app starts anew: never a page lightened by half.
(function () {
  if (window.top !== window || window.__astryxLook || !/^m\./.test(location.hostname)) return;

  const OFF_KEY = 'astryxLightenOff'; // sessionStorage: as long as the app's WebView
  const ICONS_KEY = 'astryxLightIcons'; // localStorage: Facebook's pictures seen so far, 1 for a white one
  const MAX_ICONS = 300;

  const phone = window.matchMedia('(prefers-color-scheme: dark)');
  let follow = window.__astryxFollowDark === true;
  let pageDark = null; // null until the page shows one of Facebook's screens (the login page has none)
  let off = read(sessionStorage, OFF_KEY) === '1';
  let on = false;

  const newSheet = () => {
    const sheet = new CSSStyleSheet();
    sheet.disabled = true;
    document.adoptedStyleSheets = [...document.adoptedStyleSheets, sheet];
    return sheet;
  };
  // A WebView too old for the selectors below (Chrome 88) keeps Facebook's page as it is.
  const canLighten = CSS.supports('selector(:not(:is(a, b) *))');
  const recolor = newSheet();
  // What the WebView's darkening leaves alone.
  const undarkened = newSheet();
  undarkened.replaceSync('.dark-mode, img[src*="fbcdn.net/v/"], image { color-scheme: only light; }');

  function read(storage, key) { try { return storage.getItem(key); } catch (e) { return null; } }
  function write(storage, key, value) { try { storage.setItem(key, value); } catch (e) {} }
  const tell = (message) => {
    if (window.AstryxPage) window.AstryxPage.postMessage(JSON.stringify(message));
  };

  // [red, green, blue, alpha] of a colour as Facebook writes them, else null.
  const parse = (text) => {
    let m = /^\s*rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*(?:,\s*([\d.]+)\s*)?\)/.exec(text);
    if (m) return [+m[1], +m[2], +m[3], m[4] === undefined ? 1 : +m[4]];
    m = /^\s*#([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})\s*$/i.exec(text);
    return m && [parseInt(m[1], 16), parseInt(m[2], 16), parseInt(m[3], 16), 1];
  };
  const isGrey = (c) => Math.max(c[0], c[1], c[2]) - Math.min(c[0], c[1], c[2]) <= 14;

  // A dark surface's (or line's) light colour, by its green; null leaves it. Facebook's dark greys on
  // m.facebook.com, read 2026-12-30: 5 and 16 behind the cards, 24 to 38 the cards, 50 to 62 buttons
  // and boxes, 101 to 104 lines. Pure black and 17 are what pictures and videos lie on.
  const lightSurface = (c) => {
    const l = c[1];
    if (!isGrey(c) || l === 0 || l === 17 || c[3] === 0) return null;
    if (c[3] < 1) return l > 200 ? `rgba(0, 0, 0, ${Math.min(c[3] * 0.6, 0.12).toFixed(3)})` : null;
    if (l <= 8) return '#bcc0c4';
    if (l <= 16) return '#c9ccd1';
    if (l <= 32) return '#f0f2f5';
    if (l <= 42) return '#ffffff';
    if (l <= 80) return '#e7e9ee';
    if (l <= 125) return '#ced0d4';
    return null;
  };
  // Light text's dark colour, and the light blue of links as Facebook's light pages have it.
  const darkText = (c) => {
    const l = c[1];
    if (!isGrey(c)) return c[2] >= 200 && c[0] > 8 && c[0] < 140 ? '#0064d1' : null;
    if (l >= 225) return '#050505';
    if (l >= 200) return '#444950';
    if (l >= 130) return '#65676b';
    return null;
  };
  // A light page's bands between posts (#b0b3b8 to #c9ccd1, read 2026-12-30) have Facebook's own dark
  // colour for them; the WebView darkens only what's lighter.
  const darkBand = (c) => isGrey(c) && c[3] === 1 && c[1] >= 170 && c[1] <= 205 ? '#050505' : null;
  // Surfaces that stay as they are, and so does the text on them: coloured ones and black. Not a pale
  // one, like the light blue row of a comment opened from its notification: that's light already, and
  // the comment's dark bubble on it isn't.
  const isPale = (c) => Math.min(c[0], c[1], c[2]) >= 200;
  const staysAsIs = (c) => c[3] >= 0.5 && (isGrey(c) ? c[1] === 0 || c[1] === 17 : !isPale(c));
  // The dark over a post's last photo, for the number of the others on it.
  const isVeil = (c) => isGrey(c) && c[1] === 0 && c[3] > 0 && c[3] < 0.5;

  // What the page has colours in, as found: rules of its own style sheets ("selector|property"), and
  // inline styles, each by how it's written ("^" at the attribute's start, ";" after another one).
  const rules = new Map();
  const inline = new Map();
  const icons = new Map(Object.entries(JSON.parse(read(localStorage, ICONS_KEY) || '{}')));
  let changed = false;

  const INLINE = /(^|;)(\s*(color|background-color|background|--nbc|--placeholder-color|border-color)\s*:\s*(#[0-9a-fA-F]{6}(?![0-9a-fA-F])|rgba?\([^)]*\)))/g;
  const WITH_COLOR = '[style*="color"], [style*="--nbc"], [style*="background"]';

  const readInline = (element) => {
    const style = element.getAttribute('style');
    if (!style) return;
    for (const m of style.matchAll(INLINE)) {
      const key = (m[1] ? ';' : '^') + m[2];
      if (inline.has(key)) continue;
      inline.set(key, { property: m[3], color: parse(m[4]) });
      changed = true;
    }
  };

  const PROPERTIES = ['color', 'background-color', 'border-top-color'];
  // Facebook paints a box's colour on its ::before (.bg-s12), some rows' on their ::after (.otf-…),
  // and its own style sheets have a few colours for .dark-mode.
  const PAINTS = /^\.(bg-s|otf-)\d+(::before|::after)$/;
  const readSheet = (sheet) => {
    let list;
    try { list = sheet && sheet.cssRules; } catch (e) { return; }
    if (!list) return;
    for (const rule of list) {
      const selector = rule.selectorText;
      if (!selector || !(PAINTS.test(selector) || selector.includes('.dark-mode'))) continue;
      for (const property of PROPERTIES) {
        const value = rule.style.getPropertyValue(property);
        const color = value && parse(value);
        if (!color) continue;
        const key = selector + '|' + property;
        const old = rules.get(key);
        // The last rule wins, as in the page.
        if (old && old.value === value) continue;
        rules.set(key, { selector, property: property === 'border-top-color' ? 'border-color' : property, color, value });
        changed = true;
      }
    }
  };

  // Facebook's own pictures (rsrc.php) come white for its dark pages: the wordmark, some icons. One
  // that's all one light grey is inverted. They're readable (served for any origin), looked at once.
  const ICON = 'img[src*="/rsrc.php/"]';
  const iconName = (src) => src.split('/rsrc.php/')[1].replace(/["\\?#].*/, '');
  const readIcon = (img) => {
    const src = img.getAttribute('src');
    if (!src || !src.includes('/rsrc.php/') || job() !== 'lighten') return;
    const name = iconName(src);
    if (icons.has(name)) return;
    icons.set(name, 0);
    const copy = new Image();
    copy.crossOrigin = 'anonymous';
    copy.onload = () => {
      if (!isWhitePicture(copy)) return saveIcons();
      icons.set(name, 1);
      saveIcons();
      changed = true;
      update();
    };
    copy.src = src;
  };
  const isWhitePicture = (image) => {
    try {
      const canvas = document.createElement('canvas');
      const width = canvas.width = Math.min(image.naturalWidth, 64);
      const height = canvas.height = Math.min(image.naturalHeight, 64);
      const context = canvas.getContext('2d');
      context.drawImage(image, 0, 0, width, height);
      const data = context.getImageData(0, 0, width, height).data;
      let solid = 0;
      for (let i = 0; i < data.length; i += 4) {
        if (data[i + 3] < 200) continue;
        solid++;
        if (data[i + 1] < 200 || !isGrey(data.subarray(i, i + 3))) return false;
      }
      // Not a white card or photo: most of an icon's box is empty.
      return solid > 0 && solid < width * height * 0.9;
    } catch (e) { return false; }
  };
  const saveIcons = () => write(localStorage, ICONS_KEY, JSON.stringify(Object.fromEntries([...icons].slice(-MAX_ICONS))));

  const attribute = (key) => {
    const text = key.slice(1).replace(/["\\]/g, '\\$&').replace(/\n/g, '\\a ');
    return key[0] === '^' ? `[style^="${text}"]` : `[style*=";${text}"]`;
  };

  // The style sheet for a light page the WebView darkens.
  const bandsCss = () => [...rules.values()]
    .filter(({ selector, property, color }) => property === 'background-color' && PAINTS.test(selector) && darkBand(color))
    .map(({ selector, color }) => `${selector} { background-color: ${darkBand(color)} !important; }`).join('\n');

  // The style sheet that lightens a dark page, from all that was found.
  const lightCss = () => {
    const kept = ['[style*="text-shadow"]', '[data-markup-text-ref-key$=".count"]',
      // The text at the bottom of a story's card, moved up onto the card's dark gradient.
      '[style*="linear-gradient(to bottom, rgba(0,0,0"] + [style*="margin-top:-"]'];
    for (const { selector, property, color } of rules.values()) {
      if (property !== 'background-color' || !PAINTS.test(selector)) continue;
      const box = selector.replace(/::.*/, '');
      if (staysAsIs(color)) kept.push(box);
      // The photo's box, the veil and the number's box are next to each other in the page.
      if (isVeil(color)) kept.push(`:has(> img) + ${box} ~ *`);
    }
    for (const [key, { property, color }] of inline) {
      if (!property.startsWith('background') || !color || !staysAsIs(color)) continue;
      // A post in big letters: its text is next to its background in the page, moved up onto it.
      kept.push(attribute(key), `${attribute(key)} + [style*="margin-top:-"]`);
    }
    const there = kept.join(',');
    const outside = `:not(:is(${there}) *):not([style*="text-shadow"])`;
    const lines = ['.dark-mode textarea, .dark-mode input { --placeholder-color: #65676b !important; }',
      '.dark-mode ::placeholder { color: #65676b !important; }'];
    for (const { selector, property, color } of rules.values()) {
      const paint = PAINTS.test(selector);
      let to = property === 'color' ? darkText(color) : lightSurface(color);
      // The veil over a dark page that loads.
      if (!to && !paint && property === 'background-color' && isGrey(color) && color[1] > 20 && color[1] < 45) {
        to = `rgba(255, 255, 255, ${color[3]})`;
      }
      if (to) lines.push(`${paint ? selector.replace('::', outside + '::') : selector} { ${property}: ${to} !important; }`);
    }
    for (const [key, { property, color }] of inline) {
      const text = property === 'color' || property === '--placeholder-color';
      const to = color && (text ? darkText(color) : lightSurface(color));
      if (to) lines.push(`${attribute(key)}${outside}${text ? `:not(:is(${there}))` : ''} { ${property}: ${to} !important; }`);
    }
    const white = [...icons].filter(([, isWhite]) => isWhite).map(([name]) => `img[src*="${name}"]${outside}`);
    if (white.length) lines.push(`${white.join(',')} { filter: invert(1); }`);
    return lines.join('\n');
  };

  // The page's theme colour, which the app's bars, the gear and the tab bar's copy go by.
  let themeWas = null;
  const updateThemeColor = () => {
    const meta = document.querySelector('meta[name="theme-color"]');
    if (!meta) return;
    const color = parse(meta.content);
    if (on && color && lightSurface(color)) {
      themeWas = meta.content;
      meta.content = '#ffffff';
    } else if (!on && themeWas !== null) {
      if (meta.content === '#ffffff') meta.content = themeWas;
      themeWas = null;
    }
  };

  const wantsLight = () => follow && !phone.matches;

  // What there is to do for the page: 'lighten' it, darken its 'bands', or nothing (null).
  const job = () => {
    if (!follow || pageDark === null || pageDark === phone.matches || !canLighten) return null;
    if (!pageDark) return 'bands';
    return off || window.__astryxAmoled === 'black' ? null : 'lighten';
  };

  let doing = null;
  let written = null; // the job the sheet is written for
  const update = () => {
    undarkened.disabled = !follow;
    const next = window.__astryxMediaAddress() ? null : job();
    if (next && (changed || next !== written)) {
      changed = false;
      written = next;
      recolor.replaceSync(next === 'lighten' ? lightCss() : bandsCss());
    }
    if (next !== doing) {
      doing = next;
      on = doing === 'lighten';
      recolor.disabled = !doing;
    }
    updateThemeColor();
    if (on) checkScreen();
  };

  // The look of Facebook's screens, which is the account's: the same on every one of them.
  let screen = null;
  const readLook = () => {
    if (screen && screen.isConnected) return;
    const screens = document.querySelectorAll('[data-mcomponent="MScreen"]');
    if (!screens.length) return;
    screen = screens[screens.length - 1];
    const dark = screen.classList.contains('dark-mode');
    if (dark === pageDark) return;
    pageDark = dark;
    tell({ call: 'pageLook', dark });
  };

  // Everything in an added element, once.
  const readElement = (element) => {
    if (element.tagName === 'STYLE') return readSheet(element.sheet);
    if (element.matches(ICON)) readIcon(element);
    readInline(element);
    if (!element.firstElementChild) return;
    element.querySelectorAll('style').forEach((style) => readSheet(style.sheet));
    element.querySelectorAll(WITH_COLOR).forEach(readInline);
    element.querySelectorAll(ICON).forEach(readIcon);
  };

  // Runs before the browser draws what changed, so a dark page is never seen on its way to light.
  // Reads only what changed, and nothing at all while there's nothing to do.
  let everything = true; // still to be read
  const readChanges = (changes) => {
    readLook();
    if (!job()) {
      everything = true;
    } else if (everything) {
      everything = false;
      for (const sheet of document.styleSheets) readSheet(sheet);
      readElement(document.documentElement);
    } else {
      for (const change of changes) {
        if (change.type === 'attributes') {
          if (change.attributeName === 'src') { if (change.target.matches(ICON)) readIcon(change.target); }
          else readInline(change.target);
        } else if (change.target.tagName === 'STYLE') {
          readSheet(change.target.sheet);
        } else {
          for (const node of change.addedNodes) if (node.nodeType === Node.ELEMENT_NODE) readElement(node);
        }
      }
    }
    update();
  };

  // Whether the lightened screen can be read: each text and icon on it (Facebook's icons are letters of
  // its own font) against what's painted behind it. Only what the page itself shows readable counts.
  // A bad screen is looked at again before anything is done: it may have been half loaded.
  const CHECK_AFTER_MS = [700, 3000];
  const AGAIN_AFTER_MS = 2000;
  const MIN_LOW = 2;
  const LOW = 1.7;
  const MAX_TEXTS = 150;
  let checked = '';
  const checkScreen = () => {
    const screens = document.querySelectorAll('[data-mcomponent="MScreen"]');
    const screen = location.pathname + '#' + (screens.length && screens[screens.length - 1].getAttribute('data-screen-id'));
    if (screen === checked) return;
    checked = screen;
    CHECK_AFTER_MS.forEach((ms) => setTimeout(check, ms, screen));
  };

  const brightness = (c) => {
    const [r, g, b] = c.map((v) => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); });
    return 0.2126 * r + 0.7152 * g + 0.0722 * b;
  };
  const contrast = (a, b) => {
    const x = brightness(a), y = brightness(b);
    return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
  };

  const texts = () => {
    const found = [];
    const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
    const range = document.createRange();
    while (found.length < MAX_TEXTS && walker.nextNode()) {
      const node = walker.currentNode;
      const parent = node.parentElement;
      if (!node.data.trim() || !parent || !parent.closest('[data-mcomponent="MScreen"]')) continue;
      range.selectNodeContents(node);
      const box = range.getBoundingClientRect();
      const x = box.left + box.width / 2, y = box.top + box.height / 2;
      if (box.width < 2 || box.height < 2 || x < 0 || y < 0 || x > innerWidth || y > innerHeight) continue;
      const style = getComputedStyle(parent);
      if (style.visibility === 'hidden' || style.textShadow !== 'none') continue;
      found.push({ element: parent, x, y });
    }
    return found;
  };

  // The elements that paint something on screen, in the page's order.
  const painters = () => [...document.querySelectorAll('[class*="bg-s"], [class*="otf-"], [style*="background"], img, video, canvas')]
    .map((element) => ({ element, box: element.getBoundingClientRect() }))
    .filter(({ box }) => box.width > 0 && box.height > 0 && box.bottom > 0 && box.top < innerHeight);

  // The texts that can't be told from what's behind them, with both colours. Over a picture there's no telling.
  const unreadable = (list, painted) => {
    const colors = new Map();
    const layers = (element) => {
      if (colors.has(element)) return colors.get(element);
      let own = [null];
      if (!/^(IMG|VIDEO|CANVAS)$/.test(element.tagName)) {
        const style = getComputedStyle(element);
        own = style.backgroundImage !== 'none' ? [null] : [style, getComputedStyle(element, '::before'), getComputedStyle(element, '::after')]
          .filter((s, i) => !i || s.content !== 'none').map((s) => parse(s.backgroundColor)).filter((c) => c && c[3] > 0);
      }
      colors.set(element, own);
      return own;
    };
    return list.flatMap(({ element, x, y }) => {
      let behind = null;
      for (const painter of painted) {
        const { box } = painter;
        if (x < box.left || x > box.right || y < box.top || y > box.bottom) continue;
        if (!painter.element.contains(element) &&
          !(painter.element.compareDocumentPosition(element) & Node.DOCUMENT_POSITION_FOLLOWING)) continue;
        for (const color of layers(painter.element)) {
          if (!color) behind = null;
          else if (color[3] === 1) behind = color;
          else if (behind) behind = [0, 1, 2].map((i) => color[i] * color[3] + behind[i] * (1 - color[3]));
        }
      }
      const text = parse(getComputedStyle(element).color);
      if (!behind || !text || text[3] <= 0.5 || contrast(text.slice(0, 3), behind.slice(0, 3)) >= LOW) return [];
      return { element, x, y, colors: [text, behind].map((c) => c.slice(0, 3).map(Math.round).join(' ')).join(' on ') };
    });
  };

  const check = (screen, again) => {
    if (!on || checked !== screen) return;
    const list = texts();
    const painted = painters();
    let low = unreadable(list, painted);
    if (low.length) {
      // As Facebook sent it, for the same texts; nothing is drawn in between.
      recolor.disabled = true;
      const before = new Set(unreadable(low, painted).map((text) => text.element));
      recolor.disabled = false;
      low = low.filter((text) => !before.has(text.element));
    }
    const colors = [...new Set(low.map((text) => text.colors))].slice(0, 3).join(', ');
    look.lastCheck = { screen: location.pathname, texts: list.length, low: low.map((t) => t.element.textContent.trim().slice(0, 20)), colors };
    if (low.length < MIN_LOW || (low.length < 3 && low.length * 10 <= list.length)) return;
    if (!again) { setTimeout(check, AGAIN_AFTER_MS, screen, true); return; }
    off = true;
    write(sessionStorage, OFF_KEY, '1');
    tell({ call: 'lightenOff', screen: location.pathname, low: low.length, texts: list.length, colors });
    update();
  };

  const look = window.__astryxLook = {
    /** The setting, changed with the page open. */
    follow(yes) {
      if (yes && !follow) { off = false; write(sessionStorage, OFF_KEY, ''); }
      follow = yes;
      readChanges([]);
    },
    /** Whether the page should look light: amoled_black.js then leaves it alone. */
    wantsLight,
    /** Whether the page is being lightened. */
    lightens: () => on,
    lastCheck: null,
  };

  new MutationObserver(readChanges).observe(document, {
    childList: true, subtree: true, attributes: true, attributeFilter: ['style', 'content', 'src'],
  });
  // Facebook's own style sheets, once loaded.
  document.addEventListener('load', (event) => {
    if (event.target.tagName !== 'LINK' || everything) return;
    readSheet(event.target.sheet);
    update();
  }, true);
  phone.addEventListener('change', () => {
    readChanges([]);
    // AMOLED Black (amoled_black.js) paints a page for good, or left it alone: a dark page then gets
    // the phone's new look when it's loaded again, here at Home's top with nothing typed, else with
    // the next page.
    const typed = () => [...document.querySelectorAll('input, textarea, [contenteditable="true"]')]
      .some((field) => (field.value || field.textContent || '').trim());
    if (follow && pageDark && window.__astryxAmoled && location.pathname === '/' && window.scrollY < 300 && !typed()) location.reload();
  });
  window.addEventListener('popstate', () => readChanges([]));
  readChanges([]);
})();
