/* BildWerk für Windows: dieselbe Oberfläche wie am Handy. „N“ spricht hier mit dem lokalen
   BildWerk-Kern (synchron per XHR), Rückrufe kommen als Server-Events. */
'use strict';
window.DESKTOP = true;
document.documentElement.classList.add('desk');
(() => {
  const call = (name, args) => {
    const x = new XMLHttpRequest();
    x.open('POST', '/n/' + name, false);
    x.setRequestHeader('Content-Type', 'application/json');
    try { x.send(JSON.stringify(args)); } catch (e) { return null; }
    if (x.status !== 200) return null;
    try { return JSON.parse(x.responseText); } catch (e) { return null; }
  };
  // Foto vom PC wählen – Datei wird an den Kern geschickt
  const pick = slot => {
    const inp = document.createElement('input');
    inp.type = 'file'; inp.accept = 'image/jpeg,image/png,image/webp,image/bmp,image/gif';
    inp.onchange = () => { if (inp.files[0]) upload(inp.files[0], slot); };
    inp.click();
  };
  const upload = (file, slot) => {
    window.onPhotoLoading && window.onPhotoLoading();
    fetch('/upload?slot=' + slot, {method: 'POST', body: file}).catch(() => window.toast && toast('Foto konnte nicht übertragen werden'));
  };
  const local = {
    pickPhoto: () => pick(-1),
    pickCellPhoto: i => pick(i),
  };
  window.N = new Proxy({}, {get: (t, name) => local[name] || ((...args) => call(name, args))});

  // Rückrufe aus dem Kern
  const connect = () => {
    const es = new EventSource('/events');
    es.onmessage = e => {
      let m; try { m = JSON.parse(e.data); } catch (x) { return; }
      const f = window[m.fn];
      if (typeof f === 'function') { try { f(m.arg); } catch (x) { console.error(x); } }
    };
    es.onerror = () => { es.close(); setTimeout(connect, 1500); };
  };
  connect();

  // Foto per Ziehen & Ablegen aufs Fenster (auf ein Collage-Feld = in dieses Feld)
  addEventListener('dragover', e => { e.preventDefault(); document.body.classList.add('drop'); });
  addEventListener('dragleave', e => { if (!e.relatedTarget) document.body.classList.remove('drop'); });
  addEventListener('drop', e => {
    e.preventDefault(); document.body.classList.remove('drop');
    const f = [...(e.dataTransfer.files || [])].find(f => f.type.startsWith('image/'));
    if (!f) return;
    const slot = typeof window.cellAt === 'function' ? cellAt(e.clientX, e.clientY) : -1;
    upload(f, slot);
  });

  // PC-Beschriftungen
  addEventListener('DOMContentLoaded', () => {
    const s = document.querySelector('#shareBtn'), v = document.querySelector('#saveBtn');
    if (s) s.textContent = 'Speichern & zeigen';
    if (v) v.textContent = 'Als Bild speichern';
    const em = document.querySelector('#empty span');
    if (em) em.textContent = 'Foto wählen oder hierher ziehen';
  });
  // Rechtsklick-Menü und Browser-Zoom ausblenden, damit es wie eine App wirkt
  addEventListener('contextmenu', e => { if (!e.target.closest('input,textarea')) e.preventDefault(); });
  addEventListener('keydown', e => {
    if ((e.ctrlKey && ['+', '-', '=', '0', 'r', 'p', 'f'].includes(e.key.toLowerCase())) || e.key === 'F5') e.preventDefault();
    if (e.key === 'Escape' && window.onBack) window.onBack();
  });
})();
addEventListener('DOMContentLoaded', () => {
  const fb = document.querySelector('#fbSend');
  if (fb) fb.textContent = 'In die Zwischenablage kopieren';
});
