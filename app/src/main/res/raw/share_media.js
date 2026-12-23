// Shares photos and videos from another app into Facebook's own composer (ShareMedia.kt).
// Run by the app, with window.__astryxShareTarget set: 'feed' on m.facebook.com's Home, 'profile'
// on the user's mobile profile, 'group' on the mobile groups (the user picks one), 'story' on the
// desktop site's story creator (www.facebook.com/stories/create) and 'reel' on its reels page
// (both in the Messages layer). The user writes the caption and posts (or saves the profile
// picture), unless the share is an auto one (below).
//
// The files come from the app through the AstryxShare message listener (ShareMediaBridge.kt):
// a header (JSON) and then each file's bytes (an ArrayBuffer, or base64 on WebViews without
// binary messages). Facebook's pages take files through a hidden <input type="file">:
// - Feed: the Photo button sets the input up and clicks it, which would open Android's picker.
//   The click is intercepted and the input gets the shared photos instead. The button is found
//   by its icon (a font glyph, the same in every language), or its English label.
//   A group's composer works the same way, once the user has opened the group: opened empty from
//   its own box ("Write something..."), its Photos button takes them all in one change. Given one by
//   one (its Photo button's input takes one file), the earlier ones were drawn empty, data:,
//   (Facebook's thumbnails, read on the emulator 2026-12-08), so its Photo button is only the fallback.
// - Profile picture: the profile picture (a large square button) opens a menu whose Upload photo
//   (found by its icon) clicks the input; that click gets the shared photo, and Facebook shows its
//   preview with Update.
// - Story: the creator's input is ready when the page shows; it gets one file at a time. When
//   the page is back to choosing a story (after Share to story or Discard), the next one comes.
//   (story_layout.js lays that page out like the Facebook app's story editor.)
// - Reel: the reels page's Create reel (found by its icon) opens the creator, whose video input
//   gets the shared video.
// An auto share (window.__astryxShareAuto: the user pressed Share on the app's native share
// screen, which drew any text onto the photos) goes on to post, the user's own press done for
// them: a story's Share to story once its editor is ready (its song, storySong, then its alternative
// text and AI label put in first, storyExtras; also before the user's own edits in Facebook's
// editor), a feed post's text
// (window.__astryxShareCaption) typed and its Post tapped. Never without that.
// ES5 on purpose, like the PiP scripts.
(function () {
  var target = window.__astryxShareTarget;
  var bridge = window.AstryxShare;
  // One run per share on a page (the app runs this on every page that loads until the files are
  // taken). A feed share opened from Home stays on Home's page, so a later share runs there too:
  // each share has its own id (window.__astryxShareId), and a run whose share was replaced stops.
  var share = window.__astryxShareId || 1;
  var auto = !!window.__astryxShareAuto;
  if (!target || !bridge || window.__astryxShareRunning === share) return;
  window.__astryxShareRunning = share;
  function replaced() { return window.__astryxShareRunning !== share; }

  var PHOTO_ICON = String.fromCharCode(0xDB8C, 0xDE3C); // U+F323C, the Photo button's icon
  var UPLOAD_ICON = String.fromCharCode(0xDB85, 0xDEE6); // U+F16E6, the profile menu's Upload photo
  // The composer's own "add a photo" buttons: "Add more photos" (U+F18BB, feed) and "Add or remove
  // photos" (U+F20C5, a group).
  var ADD_PHOTO_ICONS = [String.fromCharCode(0xDB86, 0xDCBB), String.fromCharCode(0xDB88, 0xDCC5)];
  var ADD_STEP_MS = 1500;
  // The start of the path of the desktop Create reel button's icon (a clapperboard).
  var REEL_ICON_PATH = 'M5.79 1.016';
  var GROUP_PICK_MS = 10 * 60 * 1000; // the app gives up a group share after that too
  var FIND_MS = window.__astryxShareFindMs || 20000; // tests shorten it
  var TAKE_MS = 5000;
  var REEL_MIN_WIDTH = 600;
  var REEL_MAX_WIDTH = 1200;

  var inbox = [];
  var waiting = null;
  bridge.onmessage = function (event) {
    inbox.push(event.data);
    flush();
  };
  function flush() {
    if (waiting && inbox.length) {
      var callback = waiting;
      waiting = null;
      callback(inbox.shift());
    }
  }
  function receive(callback) {
    waiting = callback;
    flush();
  }
  function send(message) {
    message.target = target;
    message.share = share;
    bridge.postMessage(JSON.stringify(message));
  }

  function toBlob(data, type, base64) {
    if (!base64) return new Blob([data], { type: type });
    var binary = atob(data);
    var bytes = new Uint8Array(binary.length);
    for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
    return new Blob([bytes], { type: type });
  }

  // Asks the app for files ('all' or 'next'); calls back with the File objects and the header (no
  // files when none are left). Files the app sent but couldn't read are reported as failed, not
  // passed on as none left: the share then ended as if done, and the user saw nothing happen.
  function receiveFiles(call, done) {
    send({ call: call });
    receive(function (text) {
      var header;
      try { header = JSON.parse(text); } catch (e) { send({ call: 'failed', reason: 'unreadable' }); return; }
      if (header.done) { done([], header); return; }
      // Each file comes in pieces, then its end ({"end":true}, with "failed" when the app couldn't
      // read it whole: dropped). A piece is never a JSON text (bytes, or base64, which has no "{").
      var files = [];
      var index = 0;
      (function nextFile() {
        if (index >= header.count) {
          if (files.length) done(files, header);
          else send({ call: 'failed', reason: 'unreadable' });
          return;
        }
        var meta = header.files[index++];
        var parts = [];
        (function nextPart() {
          receive(function (data) {
            if (typeof data === 'string' && data.charAt(0) === '{') {
              var end = {};
              try { end = JSON.parse(data); } catch (e) {}
              var blob = new Blob(parts, { type: meta.type });
              if (!end.failed && blob.size > 0) files.push(new File([blob], meta.name, { type: meta.type, lastModified: Date.now() }));
              nextFile();
              return;
            }
            parts.push(toBlob(data, meta.type, header.base64));
            nextPart();
          });
        })();
      })();
    });
  }

  // A note over the composer while Facebook prepares the shared photos (it resizes each one and
  // draws its preview, a few seconds for a phone's full-size photo), until their previews are
  // all there or no more come (whenPreviewed). Its text comes from the app (window.__astryxShareAdding).
  var ADDING_ID = 'astryx-share-adding';
  // The previews are data: images, so this works in any language.
  function previews() {
    return Array.prototype.slice.call(document.querySelectorAll('img[src^="data:image"]'));
  }
  // How many photos show, those images aside that were on the page [before]. Told apart by their
  // pictures: the composer can show one photo twice.
  function previewsSince(before) {
    var pictures = [];
    previews().forEach(function (image) {
      if (before.indexOf(image) === -1 && pictures.indexOf(image.src) === -1) pictures.push(image.src);
    });
    return pictures.length;
  }
  // The photos given to the page: how many previews they make (the same photo twice makes one), and
  // the images that were on the page before them. Two files are the same photo only when their bytes
  // are: different photos can have one size, and told apart by size they counted as one, so Post went
  // out with the last still loading. count is null until the files are compared; one that can't be
  // read counts as a photo of its own (a share then fails rather than posts early).
  var given = null;
  function photosGiven(files) {
    var photos = { count: null, before: previews() };
    var kept = [];
    files.reduce(function (done, file) {
      return done.then(function () {
        return kept.reduce(function (found, other) {
          return found.then(function (same) { return same || (other.size === file.size && sameBytes(other, file, 0)); });
        }, Promise.resolve(false)).then(function (same) { if (!same) kept.push(file); });
      });
    }, Promise.resolve()).then(function () { photos.count = kept.length; },
      function () { photos.count = files.length; });
    return photos;
  }
  // Whether two files of one size hold the same bytes, read a piece at a time from [at] (only files
  // of one size are read: a video's whole bytes would fill the page's memory).
  var COMPARE_PIECE = 4 * 1024 * 1024;
  function sameBytes(a, b, at) {
    if (at >= a.size) return Promise.resolve(true);
    var end = at + COMPARE_PIECE;
    return Promise.all([a.slice(at, end).arrayBuffer(), b.slice(at, end).arrayBuffer()]).then(function (pieces) {
      var x = new Uint8Array(pieces[0]), y = new Uint8Array(pieces[1]);
      for (var i = 0; i < x.length; i++) if (x[i] !== y[i]) return false;
      return sameBytes(a, b, end);
    });
  }
  // done(true) once every photo of [photos] (photosGiven) shows its preview; done(false) when none
  // came for ADDING_MS, or not all within ADDING_MOST_MS (the app gives a share up after 2 minutes,
  // NATIVE_SHARE_SEND_MS: one posted after that was said to have failed).
  var ADDING_MS = window.__astryxShareAddingMs || 30000; // tests shorten it
  var ADDING_MOST_MS = 90000;
  function whenPreviewed(photos, done) {
    var started = Date.now();
    var last = started;
    var shown = 0;
    (function check() {
      var now = previewsSince(photos.before);
      if (photos.count !== null && now >= photos.count) { done(true); return; }
      if (now > shown) { shown = now; last = Date.now(); }
      if (Date.now() - last > ADDING_MS || Date.now() - started > ADDING_MOST_MS) { done(false); return; }
      setTimeout(check, 250);
    })();
  }
  function showAdding(photos) {
    var text = window.__astryxShareAdding;
    if (!text || document.getElementById(ADDING_ID)) return;
    var note = document.createElement('div');
    note.id = ADDING_ID;
    note.setAttribute('role', 'status');
    note.textContent = text;
    note.style.cssText = 'position:fixed;left:50%;bottom:24px;transform:translateX(-50%);z-index:2147483647;' +
      'max-width:calc(100% - 32px);box-sizing:border-box;padding:10px 18px;border-radius:20px;' +
      'background:rgba(32,33,36,0.92);color:#fff;font:500 14px/20px system-ui,sans-serif;' +
      'text-align:center;box-shadow:0 2px 8px rgba(0,0,0,0.3);pointer-events:none;';
    document.body.appendChild(note);
    whenPreviewed(photos, function () { if (note.parentNode) note.parentNode.removeChild(note); });
  }

  function giveFiles(input, files) {
    var transfer = new DataTransfer();
    for (var i = 0; i < files.length; i++) transfer.items.add(files[i]);
    input.files = transfer.files;
    input.dispatchEvent(new Event('input', { bubbles: true }));
    input.dispatchEvent(new Event('change', { bubbles: true }));
  }

  // Calls back with what find() returns once it returns something, or null after ms.
  function waitFor(find, ms, callback) {
    var started = Date.now();
    (function check() {
      if (replaced()) return;
      var found = find();
      if (found) { callback(found); return; }
      if (ms && Date.now() - started > ms) { callback(null); return; }
      setTimeout(check, 200);
    })();
  }

  // The composer's Photo button: a button (Home) or a bare action container (a group's page, no
  // button role), whose text starts with the Photo icon. The innermost one: a container holding
  // the whole composer starts with that icon only when the button is its first content.
  function photoButton() {
    var buttons = document.querySelectorAll('[role="button"], [data-action-id]');
    var found = null;
    for (var i = 0; i < buttons.length; i++) {
      var text = (buttons[i].textContent || '').replace(/^\s+/, '');
      if (text.indexOf(PHOTO_ICON) === 0 || buttons[i].getAttribute('aria-label') === 'Photo') {
        if (!found || found.contains(buttons[i])) found = buttons[i];
      }
    }
    return found;
  }

  // Presses button, whose page then clicks a hidden file input (which would open Android's
  // picker): that click gets the files instead. Reports whether the page took them.
  // A single-file input (a group's composer) gets the first file; the composer that opens then
  // takes the others one at a time through its own add-photo button (it keeps one file per
  // change, even once its input allows several).
  function answerFileClick(button, files) {
    var rest = [];
    given = photosGiven(files);
    var taken = whenFileClicked(function (input) {
      if (input.multiple) {
        giveFiles(input, files);
      } else {
        giveFiles(input, files.slice(0, 1));
        rest = files.slice(1);
      }
    });
    button.click();
    // The composer opens with the first photo given (before TAKE_MS): the note shows from then.
    waitFor(taken, TAKE_MS, function (ok) { if (ok) showAdding(given); });
    setTimeout(function () {
      if (!taken()) { notTaken(taken); return; }
      addOneByOne(rest);
    }, TAKE_MS);
  }

  // Answers the page's next click on a file input (which would open Android's picker) with
  // answer(input); returns a function telling whether that happened, whose stop() gives up (as
  // TAKE_MS does). A share whose answer is given up passes clicks on: one put back over a later
  // share's answer (two shares within TAKE_MS) answered the user's own tap with the old files.
  function whenFileClicked(answer) {
    var nativeClick = HTMLInputElement.prototype.click;
    var taken = false;
    function answering() {
      if (this.type !== 'file' || answering.__astryxStopped) return nativeClick.apply(this, arguments);
      stop();
      taken = true;
      answer(this);
    }
    answering.__astryxUnder = nativeClick;
    function stop() {
      answering.__astryxStopped = true;
      if (HTMLInputElement.prototype.click !== answering) return;
      var click = nativeClick;
      while (click.__astryxStopped) click = click.__astryxUnder;
      HTMLInputElement.prototype.click = click;
    }
    HTMLInputElement.prototype.click = answering;
    setTimeout(stop, TAKE_MS);
    var clicked = function () { return taken; };
    clicked.stop = stop;
    return clicked;
  }

  // A click whenFileClicked waited for didn't come: it stops answering now (a tap on the page's
  // own photo button after the app was told the share failed got the shared file) and says so.
  function notTaken(taken) {
    taken.stop();
    send({ call: 'failed', reason: 'notTaken' });
  }

  function addPhotoButton() {
    var buttons = document.querySelectorAll('[role="button"], [data-action-id]');
    var found = null;
    for (var i = 0; i < buttons.length; i++) {
      var text = (buttons[i].textContent || '').replace(/^\s+/, '');
      var byIcon = ADD_PHOTO_ICONS[0] === text.slice(0, 2) || ADD_PHOTO_ICONS[1] === text.slice(0, 2);
      if (byIcon || /^(Add more photos|Add or remove photos)$/.test((buttons[i].innerText || '').replace(/^\s+|\s+$/g, ''))) {
        if (!found || found.contains(buttons[i])) found = buttons[i];
      }
    }
    return found;
  }

  function addOneByOne(files) {
    if (!files.length) { finish(); return; }
    waitFor(addPhotoButton, TAKE_MS, function (button) {
      if (!button) { send({ call: 'failed', reason: 'notTaken' }); return; }
      var taken = whenFileClicked(function (input) { giveFiles(input, files.slice(0, 1)); });
      button.click();
      setTimeout(function () {
        if (!taken()) { notTaken(taken); return; }
        addOneByOne(files.slice(1));
      }, ADD_STEP_MS);
    });
  }

  // The files are in the composer: done, or on an auto feed share, its text and Post.
  function finish() {
    if (auto && target === 'feed') autoPost();
    else send({ call: 'finished' });
  }

  // An auto share's press, as the user's own: once ready() finds the button and keeps finding it
  // for READY_CHECKS checks in a row (the page settled), press(button); pressed() tells whether
  // the page took it, and if it hasn't PRESS_RETRY_MS on, it's pressed once more. Gives up
  // (done(false)) after AUTO_MS. Tests set window.__astryxShareNoPress: the button found is kept
  // (window.__astryxShareWouldPress) and nothing is pressed.
  var AUTO_MS = window.__astryxShareAutoMs || 90000;
  var READY_CHECKS = 3;
  var PRESS_RETRY_MS = window.__astryxSharePressRetryMs || 6000;
  function pressWhenReady(ready, press, pressed, done) {
    var started = Date.now();
    var seen = 0;
    var presses = 0;
    (function check() {
      if (replaced()) return;
      if (presses && pressed()) { done(true); return; }
      if (Date.now() - started > AUTO_MS) { done(false); return; }
      var button = ready();
      seen = button ? seen + 1 : 0;
      if (seen >= READY_CHECKS && presses < 2) {
        if (window.__astryxShareNoPress) { window.__astryxShareWouldPress = button; done(true); return; }
        presses++;
        press(button);
        setTimeout(check, PRESS_RETRY_MS);
        return;
      }
      setTimeout(check, 500);
    })();
  }

  // The composer's Post: the right-most of its top row's buttons right of back (feed_posting.js
  // isPostButton), not greyed out.
  function postButton() {
    var feedPosting = window.__astryxFeedPosting;
    if (!onComposerPage() || !feedPosting || !feedPosting.isPostButton) return null;
    var buttons = document.querySelectorAll('[role="button"]');
    var found = null;
    for (var i = 0; i < buttons.length; i++) {
      if (!feedPosting.isPostButton(buttons[i]) || buttons[i].getAttribute('aria-disabled') === 'true') continue;
      if (!found || buttons[i].getBoundingClientRect().left > found.getBoundingClientRect().left) found = buttons[i];
    }
    return found;
  }

  // The composer's text box (a textarea, or an editable box).
  function captionBox() {
    return document.querySelector('textarea, [contenteditable="true"], [role="textbox"]');
  }
  function boxText(box) {
    return box.value !== undefined ? box.value : (box.textContent || '');
  }
  // Puts text into the composer's box as the user would (a paste, or typing, which the page sees as
  // input), then done(true), or done(false) when the box never took it. The box is a Lexical editor
  // (2026-11-17), which takes text only in a focused page: the app's WebView, under the native share
  // screen, has no focus, so the app is asked to give it (AstryxShare "focus") and the text tried
  // again until it's in (CAPTION_TRIES). Set by hand Lexical puts its own text back; a textarea takes
  // it, with an input event.
  var CAPTION_TRIES = 10;
  // A text field's value set as the page's framework (React) sees typing: through the element's
  // own value setter, then an input event.
  function setFieldValue(field, text) {
    var setter = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(field), 'value');
    if (setter && setter.set) setter.set.call(field, text); else field.value = text;
    field.dispatchEvent(new Event('input', { bubbles: true }));
  }
  // Whether the box holds the text, its whitespace aside: Lexical's line breaks are <br>s, which its
  // textContent leaves out (2026-12-20: a text of several lines never matched, so it went in again on
  // every try, and the share failed, captionNotTyped).
  function bare(s) { return (s || '').replace(/\s+/g, ''); }
  function hasText(box, text) { return bare(boxText(box)).indexOf(bare(text)) !== -1; }
  // A textarea takes the text typed whole. An editable box gets it pasted: Lexical's insertText drops
  // a text's line breaks and put it mid-way into what an earlier try left (its lines out of order,
  // read on Facebook's composer 2026-12-20), where a paste goes in whole, line breaks kept, a
  // microtask later. A box that takes no paste (not Lexical) gets it typed line by line.
  function putText(box, text) {
    if (box.value !== undefined) { document.execCommand('insertText', false, text); return; }
    var data = new DataTransfer();
    data.setData('text/plain', text);
    var paste = new ClipboardEvent('paste', { clipboardData: data, bubbles: true, cancelable: true });
    if (!box.dispatchEvent(paste)) return;
    text.split(/\r?\n/).forEach(function (line, i) {
      if (i > 0) document.execCommand('insertLineBreak');
      if (line) document.execCommand('insertText', false, line);
    });
  }
  function typeCaption(text, done) {
    if (!text) { done(true); return; }
    send({ call: 'focus' });
    var tries = 0;
    (function attempt() {
      if (replaced()) return;
      var box = captionBox();
      // Checked before each try, so a paste that went in a moment after the last one counts.
      if (box && hasText(box, text)) { done(true); return; }
      if (tries++ >= CAPTION_TRIES) { done(false); return; }
      if (box) {
        box.focus();
        putText(box, text);
        if (hasText(box, text)) { done(true); return; }
        if (box.value !== undefined) {
          setFieldValue(box, text);
          done(true);
          return;
        }
      }
      setTimeout(attempt, 300);
    })();
  }

  // An auto feed share's last step: every photo's preview in, the text typed, then a real tap on
  // Post (feed_posting.js sees it and reports the posting). A photo that doesn't show, or a text that
  // didn't go in, fails the share: never posted without them.
  function autoPost() {
    whenPreviewed(given, function (shown) {
      if (replaced()) return;
      if (!shown) { send({ call: 'failed', reason: 'photosNotShown' }); return; }
      typeCaption(window.__astryxShareCaption, function (typed) {
        if (!typed) { send({ call: 'failed', reason: 'captionNotTyped' }); return; }
        pressWhenReady(postButton, function (button) {
          var point = screenPoint(button, button);
          if (point) send({ call: 'tap', x: point.x, y: point.y, width: point.width });
        }, function () {
          return !!(window.__astryxFeedPosting && window.__astryxFeedPosting.posting) || !onComposerPage();
        }, function (ok) {
          send(ok ? { call: 'finished' } : { call: 'failed', reason: 'notPosted' });
        });
      });
    });
  }

  // The feed share's composer (FEED_COMPOSER_PAGE_URL): its Photos button, found by the add-photo
  // icon. Home's Photo button still works where the composer isn't open.
  function onComposerPage() {
    return /^\/composer\/?$/.test(window.location.pathname);
  }
  function feedPhotoButton() {
    if (onComposerPage()) return addPhotoButton();
    return photoButton();
  }

  // The composer's box, Home's "What's on your mind?" or a group's "Write something...": the widest
  // button in the row of the Photo button (any language), with that row ({box, row}). The app runs
  // this on Home when the share comes with Home showing (window.__astryxShareFromHome): tapped, the
  // composer opens in-page, which Facebook's server draws alone (under a second at 1 Mbps), where a
  // load of /composer/ had it draw all of Home's feed first (9 s; read on the emulator 2026-11-03).
  // The tap is the app's, a real one: Chromium's Back skips the history entry a script's click()
  // adds, and Back from the composer left the app.
  var COMPOSER_MS = window.__astryxShareComposerMs || 8000; // tests shorten it
  function composerBox() {
    var photo = photoButton();
    for (var row = photo && photo.parentElement; row; row = row.parentElement) {
      var buttons = row.querySelectorAll('[role="button"]');
      var widest = null;
      for (var i = 0; i < buttons.length; i++) {
        if (buttons[i] === photo || buttons[i].contains(photo) || photo.contains(buttons[i])) continue;
        if (!widest || buttons[i].getBoundingClientRect().width > widest.getBoundingClientRect().width) widest = buttons[i];
      }
      if (widest) return { box: widest, row: row };
    }
    return null;
  }

  // The middle of element on the visual viewport, in its CSS px, with the viewport's width (the app
  // scales it to the WebView), or null when it isn't on screen or something outside its row covers
  // it (a sheet; the box's own text is drawn over it, beside it in the row).
  function screenPoint(element, row) {
    var box = element.getBoundingClientRect();
    var viewport = window.visualViewport || { offsetLeft: 0, offsetTop: 0, width: window.innerWidth, height: window.innerHeight };
    var middleX = box.left + box.width / 2;
    var middleY = box.top + box.height / 2;
    var x = middleX - viewport.offsetLeft;
    var y = middleY - viewport.offsetTop;
    if (box.width <= 0 || x < 0 || y < 0 || x > viewport.width || y > viewport.height) return null;
    var top = document.elementFromPoint(middleX, middleY);
    if (!top || !row.contains(top)) return null;
    return { x: x, y: y, width: viewport.width };
  }

  // The composer opened by the app's tap on its box: done(its Photos button), or otherwise(reason)
  // with the box off screen ('boxHidden', 'noBox') or no composer COMPOSER_MS after the tap
  // ('notOpened').
  // The tap goes once the box has held still for STILL_CHECKS checks in a row (STILL_MS at most): the
  // app's tab bar copy (tab_bar_copy.js) comes a frame after a group's page is drawn and pads it down
  // by its height, and a tap measured before it landed on the row above the box, the group's "Buy and
  // Sell", which opened its own screen (the live check, 2026-12-15).
  var STILL_CHECKS = 3;
  var STILL_MS = 3000;
  function composerFromBox(done, otherwise) {
    var last = null;
    var still = 0;
    function point() {
      var found = composerBox();
      return found && screenPoint(found.box, found.row);
    }
    if (!point()) { otherwise(composerBox() ? 'boxHidden' : 'noBox'); return; }
    waitFor(function () {
      var now = point();
      still = now && last && now.x === last.x && now.y === last.y && now.width === last.width ? still + 1 : 0;
      last = now;
      return still >= STILL_CHECKS ? now : null;
    }, STILL_MS, function (now) {
      now = now || last;
      if (!now) { otherwise(composerBox() ? 'boxHidden' : 'noBox'); return; }
      send({ call: 'tap', x: now.x, y: now.y, width: now.width });
      waitFor(function () { return onComposerPage() && addPhotoButton(); }, COMPOSER_MS, function (button) {
        if (button) done(button); else otherwise('notOpened');
      });
    });
  }

  // Every file to button's file input. Without one, the app is told why, for its log: [after], the
  // box's reason when the composer opened from it came first (composerFromBox), and the page's path
  // (2026-12-11: a group share's "noComposer" alone didn't say whether the box was ever tapped).
  function giveAll(button, after) {
    if (!button) {
      send({ call: 'failed', reason: 'noComposer',
        why: (after ? after + ', then ' : '') + 'no Photo button at ' + window.location.pathname });
      return;
    }
    receiveFiles('all', function (files) {
      if (!files.length) { send({ call: 'finished' }); return; }
      answerFileClick(button, files);
    });
  }

  // From Home, the app loads /composer/ where its box can't open it.
  function shareToFeed() {
    if (window.__astryxShareFromHome && !onComposerPage()) {
      composerFromBox(giveAll, function (reason) { send({ call: 'openComposer', reason: reason }); });
    } else {
      waitFor(feedPhotoButton, FIND_MS, giveAll);
    }
  }

  // A group's own page (not the groups list or one of its tabs) with its composer's Photo button.
  function groupPhotoButton() {
    var path = window.location.pathname;
    if (!/^\/groups\/[^\/]+\/?$/.test(path)) return null;
    if (/^\/groups\/(feed|discover|joins|create|notifications)\/?$/.test(path)) return null;
    return photoButton();
  }

  // The user picks one of their groups; its page may open in-page or as a new load (where the
  // app runs this again). Its composer opened from its box, else its Photo button.
  function shareToGroup() {
    waitFor(groupPhotoButton, GROUP_PICK_MS, function (button) {
      if (!button) return;
      composerFromBox(giveAll, function (reason) {
        giveAll(groupPhotoButton() || (onComposerPage() ? addPhotoButton() : null), 'box ' + reason);
      });
    });
  }

  // The profile picture: on the user's own profile, the large square button at the top.
  function profilePictureButton() {
    var labelled = document.querySelector('[role="button"][aria-label="Edit profile photo"]');
    if (labelled) return labelled;
    var buttons = document.querySelectorAll('[role="button"]');
    for (var i = 0; i < buttons.length; i++) {
      var box = buttons[i].getBoundingClientRect();
      if (box.width >= 100 && Math.abs(box.width - box.height) < 4 && buttons[i].querySelector('img')) return buttons[i];
    }
    return null;
  }

  function uploadPhotoItem() {
    var buttons = document.querySelectorAll('[role="button"]');
    for (var i = 0; i < buttons.length; i++) {
      var text = (buttons[i].textContent || '').replace(/^\s+/, '');
      if (text.indexOf(UPLOAD_ICON) === 0 || text === 'Upload photo') return buttons[i];
    }
    return null;
  }

  function shareToProfilePicture() {
    waitFor(profilePictureButton, FIND_MS, function (picture) {
      if (!picture) { send({ call: 'failed', reason: 'noComposer' }); return; }
      picture.click();
      waitFor(uploadPhotoItem, TAKE_MS, function (upload) {
        if (!upload) { send({ call: 'failed', reason: 'noComposer' }); return; }
        receiveFiles('next', function (files) {
          if (!files.length) { send({ call: 'finished' }); return; }
          answerFileClick(upload, files);
        });
      });
    });
  }

  function createReelButton() {
    var buttons = document.querySelectorAll('[role="button"], a');
    for (var i = 0; i < buttons.length; i++) {
      var path = buttons[i].querySelector('svg path');
      var d = path ? path.getAttribute('d') || '' : '';
      if (d.indexOf(REEL_ICON_PATH) === 0 || (buttons[i].textContent || '').replace(/^\s+|\s+$/g, '') === 'Create reel') {
        return buttons[i];
      }
    }
    return null;
  }

  function reelInput() {
    var inputs = document.querySelectorAll('input[type="file"]');
    for (var i = 0; i < inputs.length; i++) {
      if ((inputs[i].accept || '').indexOf('video') !== -1 && !inputs[i].__astryxShared) return inputs[i];
    }
    return null;
  }

  function shareToReel() {
    fitReelPage();
    waitFor(createReelButton, FIND_MS, function (button) {
      if (!button) { send({ call: 'failed', reason: 'noComposer' }); return; }
      button.click();
      waitFor(reelInput, TAKE_MS, function (input) {
        if (!input) { send({ call: 'failed', reason: 'notTaken' }); return; }
        receiveFiles('next', function (files) {
          if (!files.length) { send({ call: 'finished' }); return; }
          // The creator has several video inputs and only one of them is wired to it (nothing
          // tells which). Facebook clears (or removes) the input it reads; one that ignores the
          // video keeps it. Try them in turn until one takes it.
          (function tryNext() {
            var next = reelInput();
            if (!next) { send({ call: 'failed', reason: 'notTaken' }); return; }
            next.__astryxShared = true;
            giveFiles(next, files.slice(0, 1));
            setTimeout(function () {
              if (!document.contains(next) || !next.files || !next.files.length) send({ call: 'finished' });
              else tryNext();
            }, 1500);
          })();
        });
      });
    });
  }

  // The story creator is choosing a story: its file input is there and hasn't got ours.
  function readyStoryInput() {
    if (window.location.pathname.indexOf('/stories/create') !== 0) return null;
    var input = document.querySelector('input[type="file"]');
    if (!input || input.__astryxShared) return null;
    if (input.files && input.files.length) return null;
    return input;
  }

  // The desktop reel creator is wider than a phone (its preview sits right of the controls) and
  // its viewport says device-width: lay it out at its own width and fit that to the screen. The
  // layer allows a wide viewport on this page. Kept up when another script (pinch_to_zoom.js)
  // rewrites the viewport (viewport_meta.js). Once a page: a share run again on it added another.
  function fitReelPage() {
    if (window.__astryxReelPageFit) return;
    window.__astryxReelPageFit = true;
    var width = 0;
    var content = '';
    function apply() {
      if (content) window.__astryxSetViewport(content);
    }
    // The page grows when the creator opens a video (its preview): follow it, widening only.
    function fit() {
      var wanted = Math.min(REEL_MAX_WIDTH, Math.max(REEL_MIN_WIDTH, document.documentElement.scrollWidth));
      if (wanted <= width) return;
      width = wanted;
      var scale = Math.min(1, (window.outerWidth || window.innerWidth) / width).toFixed(3);
      content = 'width=' + width + ', initial-scale=' + scale + ', minimum-scale=' + scale + ', user-scalable=yes';
      apply();
    }
    fit();
    new MutationObserver(apply).observe(document.head || document.documentElement,
      { childList: true, subtree: true, attributes: true, attributeFilter: ['content'] });
    setInterval(fit, 500);
  }

  // A story the native music picker already put into the editor (by this name): no file to give,
  // its extras put in and its Share to story pressed (auto) once the editor's ready, then done.
  function pressStory(name) {
    storyExtras(name, function () {
      pressStoryShare(function () { send({ call: 'finished' }); });
    });
  }

  // An auto story's Share to story pressed once the editor shows the story, then [posted] (posting:
  // Share busy, or the page moved on); the share fails when it never was.
  function pressStoryShare(posted) {
    pressWhenReady(storyShareButton, function (button) { button.click(); }, function () {
      return !!document.querySelector('[data-astryx-story="actions"] [aria-busy="true"]') ||
        window.location.pathname.indexOf('/stories/create') !== 0;
    }, function (ok) {
      if (ok) posted(); else send({ call: 'failed', reason: 'notPosted' });
    });
  }

  function shareToStory(first) {
    // The first file waits for the page to load; the next ones for the user to finish a story.
    // The first file waits for the creator (a cold start can take a while), up to 45 s; on a
    // creator opened again for the share's next file (after a story posted) as long as it takes:
    // the user is looking at it, and over a slow link a 45 s limit dropped the files left.
    var limit = window.__astryxShareNextStory ? 0 : Math.max(FIND_MS, window.__astryxShareFindMs ? 0 : 45000);
    waitFor(readyStoryInput, first ? limit : 0, function (input) {
      if (!input) { send({ call: 'failed', reason: 'noComposer' }); return; }
      receiveFiles('next', function (files, header) {
        if (!files.length) { send({ call: 'finished' }); return; }
        input.__astryxShared = true;
        giveFiles(input, files.slice(0, 1));
        var name = files[0].name;
        var next = function () {
          if (header.remaining > 0) shareToStory(false);
          else {
            send({ call: 'finished' });
            closeWhenDone();
          }
        };
        storySong(name, function () {
          storyExtras(name, function () {
            if (!auto) { next(); return; }
            // An auto share: Share to story, then (posted, the page back to the creator) the next file.
            pressStoryShare(next);
          });
        });
      });
    });
  }

  // A photo's song from the native share screen (window.__astryxShareSongs, by the file's name; an
  // auto share of several photos, each its own story): the app puts it into Facebook's editor
  // (StoryMusic.apply: the music panel, the song found and chosen, its clip start, Done) and answers
  // {song: "ok"} or {song: "failed"}. One that couldn't go in fails the share rather than posting
  // the story without it: the user then finishes it in Facebook's editor.
  function storySong(name, done) {
    if (!auto || !(window.__astryxShareSongs || {})[name]) { done(); return; }
    send({ call: 'song', name: name });
    receive(function (text) {
      var answer = {};
      try { answer = JSON.parse(text); } catch (e) { /* not an answer */ }
      if (answer.song === 'ok') done();
      else send({ call: 'failed', reason: 'noSong' });
    });
  }

  // A story's own settings from the native share screen, put into Facebook's editor once it shows
  // the story (its tools there), before Share: the photo's alternative text
  // (window.__astryxShareAltTexts, by the file's name), typed as a custom one in the editor's
  // Alternative text panel, and the AI label (window.__astryxShareAiLabel), the editor's switch,
  // which story_layout.js hides with the sidebar. A part not found is left out; what went in is
  // kept in window.__astryxStoryExtras ({aiLabel, altText}, for the checks); then done(). Read on
  // the emulator, 2026-11-18.
  // As long as the creator itself may take to load (shareToStory's first file): a slow editor shows
  // the story late (a daily run, 2026-11-18: past 15 s, the alt text and AI label left out).
  var EXTRAS_MS = 45000;
  function storyExtras(name, done) {
    var alt = (window.__astryxShareAltTexts || {})[name];
    var aiLabel = !!window.__astryxShareAiLabel;
    if (!alt && !aiLabel) { done(); return; }
    var result = window.__astryxStoryExtras = { aiLabel: false, altText: false };
    waitFor(altTextTool, EXTRAS_MS, function (tool) {
      if (aiLabel) {
        var label = document.querySelector('input[type="checkbox"][role="switch"]');
        if (label && !label.checked) label.click();
        result.aiLabel = !!(label && label.checked);
      }
      if (!alt || !tool) { done(); return; }
      // Clicked again every few seconds until its panel opens.
      var clicked = 0;
      waitFor(function () {
        var panel = altTextPanel();
        if (!panel && clicked++ % 15 === 0) tool.click();
        return panel;
      }, EXTRAS_MS, function (panel) {
        if (!panel || !panel.box) { done(); return; }
        panel.box.focus();
        setFieldValue(panel.box, alt);
        if (!panel.custom.checked) panel.custom.click();
        panel.done.click();
        result.altText = true;
        done();
      });
    });
  }

  // The story editor's Alternative text tool (usable) and its panel, as story_music.js (a
  // document-start script in the Messages layer, where the story creator is) finds them.
  function altTextTool() { return window.__astryxStoryMusic ? window.__astryxStoryMusic.tool('altText', true) : null; }
  function altTextPanel() { return window.__astryxStoryMusic ? window.__astryxStoryMusic.altTextPanel() : null; }

  // The story editor's Share to story, ready to press: the last of the bottom row's buttons
  // (story_layout.js marks the row; Discard comes first), labelled, not greyed out or busy, with the
  // story in the editor (a picture or a video in its preview) and no dialog over it (on screen).
  function storyShareButton() {
    if (window.location.pathname.indexOf('/stories/create') !== 0) return null;
    // A dialog on screen with something to read (a question for the user). Not one Facebook leaves in
    // the page hidden, nor the song sticker's icon-only style menu ("Music sticker style options",
    // on screen beside the sticker once a song is added; Facebook's Share works with it there).
    if ([].some.call(document.querySelectorAll('[role="dialog"]'), function (d) {
      var r = d.getBoundingClientRect();
      return r.width > 0 && r.height > 0 && /\S/.test(d.innerText || '');
    })) return null;
    var main = document.querySelector('[data-astryx-story="main"]');
    if (!main || !main.querySelector('img, video, canvas')) return null;
    // The story's frame holding still (story_layout.js): pressed while it was still being fitted,
    // Share posted the photo stretched (2026-12-23).
    var layout = window.__astryxStoryLayout;
    if (layout && layout.frameSettled && !layout.frameSettled()) return null;
    var buttons = document.querySelectorAll('[data-astryx-story="actions"] [role="button"]');
    var button = buttons[buttons.length - 1];
    if (!button || buttons.length < 2 || !/\S/.test(button.innerText || '')) return null;
    if (button.getAttribute('aria-disabled') === 'true' || button.getAttribute('aria-busy') === 'true') return null;
    return button;
  }

  // After the last shared item: once the creator is back to choosing a story (the user discarded
  // it), the share is over, so the story screen closes, as the Facebook app does. Facebook's Home
  // closes the layer (it's one of the sections that belong in the main view). Waits for the
  // chooser's fresh file input to hold for a moment: after Share to story the page uploads and
  // moves on by itself, and nothing here may interrupt that.
  function closeWhenDone() {
    var seen = 0;
    var timer = setInterval(function () {
      seen = readyStoryInput() ? seen + 1 : 0;
      if (seen < 3) return;
      clearInterval(timer);
      if (window.__astryxShareClose) window.__astryxShareClose(); // tests
      else window.location.assign('https://www.facebook.com/');
    }, 500);
  }

  if (target === 'feed') shareToFeed();
  else if (target === 'group') shareToGroup();
  else if (target === 'profile') shareToProfilePicture();
  else if (target === 'story') { if (window.__astryxSharePressOnly) pressStory(window.__astryxSharePressOnly); else shareToStory(true); }
  else if (target === 'reel') shareToReel();
})();
