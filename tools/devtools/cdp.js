// A small DevTools client for the debug app's WebViews, for finding out what Facebook's page does
// (used 2026-12-10 to find why the copy check's first hold copied nothing and why reels left PiP).
// Forward the app's DevTools socket first (tools/devtools/forward.ps1), then:
//
//   node tools/devtools/cdp.js eval <port> <js | @file.js> [urlRegex]
//       runs the script in the first page target (matching urlRegex) and prints its value.
//   node tools/devtools/cdp.js attach <port> <@file.js> <urlRegex> <seconds>
//       waits for a page target matching urlRegex that has loaded (with a <video> when the regex
//       names a reel), runs the script there (a recorder from recorders/, which pushes its lines to
//       window.__rec), then prints each new line of window.__rec until the time is up. For a check
//       that starts the app itself: forward.ps1 -NewProcess, then attach while the check runs.
//   node tools/devtools/cdp.js history <port> <seconds>
//       prints the first page target's navigation history each time it changes (entries, the
//       current one starred, and how each was reached).
//
// Needs Node 22 or later (its own fetch and WebSocket). Reads and runs scripts only in the
// debug app's pages, through the forwarded port: nothing is sent anywhere else.
'use strict';
const fs = require('fs');

const [command, port, ...rest] = process.argv.slice(2);
const sleep = ms => new Promise(r => setTimeout(r, ms));
const scriptOf = arg => (arg.startsWith('@') ? fs.readFileSync(arg.slice(1), 'utf8') : arg);

async function targets() {
  try { return await (await fetch(`http://127.0.0.1:${port}/json`)).json(); } catch (e) { return []; }
}

// One DevTools call on a target; undefined when it doesn't answer within 3 s.
function call(target, method, params) {
  return new Promise(res => {
    const ws = new WebSocket(target.webSocketDebuggerUrl);
    const done = v => { clearTimeout(timer); try { ws.close(); } catch (e) {} res(v); };
    const timer = setTimeout(() => done(undefined), 3000);
    ws.onerror = () => done(undefined);
    ws.onopen = () => ws.send(JSON.stringify({ id: 1, method, params: params || {} }));
    ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id === 1) done(d.result); };
  });
}

async function evaluate(target, js) {
  const r = await call(target, 'Runtime.evaluate', { expression: js, returnByValue: true, awaitPromise: true });
  if (!r) return undefined;
  if (r.exceptionDetails) return 'EXCEPTION ' + (r.exceptionDetails.exception && r.exceptionDetails.exception.description);
  return r.result.value;
}

const pageMatching = (list, regex) => list.find(t => t.type === 'page' && (!regex || new RegExp(regex).test(t.url)));

const commands = {
  async eval(js, regex) {
    const target = pageMatching(await targets(), regex);
    if (!target) { console.error('no page target' + (regex ? ' matching ' + regex : '') + ' on port ' + port); process.exit(1); }
    const value = await evaluate(target, scriptOf(js));
    console.log(typeof value === 'string' ? value : JSON.stringify(value));
  },

  async attach(file, regex, seconds) {
    const script = scriptOf(file);
    const end = Date.now() + Number(seconds) * 1000;
    let target = null;
    let printed = 0;
    while (Date.now() < end) {
      if (!target) {
        const t = pageMatching(await targets(), regex);
        const ready = t && await evaluate(t, "document.readyState !== 'loading' && " +
          "(!/reel/.test(location.pathname) || !!document.querySelector('video'))");
        if (ready === true) {
          target = t;
          console.log(new Date().toISOString().slice(11, 23), 'attached to', t.url, '->', await evaluate(t, script));
        }
      } else {
        const lines = await evaluate(target, 'window.__rec || []');
        if (Array.isArray(lines) && lines.length > printed) {
          lines.slice(printed).forEach(l => console.log(l));
          printed = lines.length;
        }
      }
      await sleep(300);
    }
  },

  async history(seconds) {
    const end = Date.now() + Number(seconds) * 1000;
    let last = '';
    while (Date.now() < end) {
      const target = pageMatching(await targets());
      const h = target && await call(target, 'Page.getNavigationHistory');
      if (h) {
        const now = h.entries.map((e, i) => (i === h.currentIndex ? '*' : ' ') + i + ' ' + e.url + ' [' + e.transitionType + ']').join('\n');
        if (now !== last) { console.log('--- ' + new Date().toISOString().slice(11, 23) + '\n' + now); last = now; }
      }
      await sleep(250);
    }
  },
};

if (!commands[command] || !port) {
  console.error('usage: node cdp.js eval|attach|history <port> ... (see the top of this file)');
  process.exit(2);
}
commands[command](...rest);
