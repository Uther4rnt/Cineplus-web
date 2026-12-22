(function (global) {
  'use strict';

  var NS = (global.Cineplus = global.Cineplus || {});
  var doc = global.document;

  function el(tag, atributos, filhos) {
    var e = doc.createElement(tag);
    if (atributos) {
      Object.keys(atributos).forEach(function (k) {
        var v = atributos[k];
        if (v === false || v === null || v === undefined) { return; }
        if (k === 'class') { e.className = v; }
        else if (k === 'texto') { e.textContent = v; }
        else if (v === true) { e.setAttribute(k, ''); }
        else { e.setAttribute(k, v); }
      });
    }
    (filhos || []).forEach(function (f) {
      if (f === null || f === undefined || f === false) { return; }
      e.appendChild(typeof f === 'string' ? doc.createTextNode(f) : f);
    });
    return e;
  }

  function limpar(elemento) {
    while (elemento.firstChild) { elemento.removeChild(elemento.firstChild); }
  }

  function parametro(nome) {
    var busca = global.location.search.replace(/^\?/, '');
    var partes = busca ? busca.split('&') : [];
    for (var i = 0; i < partes.length; i++) {
      var kv = partes[i].split('=');
      if (decodeURIComponent(kv[0]) === nome) { return decodeURIComponent((kv[1] || '').replace(/\+/g, ' ')); }
    }
    return null;
  }
  function mensagem(elemento, texto, tipo) {
    elemento.textContent = texto || '';
    elemento.className = 'mensagem' + (tipo ? ' mensagem--' + tipo : '');
  }

  var timerToast = null;
  function toast(texto, tipo) {
    var antigo = doc.getElementById('toast-cineplus');
    if (antigo) { antigo.remove(); }
    var t = el('div', { id: 'toast-cineplus', class: 'toast' + (tipo ? ' toast--' + tipo : ''), role: 'status', texto: texto });
    doc.body.appendChild(t);
    global.clearTimeout(timerToast);
    timerToast = global.setTimeout(function () { t.remove(); }, 4500);
  }

  function normalizar(texto) {
    var s = String(texto).toLowerCase();
    return s.normalize ? s.normalize('NFD').replace(/[̀-ͯ]/g, '') : s;
  }

  function posterImg(filme, classe) {
    var gerado = NS.Api.posterGerado(filme.titulo);
    var img = el('img', {
      class: classe || 'poster',
      src: filme.poster ? filme.poster : gerado,
      alt: 'Pôster de ' + filme.titulo,
      width: 78,
      height: 100,
      loading: 'lazy'
    });
    img.addEventListener('error', function () {
      if (img.src !== gerado) { img.src = gerado; }
    });
    return img;
  }

  function rotuloDia(data, agora) {
    var R = NS.Regras;
    var hoje = R.chaveData(agora);
    var amanha = R.chaveData(new Date(agora.getFullYear(), agora.getMonth(), agora.getDate() + 1));
    var chave = R.chaveData(data);
    var dm = R.formatarData(data).slice(0, 5);
    if (chave === hoje) { return 'Hoje (' + dm + ')'; }
    if (chave === amanha) { return 'Amanhã (' + dm + ')'; }
    return dm;
  }

  function abrirDialogo(d) { if (typeof d.showModal === 'function') { d.showModal(); } else { d.setAttribute('open', ''); } }
  function fecharDialogo(d) { if (typeof d.close === 'function') { d.close(); } else { d.removeAttribute('open'); } }

  NS.UI = {
    el: el,
    limpar: limpar,
    parametro: parametro,
    mensagem: mensagem,
    toast: toast,
    normalizar: normalizar,
    posterImg: posterImg,
    rotuloDia: rotuloDia,
    abrirDialogo: abrirDialogo,
    fecharDialogo: fecharDialogo
  };
})(window);
