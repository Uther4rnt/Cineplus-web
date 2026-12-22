(function (global) {
  'use strict';

  var NS = (global.Cineplus = global.Cineplus || {});
  var R = NS.Regras;

  var VERSAO = 5;
  var CHAVE_ESTADO = 'cineplus.estado';
  var CHAVE_CARRINHO = 'cineplus.carrinho';
  var CHAVE_ADMIN = 'cineplus.admin';

  function testarArmazem(nome) {
    try {
      var api = global[nome];
      var t = '__cineplus_teste__';
      api.setItem(t, '1');
      api.removeItem(t);
      return api;
    } catch (e) {
      return null;
    }
  }

  var apis = { local: testarArmazem('localStorage'), sessao: testarArmazem('sessionStorage') };

  function lerNome() {
    try {
      var o = JSON.parse(global.name);
      if (o && o.cineplus && o.cineplus.local && o.cineplus.sessao) { return o.cineplus; }
    } catch (e){}
    return { local: {}, sessao: {} };
  }

  function armazem(tipo) {
    return {
      ler: function (chave) {
        if (apis[tipo]) {
          try { return apis[tipo].getItem(chave); } catch (e) {}
        }
        var v = lerNome()[tipo][chave];
        return v === undefined ? null : v;
      },
      gravar: function (chave, valor) {
        if (apis[tipo]) {
          try { apis[tipo].setItem(chave, valor); return; } catch (e) {}
        }
        var o = lerNome();
        o[tipo][chave] = valor;
        global.name = JSON.stringify({ cineplus: o });
      },
      remover: function (chave) {
        if (apis[tipo]) {
          try { apis[tipo].removeItem(chave); } catch (e) {}
        }
        var o = lerNome();
        delete o[tipo][chave];
        global.name = JSON.stringify({ cineplus: o });
      }
    };
  }

  var local = armazem('local');
  var sessao = armazem('sessao');

  function lerJSON(arm, chave) {
    var bruto = arm.ler(chave);
    if (bruto === null) { return null; }
    try { return JSON.parse(bruto); } catch (e) { return null; }
  }
  function somarDias(data, dias) {
    return new Date(data.getFullYear(), data.getMonth(), data.getDate() + dias, 0, 0, 0, 0);
  }

  function pseudoOcupados(sessaoId, numeroSala) {
    var seed = sessaoId * 7919 + 104729;
    var lista = [];
    R.filasDaSala(numeroSala).forEach(function (fila) {
      for (var n = 1; n <= R.ASSENTOS_POR_FILA; n++) {
        seed = (seed * 9301 + 49297) % 233280;
        if (seed / 233280 < 0.2) { lista.push(fila + n); }
      }
    });
    return lista;
  }
  function criarEstadoInicial() {
    var agora = R.agora();
    var hoje = somarDias(agora, 0);

    var filmes = [
      { id: 1, titulo: 'Ezemplo1', genero: 'Ficção científica', duracao: 166, poster: '' },
      { id: 2, titulo: 'Exemplo2', genero: 'Animação', duracao: 96, poster: '' },
      { id: 3, titulo: 'Exemplo3', genero: 'Ação', duracao: 148, poster: '' },
      { id: 4, titulo: 'Exemplo4', genero: 'Musical', duracao: 160, poster: '' },
      { id: 5, titulo: 'Exemplo5', genero: 'Aventura', duracao: 100, poster: '' }
    ];
    var grade = [
      [0, '14:00', 1, 1], [0, '16:00', 2, 2], [0, '19:00', 3, 3], [0, '19:00', 4, 4], [0, '16:00', 5, 1],
      [1, '14:00', 2, 1], [1, '16:00', 1, 2], [1, '19:00', 3, 4], [1, '16:00', 4, 3], [1, '19:00', 5, 1],
      [2, '14:00', 1, 3], [2, '19:00', 2, 1], [2, '19:00', 5, 2]
    ];
    var sessoes = grade.map(function (g, i) {
      var id = i + 1;
      var data = somarDias(hoje, g[0]);
      return {
        id: id,
        filmeId: g[2],
        sala: g[3],
        dataHora: R.chaveData(data) + 'T' + g[1],
        status: 'Disponível',
        ocupadosBase: pseudoOcupados(id, g[3])
      };
    });

    var produtos = [
      { id: 1, nome: 'Pipoca Grande', detalhe: '', preco: 20.0, estoque: 100, minEstoque: 5, imagem: '' },
      { id: 2, nome: 'Pipoca Média', detalhe: '', preco: 15.0, estoque: 100, minEstoque: 5, imagem: '' },
      { id: 3, nome: 'Refri Grande', detalhe: '1 L', preco: 10.0, estoque: 100, minEstoque: 5, imagem: '' },
      { id: 4, nome: 'Refri Médio', detalhe: '600 ml', preco: 7.0, estoque: 100, minEstoque: 5, imagem: '' }
    ];
    var ontem = somarDias(hoje, -1);
    var s2 = sessoes[1]; 
    var s1 = sessoes[0]; 
    var vendas = [
      {
        id: 1, dataHora: R.chaveData(ontem) + 'T18:42', sessaoId: s1.id, assentos: ['C4', 'C5'],
        lanches: [{ produtoId: 1, nome: 'Pipoca Grande', quantidade: 1, preco: 20.0 }],
        valorTotal: 90.0, forma: 'PIX', status: R.statusDaVenda('PIX')
      },
      {
        id: 2, dataHora: R.chaveData(ontem) + 'T20:15', sessaoId: null, assentos: [],
        lanches: [{ produtoId: 3, nome: 'Refri Grande', quantidade: 2, preco: 10.0 }],
        valorTotal: 20.0, forma: 'DINHEIRO', status: R.statusDaVenda('DINHEIRO')
      },
      {
        id: 3, dataHora: R.chaveData(hoje) + 'T09:30', sessaoId: s2.id, assentos: ['D7'],
        lanches: [],
        valorTotal: 35.0, forma: 'DEBITO', status: R.statusDaVenda('DEBITO')
      }
    ];

    produtos[0].estoque -= 1;
    produtos[2].estoque -= 2;

    return {
      versao: VERSAO,
      dataSemente: R.chaveData(hoje),
      proximoIdFilme: filmes.length + 1,
      proximoIdSessao: sessoes.length + 1,
      proximoIdVenda: vendas.length + 1,
      filmes: filmes,
      sessoes: sessoes,
      produtos: produtos,
      vendas: vendas
    };
  }
  function carregar() {
    var estado = lerJSON(local, CHAVE_ESTADO);
    var hoje = R.chaveData(R.agora());
    if (!estado || estado.versao !== VERSAO || estado.dataSemente !== hoje) {
      estado = criarEstadoInicial();
      salvar(estado);
    }
    return estado;
  }
  function salvar(estado) {
    local.gravar(CHAVE_ESTADO, JSON.stringify(estado));
  }
  function restaurarDemonstracao() {
    local.remover(CHAVE_ESTADO);
    sessao.remover(CHAVE_CARRINHO);
    return carregar();
  }
  function porId(lista, id) {
    for (var i = 0; i < lista.length; i++) { if (lista[i].id === id) { return lista[i]; } }
    return null;
  }
  function copiar(o) { return JSON.parse(JSON.stringify(o)); }
  function listarTodasSessoes() {
    var e = carregar();
    return e.sessoes.map(function (s) {
      var c = copiar(s);
      c.filme = copiar(porId(e.filmes, s.filmeId));
      return c;
    }).sort(function (a, b) {
      return a.dataHora < b.dataHora ? -1 : a.dataHora > b.dataHora ? 1 : a.sala - b.sala;
    });
  }
  function listarSessoes() {
    return listarTodasSessoes().filter(function (s) { return !R.sessaoCancelada(s); });
  }
  function buscarSessao(id) {
    var lista = listarTodasSessoes();
    for (var i = 0; i < lista.length; i++) { if (lista[i].id === id) { return lista[i]; } }
    return null;
  }
  function listarFilmes() { return copiar(carregar().filmes); }
  function listarProdutos() { return copiar(carregar().produtos); }

  function listarVendas() {
    var e = carregar();
    return copiar(e.vendas).map(function (v) {
      var s = v.sessaoId ? porId(e.sessoes, v.sessaoId) : null;
      var f = s ? porId(e.filmes, s.filmeId) : null;
      v.descricaoSessao = R.descricaoSessao(s, f);
      v.filme = f ? f.titulo : '';
      v.sessao = s ? copiar(s) : null;
      return v;
    }).sort(function (a, b) { return a.dataHora < b.dataHora ? 1 : a.dataHora > b.dataHora ? -1 : b.id - a.id; });
  }
  function buscarVenda(id) {
    var lista = listarVendas();
    for (var i = 0; i < lista.length; i++) { if (lista[i].id === id) { return lista[i]; } }
    return null;
  }
  function assentosOcupados(sessaoId) {
    var e = carregar();
    var s = porId(e.sessoes, sessaoId);
    if (!s) { return []; }
    var conjunto = {};
    s.ocupadosBase.forEach(function (a) { conjunto[a] = true; });
    e.vendas.forEach(function (v) {
      if (v.sessaoId === sessaoId) { v.assentos.forEach(function (a) { conjunto[a] = true; }); }
    });
    return Object.keys(conjunto);
  }
  function finalizarVenda(carrinho, formaId) {
    var e = carregar();

    var pg = R.validarPagamento(formaId);
    if (!pg.ok) { throw new Error(pg.mensagem); }

    var s = null;
    var f = null;
    if (carrinho.sessaoId) {
      s = porId(e.sessoes, carrinho.sessaoId);
      if (!s) { throw new Error('Sessão não encontrada.'); }
      if (R.sessaoCancelada(s)) { throw new Error('Esta sessão foi cancelada.'); }
      if (R.sessaoJaIniciada(s, R.agora())) { throw new Error('Esta sessão já foi iniciada.'); }
      f = porId(e.filmes, s.filmeId);
    }

    var assentos = carrinho.assentos || [];
    if (!s && assentos.length > 0) { throw new Error('Há assentos escolhidos sem sessão.'); }
    if (assentos.length > R.MAX_ASSENTOS_POR_COMPRA) {
      throw new Error('Você pode escolher no máximo ' + R.MAX_ASSENTOS_POR_COMPRA + ' assentos por compra.');
    }
    var ocupados = s ? assentosOcupados(s.id) : [];
    assentos.forEach(function (a) {
      if (!R.assentoValido(a)) { throw new Error('Assento inválido: ' + a); }
      if (ocupados.indexOf(a) >= 0) { throw new Error('O assento ' + a + ' já está ocupado!'); }
    });

    var itens = [];
    e.produtos.forEach(function (p) {
      var q = (carrinho.lanches && carrinho.lanches[p.id]) || 0;
      if (q < 0) { throw new Error('A quantidade não pode ser negativa!'); }
      if (q > p.estoque) { throw new Error('Estoque insuficiente para ' + p.nome + '!'); }
      if (q > 0) { itens.push({ produtoId: p.id, nome: p.nome, quantidade: q, preco: p.preco }); }
    });

    if (assentos.length === 0 && itens.length === 0) {
      throw new Error('Escolha pelo menos um ingresso ou um lanche.');
    }

    var resumo = R.calcularResumo({ assentos: assentos, lanches: carrinho.lanches || {} }, e.produtos);
    itens.forEach(function (it) { porId(e.produtos, it.produtoId).estoque -= it.quantidade; });
    var venda = {
      id: e.proximoIdVenda++,
      dataHora: R.paraTexto(R.agora()),
      sessaoId: s ? s.id : null,
      assentos: R.ordenarAssentos(assentos),
      lanches: itens,
      valorTotal: resumo.total,
      forma: formaId,
      status: R.statusDaVenda(formaId)
    };
    e.vendas.push(venda);
    salvar(e);
    return copiar(venda);
  }
  function cancelarSessao(id) {
    var e = carregar();
    var s = porId(e.sessoes, id);
    if (!s) { throw new Error('Sessão não encontrada.'); }
    var v = R.validarCancelamento(s, R.agora());
    if (!v.ok) { throw new Error(v.mensagem); }
    s.status = 'Cancelada';
    salvar(e);
  }
  function agendarSessao(dados) {
    var e = carregar();
    var v = R.validarSessao(dados, e.sessoes, R.agora());
    if (!v.ok) { var erro = new Error('Dados inválidos.'); erro.campos = v.erros; throw erro; }
    var filmeId = parseInt(dados.filmeId, 10);
    if (!porId(e.filmes, filmeId)) { throw new Error('Filme não encontrado.'); }
    var sessaoNova = {
      id: e.proximoIdSessao++,
      filmeId: filmeId,
      sala: parseInt(dados.sala, 10),
      dataHora: dados.data + 'T' + dados.horario,
      status: 'Disponível',
      ocupadosBase: []
    };
    e.sessoes.push(sessaoNova);
    salvar(e);
    return copiar(sessaoNova);
  }
  function cadastrarFilmeComSessao(dados) {
    var e = carregar();
    var vf = R.validarFilme(dados);
    var vs = R.validarSessao({ filmeId: 1, sala: dados.sala, data: dados.data, horario: dados.horario }, e.sessoes, R.agora());
    var erros = {};
    Object.keys(vf.erros).forEach(function (k) { erros[k] = vf.erros[k]; });
    Object.keys(vs.erros).forEach(function (k) { if (k !== 'filme') { erros[k] = vs.erros[k]; } });
    if (Object.keys(erros).length) { var erro = new Error('Dados inválidos.'); erro.campos = erros; throw erro; }
    var filme = {
      id: e.proximoIdFilme++,
      titulo: String(dados.titulo).trim(),
      genero: String(dados.genero).trim(),
      duracao: parseInt(dados.duracao, 10),
      poster: String(dados.poster || '').trim()
    };
    e.filmes.push(filme);
    e.sessoes.push({
      id: e.proximoIdSessao++,
      filmeId: filme.id,
      sala: parseInt(dados.sala, 10),
      dataHora: dados.data + 'T' + dados.horario,
      status: 'Disponível',
      ocupadosBase: []
    });
    salvar(e);
    return copiar(filme);
  }
  function ajustarEstoque(produtoId, quantidade) {
    var v = R.validarEstoque(quantidade);
    if (!v.ok) { throw new Error(v.mensagem); }
    var e = carregar();
    var p = porId(e.produtos, produtoId);
    if (!p) { throw new Error('Produto não encontrado.'); }
    p.estoque = v.valor;
    salvar(e);
  }
  var Carrinho = {
    ler: function () { return lerJSON(sessao, CHAVE_CARRINHO); },
    gravar: function (c) { sessao.gravar(CHAVE_CARRINHO, JSON.stringify(c)); },
    limpar: function () { sessao.remover(CHAVE_CARRINHO); },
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
  var Admin = {
    logado: function () { return sessao.ler(CHAVE_ADMIN) === '1'; },
    entrar: function () { sessao.gravar(CHAVE_ADMIN, '1'); },
    sair: function () { sessao.remover(CHAVE_ADMIN); }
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
  NS.Dados = {
    restaurarDemonstracao: restaurarDemonstracao,
    listarSessoes: listarSessoes,
    listarTodasSessoes: listarTodasSessoes,
    buscarSessao: buscarSessao,
    listarFilmes: listarFilmes,
    listarProdutos: listarProdutos,
    listarVendas: listarVendas,
    buscarVenda: buscarVenda,
    assentosOcupados: assentosOcupados,
    finalizarVenda: finalizarVenda,
    cancelarSessao: cancelarSessao,
    agendarSessao: agendarSessao,
    cadastrarFilmeComSessao: cadastrarFilmeComSessao,
    ajustarEstoque: ajustarEstoque,
    posterGerado: posterGerado,
    Carrinho: Carrinho,
    Admin: Admin,
    ultimaVenda: {
      ler: function () { var v = sessao.ler('cineplus.ultimaVenda'); return v ? parseInt(v, 10) : null; },
      gravar: function (id) { sessao.gravar('cineplus.ultimaVenda', String(id)); }
    }
  };
})(window);
