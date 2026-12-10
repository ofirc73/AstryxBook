// Recorder (node tools/devtools/cdp.js attach/eval): each GraphQL request the desktop site makes
// (XMLHttpRequest or fetch to /api/graphql/): its query name (fb_api_req_friendly_name), its
// variables, and the size and the first characters of its answer (the whole answers kept in
// window.__recAnswers, {name, vars, answer}, for an eval to read). Set window.__recMatch to a
// RegExp to keep only the queries whose name matches. Used to find which settings Facebook's story
// music panel asks for its songs with (2026-12-10).
(function () {
  if (window.__rec) return 'already recording';
  window.__rec = [];
  var t0 = Date.now();
  function log(s) { window.__rec.push((Date.now() - t0) + ' ' + s); }
  function field(body, name) {
    var v = (String(body).match(new RegExp('(?:^|&)' + name + '=([^&]*)')) || [])[1];
    try { return v === undefined ? '' : decodeURIComponent(v.replace(/\+/g, ' ')); } catch (e) { return v; }
  }
  function bodyText(body) {
    if (typeof body === 'string') return body;
    if (body instanceof URLSearchParams) return body.toString();
    if (body instanceof FormData) {
      var parts = [];
      body.forEach(function (v, k) { parts.push(k + '=' + encodeURIComponent(typeof v === 'string' ? v : '[file]')); });
      return parts.join('&');
    }
    return '';
  }
  function seen(url, body, answer) {
    if (!/\/api\/graphql/.test(url)) return;
    var text = bodyText(body);
    var name = field(text, 'fb_api_req_friendly_name') || '(no name)';
    if (window.__recMatch && !window.__recMatch.test(name)) return;
    log(name + ' doc ' + field(text, 'doc_id') + ' vars ' + field(text, 'variables'));
    if (answer) answer.then(function (a) {
      log('  answer to ' + name + ': ' + a.length + ' chars: ' + a.slice(0, 300));
      (window.__recAnswers = window.__recAnswers || []).push({ name: name, vars: field(text, 'variables'), answer: a });
    });
  }
  var open = XMLHttpRequest.prototype.open, send = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function (method, url) { this.__recUrl = String(url); return open.apply(this, arguments); };
  XMLHttpRequest.prototype.send = function (body) {
    var xhr = this;
    seen(xhr.__recUrl || '', body, new Promise(function (res) { xhr.addEventListener('load', function () { res(String(xhr.responseText)); }); }));
    return send.apply(this, arguments);
  };
  var origFetch = window.fetch;
  window.fetch = function (input, init) {
    var p = origFetch.apply(this, arguments);
    seen(typeof input === 'string' ? input : (input && input.url) || '', init && init.body,
      p.then(function (r) { return r.clone().text(); }));
    return p;
  };
  return 'recording GraphQL requests on ' + location.pathname;
})()
