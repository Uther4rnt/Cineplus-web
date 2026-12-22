(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;

  var selGenero = document.getElementById('filtro-genero');
  var selData = document.getElementById('filtro-data');
  var busca = document.getElementById('filtro-busca');
  var lista = document.getElementById('lista-sessoes');
  var contagem = document.getElementById('contagem');
  var msg = document.getElementById('mensagem');
  var btnAssentos = document.getElementById('btn-assentos');
  var btnLanches = document.getElementById('btn-lanches');

  var escolhida = null; 

  D.Carrinho.limpar();

  function preencherFiltros() {
    var sessoes = D.listarSessoes();
    var agora = R.agora();

 
    var generos = [];
    sessoes.forEach(function (s) { if (generos.indexOf(s.filme.genero) < 0) { generos.push(s.filme.genero); } });
    generos.sort();
    UI.limpar(selGenero);
    selGenero.appendChild(UI.el('option', { value: '', texto: 'Todos os gêneros' }));
    generos.forEach(function (g) { selGenero.appendChild(UI.el('option', { value: g, texto: g })); });

    var datas = [];
    var hoje = R.chaveData(agora);
    var hojeTemSessaoFutura = false;
    sessoes.forEach(function (s) {
      var d = s.dataHora.slice(0, 10);
      if (datas.indexOf(d) < 0) { datas.push(d); }
      if (d === hoje && !R.sessaoJaIniciada(s, agora)) { hojeTemSessaoFutura = true; }
    });
    datas.sort();
    UI.limpar(selData);
    selData.appendChild(UI.el('option', { value: '', texto: 'Todas as datas' }));
    datas.forEach(function (d) {
      selData.appendChild(UI.el('option', { value: d, texto: UI.rotuloDia(R.parseDataHora(d + 'T00:00'), agora) }));
    });
    selData.value = hojeTemSessaoFutura ? hoje : '';
  }

  function filtradas() {
    var genero = selGenero.value;
    var data = selData.value;
    var termo = UI.normalizar(busca.value.trim());
    return D.listarSessoes().filter(function (s) {
      if (genero && s.filme.genero !== genero) { return false; }
      if (data && s.dataHora.slice(0, 10) !== data) { return false; }
      if (termo && UI.normalizar(s.filme.titulo).indexOf(termo) < 0) { return false; }
      return true;
    });
  }

  function desenhar() {
    var agora = R.agora();
    var sessoes = filtradas();
    UI.limpar(lista);

    contagem.textContent = sessoes.length === 1 ? '1 sessão encontrada' : sessoes.length + ' sessões encontradas';

    if (!sessoes.length) {
      lista.appendChild(UI.el('li', { class: 'vazio', texto: 'Nenhuma sessão encontrada com esses filtros.' }));
      escolhida = null;
    }

    var aindaExiste = false;
    sessoes.forEach(function (s) {
      var iniciada = R.sessaoJaIniciada(s, agora);
      var inicio = R.parseDataHora(s.dataHora);
      if (s.id === escolhida) { aindaExiste = !iniciada; }

      var radio = UI.el('input', {
        type: 'radio', name: 'sessao', value: String(s.id), class: 'so-leitor-de-tela',
        disabled: iniciada, checked: s.id === escolhida && !iniciada
      });
      radio.addEventListener('change', function () { escolher(s.id); });

      var chips = [
        UI.el('span', { class: 'chip', texto: s.filme.duracao }),
        UI.el('span', { class: 'chip chip--azul', texto: R.rotuloSala(s.sala) }),
        UI.el('span', { class: 'chip', texto: UI.rotuloDia(inicio, agora) + ' · ' + R.formatarHora(inicio) }),
        UI.el('span', { class: 'chip', texto: s.filme.genero })
      ];
      if (iniciada) { chips.push(UI.el('span', { class: 'chip chip--aviso', texto: 'Já iniciada' })); }

      var cartao = UI.el('label', {
        class: 'cartao' + (iniciada ? ' cartao--bloqueado' : '') + (s.id === escolhida && !iniciada ? ' cartao--escolhido' : '')
      }, [
        radio,
        UI.el('div', { class: 'cartao__info' }, [
          UI.el('h3', { class: 'cartao__titulo', texto: s.filme.titulo }),
          UI.el('div', { class: 'cartao__chips' }, chips)
        ]),
        UI.posterImg(s.filme)
      ]);
      lista.appendChild(UI.el('li', null, [cartao]));
    });

    if (!aindaExiste) { escolhida = null; }
    atualizarPainel();
  }

  function atualizarPainel() {
    var f = document.getElementById('sel-filme');
    var s = document.getElementById('sel-sessao');
    var i = document.getElementById('sel-ingresso');
    UI.mensagem(msg, '', '');
    if (escolhida === null) {
      f.textContent = '-'; s.textContent = '-'; i.textContent = '-';
      btnAssentos.disabled = true;
      return;
    }
    var sessao = D.buscarSessao(escolhida);
    var inicio = R.parseDataHora(sessao.dataHora);
    f.textContent = sessao.filme.titulo;
    s.textContent = R.rotuloSala(sessao.sala) + ' · ' + UI.rotuloDia(inicio, R.agora()) + ' · ' + R.formatarHora(inicio);
    i.textContent = R.formatarMoeda(R.PRECO_INGRESSO);
    btnAssentos.disabled = false;
  }

  function escolher(id) {
    escolhida = id;
    desenhar();
    var marcado = lista.querySelector('input[type=radio]:checked');
    if (marcado) { marcado.focus(); }
  }

  btnAssentos.addEventListener('click', function () {
    if (escolhida === null) {
      UI.mensagem(msg, 'Por favor, selecione um filme na lista primeiro!', 'aviso');
      return;
    }
    var sessao = D.buscarSessao(escolhida);
    if (!sessao || R.sessaoCancelada(sessao)) {
      UI.mensagem(msg, 'Esta sessão não está mais disponível.', 'erro');
      desenhar();
      return;
    }
    if (R.sessaoJaIniciada(sessao, R.agora())) {
      UI.mensagem(msg, 'Esta sessão já foi iniciada. Escolha outro horário.', 'erro');
      desenhar();
      return;
    }
    D.Carrinho.novoDeIngressos(escolhida);
    global.location.href = 'assentos.html?sessao=' + encodeURIComponent(escolhida);
  });

  btnLanches.addEventListener('click', function () {
    D.Carrinho.novoSoLanches();
    global.location.href = 'lanches.html';
  });
  document.getElementById('filtros').addEventListener('submit', function (ev) { ev.preventDefault(); });

  [selGenero, selData].forEach(function (c) { c.addEventListener('change', desenhar); });
  busca.addEventListener('input', desenhar);

  function iniciar() {
    return D.carregarSessoes().then(function () {
      preencherFiltros();
      desenhar();
      qtdIniciadas = iniciadas();
      totalAnterior = D.listarSessoes().length;
    }, function (erro) {
      UI.mensagem(msg, erro.message, 'erro');
      contagem.textContent = '';
    });
  }
  iniciar();

  function iniciadas() {
    var agora = R.agora();
    return D.listarSessoes().filter(function (s) { return R.sessaoJaIniciada(s, agora); }).length;
  }
  var qtdIniciadas = 0;
  var totalAnterior = 0;
  global.setInterval(function () {
    D.carregarSessoes().then(function () {
      var atual = iniciadas();
      var total = D.listarSessoes().length;
      if (atual === qtdIniciadas && total === totalAnterior) { return; }
      qtdIniciadas = atual;
      totalAnterior = total;
      var genero = selGenero.value, data = selData.value;
      preencherFiltros();
      if (genero) { selGenero.value = genero; }
      if (data) { selData.value = data; }
      desenhar();
    }, function () {});
  }, 60000);
})(window);
