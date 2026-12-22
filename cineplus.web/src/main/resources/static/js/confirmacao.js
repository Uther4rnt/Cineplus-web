(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;

  var erroPagina = document.getElementById('erro-pagina');
  var areaVenda = document.getElementById('area-venda');
  var btnImprimir = document.getElementById('btn-imprimir');

  function erro(texto) {
    erroPagina.hidden = false;
    erroPagina.textContent = texto + ' ';
    erroPagina.appendChild(UI.el('a', { href: 'index.html', texto: 'Voltar para a lista de filmes' }));
  }

  function conteudoQr(venda) {
    return 'CINEPLUS|VENDA:' + R.formatarIdVenda(venda.id) +
      '|SESSAO:' + (venda.sessaoId || '-') +
      '|ASSENTOS:' + (venda.assentos.length ? venda.assentos.join(',') : '-');
  }

  function desenharQr(venda) {
    var img = document.getElementById('qr-imagem');
    var nota = document.getElementById('qr-nota');
    try {
      if (typeof global.qrcode !== 'function') { throw new Error('gerador de QR indisponível'); }
      var qr = global.qrcode(0, 'M');
      qr.addData(conteudoQr(venda));
      qr.make();
      img.src = qr.createDataURL(6, 12);
      nota.textContent = 'QR Code de demonstração. O código oficial será gerado pelo sistema na etapa do back-end.';
    } catch (e) {
      img.removeAttribute('src');
      img.alt = 'QR Code indisponível';
      nota.textContent = 'Não foi possível gerar o QR Code de demonstração.';
    }
  }

  function detalhe(rotulo, valor) {
    return [UI.el('dt', { texto: rotulo }), UI.el('dd', { texto: valor })];
  }

  function montarIngressos(venda) {
    var area = document.getElementById('ingressos-impressao');
    UI.limpar(area);
    if (!venda.sessao) { return; }
    var inicio = R.parseDataHora(venda.sessao.dataHora);
    var qr = '';
    try {
      var g = global.qrcode(0, 'M');
      g.addData(conteudoQr(venda));
      g.make();
      qr = g.createDataURL(5, 8);
    } catch (e) { qr = ''; }
    venda.assentos.forEach(function (assento) {
      area.appendChild(UI.el('article', { class: 'ingresso' }, [
        UI.el('div', null, [
          UI.el('h2', { texto: venda.filme }),
          UI.el('p', { texto: R.rotuloSala(venda.sessao.sala) + ' · ' + R.formatarData(inicio) + ' às ' + R.formatarHora(inicio) }),
          UI.el('p', { class: 'ingresso__assento', texto: 'Assento ' + assento }),
          UI.el('p', { texto: 'Venda ' + R.formatarIdVenda(venda.id) })
        ]),
        qr ? UI.el('img', { src: qr, alt: '' }) : null
      ]));
    });
  }

  function iniciar() {
    var id = parseInt(UI.parametro('venda'), 10);
    var venda = D.ultimaVenda.ler();
    if (!venda) { return erro('Nenhuma venda para mostrar.'); }
    if (id && venda.id !== id) { return erro('Comprovante não encontrado neste navegador.'); }

    document.getElementById('id-venda').textContent = R.formatarIdVenda(venda.id);

    var d = document.getElementById('detalhes');
    UI.limpar(d);
    var linhas = [];
    linhas = linhas.concat(detalhe('Sessão', venda.descricaoSessao));
    if (venda.sessao) {
      var inicio = R.parseDataHora(venda.sessao.dataHora);
      linhas = linhas.concat(detalhe('Data', R.formatarData(inicio)));
    }
    linhas = linhas.concat(detalhe('Assentos', R.textoAssentos(venda.assentos)));
    if (venda.lanches.length) {
      linhas = linhas.concat(detalhe('Lanches', venda.lanches.map(function (l) { return l.quantidade + ' × ' + l.nome; }).join(', ')));
    }
    linhas = linhas.concat(detalhe('Pagamento', R.descricaoForma(venda.forma)));
    linhas = linhas.concat(detalhe('Valor total', R.formatarMoeda(venda.valorTotal)));
    linhas.forEach(function (n) { d.appendChild(n); });

    desenharQr(venda);

    var temIngressos = venda.assentos.length > 0;
    btnImprimir.hidden = !temIngressos;
    document.getElementById('aviso-sem-ingresso').hidden = temIngressos;
    if (temIngressos) {
      montarIngressos(venda);
      btnImprimir.addEventListener('click', function () { global.print(); });
    }

    areaVenda.hidden = false;
  }

  iniciar();
})(window);
