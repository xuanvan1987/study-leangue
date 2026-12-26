(function () {
  if (!window.Android) return;
  window.SpeechSynthesisUtterance = function (t) { this.text = t; this.rate = 1; this.lang = 'en-US'; };
  Object.defineProperty(window, 'speechSynthesis', { configurable: true, value: {
    speak: function (u) { Android.speak(String(u.text), Number(u.rate) || 1, u.lang || 'en-US'); },
    cancel: function () { Android.cancel(); }
  }});
  var seq = 0, current = null;
  function Rec() { this.lang = 'en-US'; }
  Rec.prototype.start = function () { this.id = ++seq; current = this; Android.listen(this.id, this.lang); };
  Rec.prototype.abort = function () { if (current === this) { current = null; Android.abort(); if (this.onend) this.onend(); } };
  window.SpeechRecognition = window.webkitSpeechRecognition = Rec;
  window.__rec = function (id, type, data) {
    var r = current;
    if (!r || r.id !== id) return;
    if (type === 'result' && r.onresult) r.onresult({ results: [[{ transcript: data }]] });
    if (type === 'error' && r.onerror) r.onerror({ error: data });
    if (type === 'end') { current = null; if (r.onend) r.onend(); }
  };
})();
