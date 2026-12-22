(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;

  var titulo = document.getElementById('titulo-sessao');
  var erroSessao = document.getElementById('erro-sessao');
  var areaSala = document.getElementById('area-sala');
  var areaResumo = document.getElementById('area-resumo');
  var mapa = document.getElementById('mapa');
  var txtSelecionados = document.getElementById('selecionados');
  var txtSubtotal = document.getElementById('subtotal');
  var msg = document.getElementById('mensagem');
  var btnLanches = document.getElementById('btn-lanches');

  var sessao = null;
  var carrinho = null;
  var ocupados = [];
  var botoes = {}; 

  function falhar(texto) {
    titulo.textContent = 'Sessão indisponível';
    erroSessao.hidden = false;
    erroSessao.textContent = texto + ' ';
    var voltar = UI.el('a', { href: 'index.html', texto: 'Voltar para a lista de filmes' });
    erroSessao.appendChild(voltar);
  }

  function iniciar() {
    var id = parseInt(UI.parametro('sessao'), 10);
    if (!id) { return falhar('Nenhuma sessão foi escolhida.'); }
    D.carregarSessoes().then(function () {
      if (!D.buscarSessao(id)) { return null; }
      return D.carregarAssentos(id);
    }).then(function () {
      montarTela(id);
    }, function (erro) {
      falhar(erro.message);
    });
  }
  function montarTela(id) {
    sessao = D.buscarSessao(id);
    if (!sessao) { return falhar('Sessão não encontrada.'); }
    if (R.sessaoCancelada(sessao)) { return falhar('Esta sessão foi cancelada.'); }
    if (R.sessaoJaIniciada(sessao, R.agora())) { return falhar('Esta sessão já foi iniciada.'); }

    carrinho = D.Carrinho.ler();
    if (!carrinho || carrinho.modo !== 'ingressos' || carrinho.sessaoId !== id) {
      carrinho = D.Carrinho.novoDeIngressos(id);
    }

    ocupados = D.assentosOcupados(id);
    carrinho.assentos = carrinho.assentos.filter(function (a) { return ocupados.indexOf(a) < 0; });

    var inicio = R.parseDataHora(sessao.dataHora);
    titulo.textContent = sessao.filme.titulo + ' · ' + R.rotuloSala(sessao.sala) + ' · ' +
      UI.rotuloDia(inicio, R.agora()) + ' às ' + R.formatarHora(inicio);
    document.title = 'Cineplus - Assentos - ' + sessao.filme.titulo;

    montarMapa();
    atualizar();
    areaSala.hidden = false;
    areaResumo.hidden = false;
  }

  function montarMapa() {
    UI.limpar(mapa);
    var filas = R.filasDaSala(sessao.sala);
    var meio = R.ASSENTOS_POR_FILA / 2;

    filas.forEach(function (letra, fi) {
      var linha = UI.el('div', { class: 'fila', role: 'group', 'aria-label': 'Fila ' + letra }, [
        UI.el('span', { class: 'fila__letra', 'aria-hidden': 'true', texto: letra })
      ]);
      for (var n = 1; n <= R.ASSENTOS_POR_FILA; n++) {
        if (n === meio + 1) { linha.appendChild(UI.el('span', { class: 'corredor', 'aria-hidden': 'true' })); }
        var codigo = letra + n;
        var b = UI.el('button', { type: 'button', class: 'assento', 'data-codigo': codigo, 'data-fila': fi, 'data-coluna': n - 1, texto: String(n) });
        b.addEventListener('click', aoClicar);
        b.addEventListener('keydown', aoTeclar);
        botoes[codigo] = b;
        linha.appendChild(b);
      }
      mapa.appendChild(linha);
    });
  }

  function estadoDe(codigo) {
    if (ocupados.indexOf(codigo) >= 0) { return 'ocupado'; }
    if (carrinho.assentos.indexOf(codigo) >= 0) { return 'selecionado'; }
    return 'livre';
  }

  function pintar() {
    var primeiroFocavel = null;
    Object.keys(botoes).forEach(function (codigo) {
      var b = botoes[codigo];
      var est = estadoDe(codigo);
      b.setAttribute('data-estado', est);
      b.disabled = est === 'ocupado';
      b.setAttribute('aria-pressed', est === 'selecionado' ? 'true' : 'false');
      b.setAttribute('aria-label', 'Assento ' + codigo + ', ' + (est === 'ocupado' ? 'ocupado' : est === 'selecionado' ? 'selecionado' : 'livre'));
      b.textContent = est === 'ocupado' ? '✕' : codigo.slice(1);
      b.tabIndex = -1;
      if (!primeiroFocavel && est !== 'ocupado') { primeiroFocavel = b; }
    });
    var atual = mapa.querySelector('[data-foco="1"]');
    var alvo = (atual && !atual.disabled) ? atual : primeiroFocavel;
    if (alvo) { alvo.tabIndex = 0; }
  }

  function atualizar() {
    pintar();
    var assentos = carrinho.assentos;
    txtSelecionados.textContent = R.textoAssentos(assentos);
    txtSubtotal.textContent = R.formatarMoeda(assentos.length * R.PRECO_INGRESSO);
    D.Carrinho.gravar(carrinho);
  }

  function aoClicar(ev) {
    var b = ev.currentTarget;
    var r = R.alternarAssento(carrinho.assentos, b.getAttribute('data-codigo'), ocupados);
    mapa.querySelectorAll('[data-foco]').forEach(function (x) { x.removeAttribute('data-foco'); });
    b.setAttribute('data-foco', '1');
    if (!r.ok) {
      UI.mensagem(msg, r.mensagem, 'erro');
      return;
    }
    carrinho.assentos = r.selecionados;
    UI.mensagem(msg, '', '');
    atualizar();
    b.focus();
  }

  function aoTeclar(ev) {
    var passo = { ArrowLeft: [0, -1], ArrowRight: [0, 1], ArrowUp: [-1, 0], ArrowDown: [1, 0] }[ev.key];
    if (!passo) { return; }
    ev.preventDefault();
    var f = parseInt(ev.currentTarget.getAttribute('data-fila'), 10);
    var c = parseInt(ev.currentTarget.getAttribute('data-coluna'), 10);
    var filas = R.filasDaSala(sessao.sala);
    for (var k = 0; k < 60; k++) {
      f += passo[0]; c += passo[1];
      if (f < 0 || f >= filas.length || c < 0 || c >= R.ASSENTOS_POR_FILA) { return; }
      var alvo = botoes[filas[f] + (c + 1)];
      if (alvo && !alvo.disabled) {
        mapa.querySelectorAll('[data-foco]').forEach(function (x) { x.removeAttribute('data-foco'); x.tabIndex = -1; });
        alvo.setAttribute('data-foco', '1');
        alvo.tabIndex = 0;
        alvo.focus();
        return;
      }
    }
  }

  btnLanches.addEventListener('click', function () {
    if (!carrinho || carrinho.assentos.length === 0) {
      UI.mensagem(msg, 'Selecione pelo menos um assento para continuar.', 'erro');
      return;
    }
    D.Carrinho.gravar(carrinho);
    global.location.href = 'lanches.html';
  });

  iniciar();
})(window);
