(function (global) {
  'use strict';

  var NS = (global.Cineplus = global.Cineplus || {});
  var R = NS.Regras;

  var CHAVE_CARRINHO = 'cineplus.carrinho';
  var CHAVE_RECIBO = 'cineplus.ultimaVenda';
  var ESTOQUE_BAIXO = 5; 

  var DETALHES = { 'Refri Grande': '1 L', 'Refri Médio': '600 ml' };
  var IMAGENS = {
    'Pipoca Grande': 'img/pipoca-grande.svg',
    'Pipoca Média': 'img/pipoca-media.svg',
    'Refri Grande': 'img/refri-grande.svg',
    'Refri Médio': 'img/refri-medio.svg'
  };
  var IMAGEM_PADRAO = 'img/logo.svg';


  var memoria = {};

  function guardar(chave, valor) {
    try { global.sessionStorage.setItem(chave, valor); } catch (e) { memoria[chave] = valor; }
  }
  function ler(chave) {
    try {
      var v = global.sessionStorage.getItem(chave);
      if (v !== null) { return v; }
    } catch (e) {}
    return memoria[chave] === undefined ? null : memoria[chave];
  }
  function apagar(chave) {
    try { global.sessionStorage.removeItem(chave); } catch (e) { /* segue */ }
    delete memoria[chave];
  }
  function lerJSON(chave) {
    var bruto = ler(chave);
    if (bruto === null) { return null; }
    try { return JSON.parse(bruto); } catch (e) { return null; }
  }
  function chamar(metodo, url, corpo) {
    var opcoes = { method: metodo, credentials: 'same-origin', headers: { Accept: 'application/json' } };
    if (corpo !== undefined) {
      opcoes.headers['Content-Type'] = 'application/json';
      opcoes.body = JSON.stringify(corpo);
    }
    return fetch(url, opcoes).then(function (resposta) {
      return resposta.text().then(function (texto) {
        var dados = null;
        if (texto) { try { dados = JSON.parse(texto); } catch (e) { dados = null; } }
        if (!resposta.ok) {
          var erro = new Error((dados && dados.mensagem) || 'O servidor respondeu com erro ' + resposta.status + '.');
          erro.status = resposta.status;
          throw erro;
        }
        return dados;
      });
    }, function () {
      var erro = new Error('Não foi possível falar com o servidor. Confira se o sistema está em execução.');
      erro.status = 0;
      throw erro;
    });
  }
  function erroDeCampos(campos) {
    var erro = new Error('Dados inválidos.');
    erro.campos = campos;
    return erro;
  }
  function dois(n) { return (n < 10 ? '0' : '') + n; }
  function textoDataHora(v) {
    if (Array.isArray(v)) { return v[0] + '-' + dois(v[1]) + '-' + dois(v[2]) + 'T' + dois(v[3] || 0) + ':' + dois(v[4] || 0); }
    return String(v).slice(0, 16);
  }

  function textoDuracao(d) {
    var s = String(d === null || d === undefined ? '' : d).trim();
    return /^\d+$/.test(s) ? s + ' min' : s;
  }
  function normalizarFilme(f) {
    return { id: f.id, titulo: f.titulo, genero: f.genero, duracao: textoDuracao(f.duracao), poster: '' };
  }

  function normalizarSessao(s) {
    return {
      id: s.id,
      filmeId: s.filme.id,
      filme: normalizarFilme(s.filme),
      sala: s.sala,
      dataHora: textoDataHora(s.dataHora),
      status: s.status
    };
  }
  function normalizarProduto(item) {
    var p = item.produto;
    return {
      id: p.id,
      nome: p.nome,
      detalhe: DETALHES[p.nome] || '',
      preco: Number(p.preco),
      estoque: item.quantidade,
      minEstoque: ESTOQUE_BAIXO,
      imagem: IMAGENS[p.nome] || IMAGEM_PADRAO
    };
  }
  function codigoAssento(a) { return typeof a === 'string' ? a : a.fila + a.numero; }

  function normalizarVenda(v) {
    var descricao = 'Apenas Lanches';
    if (v.tituloFilme) {
      var hora = Array.isArray(v.horario) ? dois(v.horario[0]) + ':' + dois(v.horario[1]) : String(v.horario).slice(0, 5);
      descricao = v.tituloFilme + ' (' + hora + ') - ' + R.rotuloSala(v.sala);
    }
    return {
      dataHora: textoDataHora(v.dataHora),
      descricaoSessao: descricao,
      assentos: (v.assentos || []).map(codigoAssento),
      valorTotal: Number(v.valorTotal),
      status: v.statusPagamento
    };
  }

  function porDataHoraESala(a, b) {
    return a.dataHora < b.dataHora ? -1 : a.dataHora > b.dataHora ? 1 : a.sala - b.sala;
  }
  var cache = { sessoes: [], produtos: [], vendas: [], filmes: [], ocupados: {} };

  function carregarSessoes() {
    return chamar('GET', '/api/sessoes').then(function (lista) {
      cache.sessoes = (lista || []).map(normalizarSessao).sort(porDataHoraESala);
      return cache.sessoes;
    });
  }
  function carregarProdutos() {
    return chamar('GET', '/api/produtos').then(function (lista) {
      cache.produtos = (lista || []).map(normalizarProduto);
      return cache.produtos;
    });
  }
  function carregarAssentos(sessaoId) {
    return chamar('GET', '/api/sessoes/' + encodeURIComponent(sessaoId) + '/assentos-ocupados').then(function (lista) {
      cache.ocupados[sessaoId] = lista || [];
      return cache.ocupados[sessaoId];
    });
  }
  function carregarVendas() {
    return chamar('GET', '/api/admin/vendas').then(function (lista) {
      cache.vendas = (lista || []).map(normalizarVenda);
      return cache.vendas;
    });
  }

  function carregarFilmes() {
    return chamar('GET', '/api/admin/filmes').then(function (lista) {
      cache.filmes = (lista || []).map(normalizarFilme);
      return cache.filmes;
    });
  }

  function listarSessoes() {
    return cache.sessoes.filter(function (s) { return !R.sessaoCancelada(s); });
  }

  function buscarSessao(id) {
    for (var i = 0; i < cache.sessoes.length; i++) {
      if (cache.sessoes[i].id === id) { return cache.sessoes[i]; }
    }
    return null;
  }

  function listarProdutos() { return cache.produtos.slice(); }
  function listarVendas() { return cache.vendas.slice(); }
  function listarFilmes() { return cache.filmes.slice(); }
  function assentosOcupados(sessaoId) { return (cache.ocupados[sessaoId] || []).slice(); }

  function finalizarVenda(carrinho, formaId) {
    var pg = R.validarPagamento(formaId);
    if (!pg.ok) { return Promise.reject(new Error(pg.mensagem)); }

    var sessao = carrinho.sessaoId ? buscarSessao(carrinho.sessaoId) : null;
    var assentos = R.ordenarAssentos(carrinho.assentos || []);
    var lanches = {};   
    var itens = [];     
    cache.produtos.forEach(function (p) {
      var q = (carrinho.lanches && carrinho.lanches[p.id]) || 0;
      if (q > 0) {
        lanches[p.nome] = q;
        itens.push({ produtoId: p.id, nome: p.nome, quantidade: q, preco: p.preco });
      }
    });

    var pedido = { sessaoId: sessao ? sessao.id : null, assentos: assentos, lanches: lanches, forma: formaId };
    return chamar('POST', '/api/vendas', pedido).then(function (resposta) {
      if (sessao) { delete cache.ocupados[sessao.id]; }
      cache.produtos = [];
      return {
        id: resposta.id,
        dataHora: R.paraTexto(R.agora()),
        sessaoId: sessao ? sessao.id : null,
        sessao: sessao,
        filme: sessao ? sessao.filme.titulo : '',
        descricaoSessao: R.descricaoSessao(sessao, sessao ? sessao.filme : null),
        assentos: assentos,
        lanches: itens,
        valorTotal: Number(resposta.total),
        forma: formaId,
        status: resposta.status
      };
    });
  }

  function entrar(usuario, senha) {
    return chamar('POST', '/api/login', { usuario: usuario, senha: senha });
  }

  function sair() { return chamar('POST', '/api/logout'); }
  function unirErros(destino, origem, ignorar) {
    Object.keys(origem).forEach(function (k) { if (k !== ignorar) { destino[k] = origem[k]; } });
  }
  function dadosDoFilme(d) {
    return { titulo: String(d.titulo).trim(), genero: String(d.genero).trim(), duracao: parseInt(d.duracao, 10) + ' min' };
  }

  function cadastrarFilmeComSessao(dados) {
    var vf = R.validarFilme(dados);
    var vs = R.validarSessao({ filmeId: 1, sala: dados.sala, data: dados.data, horario: dados.horario }, cache.sessoes, R.agora());
    var erros = {};
    unirErros(erros, vf.erros);
    unirErros(erros, vs.erros, 'filme');
    if (Object.keys(erros).length) { return Promise.reject(erroDeCampos(erros)); }
    var corpo = dadosDoFilme(dados);
    corpo.sala = R.rotuloSala(parseInt(dados.sala, 10));
    corpo.horario = dados.horario;
    corpo.data = dados.data;
    return chamar('POST', '/api/admin/filmes', corpo).then(normalizarSessao);
  }

  function agendarSessao(dados) {
    var v = R.validarSessao(dados, cache.sessoes, R.agora());
    if (!v.ok) { return Promise.reject(erroDeCampos(v.erros)); }
    return chamar('POST', '/api/admin/sessoes', {
      filmeId: parseInt(dados.filmeId, 10),
      sala: R.rotuloSala(parseInt(dados.sala, 10)),
      horario: dados.horario,
      data: dados.data
    }).then(normalizarSessao);
  }

  function editarSessaoEFilme(sessao, dados) {
    var sessaoMudou = parseInt(dados.sala, 10) !== sessao.sala || dados.data + 'T' + dados.horario !== sessao.dataHora;
    var vf = R.validarFilme({ titulo: dados.titulo, genero: dados.genero, duracao: dados.duracao });
    var erros = {};
    unirErros(erros, vf.erros);
    if (sessaoMudou) {
      var outras = cache.sessoes.filter(function (s) { return s.id !== sessao.id; });
      var vs = R.validarSessao({ filmeId: sessao.filmeId, sala: dados.sala, data: dados.data, horario: dados.horario }, outras, R.agora());
      unirErros(erros, vs.erros, 'filme');
    }
    if (Object.keys(erros).length) { return Promise.reject(erroDeCampos(erros)); }

    var novoFilme = dadosDoFilme(dados);
    var filmeMudou = novoFilme.titulo !== sessao.filme.titulo || novoFilme.genero !== sessao.filme.genero ||
      novoFilme.duracao !== textoDuracao(sessao.filme.duracao);
    var novaSala = R.rotuloSala(parseInt(dados.sala, 10));

    var etapa1 = sessaoMudou
      ? chamar('PUT', '/api/admin/sessoes/' + sessao.id, { sala: novaSala, horario: dados.horario, data: dados.data })
      : Promise.resolve(null);
    return etapa1.then(function () {
      return filmeMudou ? chamar('PUT', '/api/admin/filmes/' + sessao.filmeId, novoFilme) : null;
    });
  }
  function cancelarSessao(id) {
    var s = buscarSessao(id);
    if (s) {
      var v = R.validarCancelamento(s, R.agora());
      if (!v.ok) { return Promise.reject(new Error(v.mensagem)); }
    }
    return chamar('PUT', '/api/admin/sessoes/' + encodeURIComponent(id) + '/cancelar');
  }

  function ajustarEstoque(produtoId, quantidade) {
    var v = R.validarEstoque(quantidade);
    if (!v.ok) { return Promise.reject(new Error(v.mensagem)); }
    return chamar('PUT', '/api/admin/estoque/' + encodeURIComponent(produtoId), { quantidade: v.valor });
  }

  var Carrinho = {
    ler: function () { return lerJSON(CHAVE_CARRINHO); },
    gravar: function (c) { guardar(CHAVE_CARRINHO, JSON.stringify(c)); },
    limpar: function () { apagar(CHAVE_CARRINHO); },
    novoDeIngressos: function (sessaoId) {
      var c = { modo: 'ingressos', sessaoId: sessaoId, assentos: [], lanches: {} };
      Carrinho.gravar(c);
      return c;
    },
    novoSoLanches: function () {
      var c = { modo: 'lanches', sessaoId: null, assentos: [], lanches: {} };
      Carrinho.gravar(c);
      return c;
    }
  };
  function matiz(texto) {
    var h = 0;
    for (var i = 0; i < texto.length; i++) { h = (h * 31 + texto.charCodeAt(i)) % 360; }
    return h;
  }

  function posterGerado(titulo) {
    var letras = String(titulo).match(/[A-Za-zÀ-ÿ0-9]+/g) || ['?'];
    var iniciais = letras.slice(0, 2).map(function (p) { return p.charAt(0).toUpperCase(); }).join('');
    var h = matiz(String(titulo));
    var svg =
      '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 156 200">' +
      '<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">' +
      '<stop offset="0" stop-color="hsl(' + h + ',45%,42%)"/>' +
      '<stop offset="1" stop-color="hsl(' + ((h + 50) % 360) + ',50%,20%)"/></linearGradient></defs>' +
      '<rect width="156" height="200" fill="url(#g)"/>' +
      '<rect x="8" y="8" width="140" height="184" rx="10" fill="none" stroke="#fff" stroke-opacity=".35" stroke-width="2"/>' +
      '<text x="78" y="118" text-anchor="middle" font-family="Arial,sans-serif" font-size="56" font-weight="700" fill="#fff" fill-opacity=".92">' +
      iniciais.replace(/[<>&]/g, '') + '</text></svg>';
    return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
  }
  NS.Api = {
    carregarSessoes: carregarSessoes,
    carregarProdutos: carregarProdutos,
    carregarAssentos: carregarAssentos,
    carregarVendas: carregarVendas,
    carregarFilmes: carregarFilmes,
    listarSessoes: listarSessoes,
    buscarSessao: buscarSessao,
    listarProdutos: listarProdutos,
    listarVendas: listarVendas,
    listarFilmes: listarFilmes,
    assentosOcupados: assentosOcupados,
    finalizarVenda: finalizarVenda,
    entrar: entrar,
    sair: sair,
    cadastrarFilmeComSessao: cadastrarFilmeComSessao,
    agendarSessao: agendarSessao,
    editarSessaoEFilme: editarSessaoEFilme,
    cancelarSessao: cancelarSessao,
    ajustarEstoque: ajustarEstoque,
    posterGerado: posterGerado,
    Carrinho: Carrinho,
    ultimaVenda: {
      ler: function () { return lerJSON(CHAVE_RECIBO); },
      gravar: function (recibo) { guardar(CHAVE_RECIBO, JSON.stringify(recibo)); }
    }
  };
})(window);
