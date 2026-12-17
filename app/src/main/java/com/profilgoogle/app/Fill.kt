package com.profilgoogle.app

import org.json.JSONObject

object Fill {
    // Skrip isi-otomatis halaman login Google: isi email -> klik Next -> isi password -> berhenti
    // (tidak menekan tombol terakhir; 2FA/verifikasi diserahkan ke pengguna).
    fun script(email: String, password: String): String {
        val e = JSONObject.quote(email)
        val p = JSONObject.quote(password)
        return """
(function(){
  try {
    if (window.top !== window.self) return;
    if (window.__pg_fill_done) return;
    if (location.host.indexOf('accounts.google.com') === -1) return;
    window.__pg_fill_done = true;
    var email = $e, password = $p;
    function setVal(inp, val){
      try {
        var proto = Object.getPrototypeOf(inp);
        var desc = Object.getOwnPropertyDescriptor(proto, 'value');
        if (desc && desc.set) { desc.set.call(inp, val); } else { inp.value = val; }
      } catch(e) { inp.value = val; }
      inp.dispatchEvent(new Event('input', {bubbles:true}));
      inp.dispatchEvent(new Event('change', {bubbles:true}));
    }
    var start = Date.now();
    var stage = 0;
    var t = setInterval(function(){
      if (Date.now() - start > 30000) { clearInterval(t); return; }
      if (stage === 0) {
        var em = document.querySelector('#identifierId') || document.querySelector('input[type=email]');
        if (em && !em.value) { setVal(em, email); }
        if (em && em.value) {
          var nx = document.querySelector('#identifierNext button') || document.querySelector('#identifierNext');
          if (nx) { nx.click(); stage = 1; start = Date.now(); }
        }
      } else if (stage === 1) {
        var pw = document.querySelector('input[type=password]');
        if (pw && pw.offsetParent !== null) {
          if (password && !pw.value) { setVal(pw, password); }
          clearInterval(t);
        }
      }
    }, 600);
  } catch(e) {}
})();
""".trimIndent()
    }
}
