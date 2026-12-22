(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;
  var doc = document;

  var msg = doc.getElementById('mensagem');
  var ABAS = ['vendas', 'sessoes', 'estoque'];
  var abaAtual = 'vendas';

  function ativarAba(nome, focar) {
    abaAtual = nome;
    ABAS.forEach(function (a) {
      var botao = doc.getElementById('aba-' + a);
      var sel = a === nome;
      botao.setAttribute('aria-selected', sel ? 'true' : 'false');
      botao.tabIndex = sel ? 0 : -1;
      doc.getElementById('painel-' + a).hidden = !sel;
      if (sel && focar) { botao.focus(); }
    });
    UI.mensagem(msg, '', '');
  }

  ABAS.forEach(function (a, i) {
    var botao = doc.getElementById('aba-' + a);
    botao.addEventListener('click', function () { ativarAba(a, false); });
    botao.addEventListener('keydown', function (ev) {
      var novo = null;
      if (ev.key === 'ArrowRight') { novo = (i + 1) % ABAS.length; }
      else if (ev.key === 'ArrowLeft') { novo = (i + ABAS.length - 1) % ABAS.length; }
      else if (ev.key === 'Home') { novo = 0; }
      else if (ev.key === 'End') { novo = ABAS.length - 1; }
      if (novo !== null) { ev.preventDefault(); ativarAba(ABAS[novo], true); }
    });
  });

  function montarTabela(destino, legenda, colunas, linhas, textoVazio) {
    UI.limpar(destino);
    if (!linhas.length) {
      destino.appendChild(UI.el('p', { class: 'tabela-vazia', texto: textoVazio }));
      return;
    }
    var cabecalho = UI.el('tr', null, colunas.map(function (c) {
      return UI.el('th', { scope: 'col', class: c.num ? 'num' : '', texto: c.titulo });
    }));
    var corpo = UI.el('tbody', null, linhas.map(function (l) {
      return UI.el('tr', null, l.map(function (cel, i) {
        var valor = cel, classe = colunas[i].num ? 'num' : '';
        if (cel && typeof cel === 'object' && cel.v !== undefined) { valor = cel.v; classe += ' ' + (cel.classe || ''); }
        return UI.el('td', { class: classe.trim() }, [valor]);
      }));
    }));
    destino.appendChild(UI.el('table', null, [
      UI.el('caption', { class: 'so-leitor-de-tela', texto: legenda }),
      UI.el('thead', null, [cabecalho]),
      corpo
    ]));
  }

  function desenharVendas() {
    var vendas = D.listarVendas();
    var total = vendas.reduce(function (s, v) { return s + v.valorTotal; }, 0);
    doc.getElementById('resumo-vendas').textContent =
      vendas.length + (vendas.length === 1 ? ' venda' : ' vendas') + ' · total ' + R.formatarMoeda(total);
    montarTabela(doc.getElementById('tabela-vendas'), 'Vendas realizadas',
      [{ titulo: 'Data/Hora' }, { titulo: 'Item/sessão' }, { titulo: 'Assentos' }, { titulo: 'Valor total', num: true }, { titulo: 'Status' }],
      vendas.map(function (v) {
        return [
          R.formatarDataHora(R.parseDataHora(v.dataHora)),
          v.descricaoSessao,
          R.textoAssentos(v.assentos),
          R.formatarMoeda(v.valorTotal),
          v.status
        ];
      }), 'Nenhuma venda registrada ainda.');
  }

  function desenharSessoes() {
    var sessoes = D.listarSessoes();
    var agora = R.agora();
    doc.getElementById('resumo-sessoes').textContent =
      sessoes.length + (sessoes.length === 1 ? ' sessão cadastrada' : ' sessões cadastradas') + ' (as canceladas não aparecem)';
    montarTabela(doc.getElementById('tabela-sessoes'), 'Sessões cadastradas',
      [{ titulo: 'Data/Hora' }, { titulo: 'Filme' }, { titulo: 'Sala' }, { titulo: 'Status' }, { titulo: 'Ação' }],
      sessoes.map(function (s) {
        var iniciada = R.sessaoJaIniciada(s, agora);
        var status = iniciada ? 'Já iniciada' : 'Disponível';
        var botaoEditar = UI.el('button', {
          type: 'button', class: 'botao botao--secundario botao--pequeno', texto: 'Editar'
        });
        botaoEditar.addEventListener('click', function () { abrirEdicao(s); });
        var botao = UI.el('button', {
          type: 'button', class: 'botao botao--secundario botao--pequeno', texto: 'Cancelar sessão'
        });
        botao.addEventListener('click', function () { pedirCancelamento(s); });
        return [
          R.formatarDataHora(R.parseDataHora(s.dataHora)),
          s.filme.titulo,
          R.rotuloSala(s.sala),
          status,
          UI.el('span', { class: 'acoes-linha' }, [botaoEditar, ' ', botao])
        ];
      }), 'Nenhuma sessão cadastrada.');
  }

  function desenharEstoque() {
    var produtos = D.listarProdutos();
    var baixos = produtos.filter(function (p) { return p.estoque <= p.minEstoque; }).length;
    doc.getElementById('resumo-estoque').textContent =
      produtos.length + ' produtos' + (baixos ? ' · ' + baixos + ' com estoque baixo ou esgotado' : '');
    montarTabela(doc.getElementById('tabela-estoque'), 'Controle de estoque',
      [{ titulo: 'Nome' }, { titulo: 'Preço', num: true }, { titulo: 'Quantidade atual', num: true }, { titulo: 'Situação' }, { titulo: 'Ação' }],
      produtos.map(function (p) {
        var situacao = p.estoque === 0 ? 'Esgotado' : (p.estoque <= p.minEstoque ? 'Estoque baixo' : 'OK');
        var botao = UI.el('button', { type: 'button', class: 'botao botao--secundario botao--pequeno', texto: 'Editar quantidade' });
        botao.addEventListener('click', function () { abrirEstoque(p); });
        return [p.nome + (p.detalhe ? ' (' + p.detalhe + ')' : ''), R.formatarMoeda(p.preco), String(p.estoque), situacao, botao];
      }), 'Nenhum produto cadastrado.');
  }

  function desenharTudo() {
    desenharVendas();
    desenharSessoes();
    desenharEstoque();
  }
  function tratarErro(erro) {
    if (erro && erro.status === 401) {
      global.location.replace('login.html');
      return;
    }
    UI.mensagem(msg, erro.message, 'erro');
  }
  function recarregar() {
    return Promise.all([D.carregarVendas(), D.carregarSessoes(), D.carregarProdutos(), D.carregarFilmes()])
      .then(desenharTudo);
  }
  function aposGravar(aba, texto) {
    return recarregar().then(function () {
      if (aba) { ativarAba(aba, false); }
      if (texto) { UI.toast(texto, 'ok'); }
    }, tratarErro);
  }
  function mostrarErros(form, erros) {
    var alias = { filme: 'filmeId' };
    form.querySelectorAll('.erro-campo').forEach(function (p) {
      var chave = p.getAttribute('data-para');
      p.textContent = erros[chave] || '';
      var campo = form.elements[alias[chave] || chave];
      if (campo) {
        if (erros[chave]) { campo.setAttribute('aria-invalid', 'true'); } else { campo.removeAttribute('aria-invalid'); }
      }
    });
  }

  function mensagemNoForm(form, texto) {
    var p = form.querySelector('[data-msg-form]');
    if (p) { UI.mensagem(p, texto, texto ? 'erro' : ''); }
  }

  function valores(form) {
    var o = {};
    Array.prototype.forEach.call(form.elements, function (c) { if (c.name) { o[c.name] = c.value; } });
    return o;
  }

  function preencherSalaHorario(selSala, selHorario) {
    UI.limpar(selSala);
    selSala.appendChild(UI.el('option', { value: '', texto: 'Escolha...' }));
    R.SALAS.forEach(function (s) {
      selSala.appendChild(UI.el('option', { value: String(s.numero), texto: R.rotuloSala(s.numero) + ' (' + s.capacidade + ' lugares)' }));
    });
    UI.limpar(selHorario);
    selHorario.appendChild(UI.el('option', { value: '', texto: 'Escolha...' }));
    R.HORARIOS.forEach(function (h) { selHorario.appendChild(UI.el('option', { value: h, texto: h })); });
  }

  function hojeTexto() { return R.chaveData(R.agora()); }

  doc.querySelectorAll('dialog [data-fechar]').forEach(function (b) {
    b.addEventListener('click', function () { UI.fecharDialogo(b.closest('dialog')); });
  });

  var dlgFilme = doc.getElementById('dlg-filme');
  var formFilme = doc.getElementById('form-filme');

  doc.getElementById('btn-cadastrar').addEventListener('click', function () {
    formFilme.reset();
    preencherSalaHorario(doc.getElementById('f-sala'), doc.getElementById('f-horario'));
    doc.getElementById('f-data').min = hojeTexto();
    mostrarErros(formFilme, {});
    mensagemNoForm(formFilme, '');
    UI.abrirDialogo(dlgFilme);
    doc.getElementById('f-titulo').focus();
  });

  formFilme.addEventListener('submit', function (ev) {
    ev.preventDefault();
    D.cadastrarFilmeComSessao(valores(formFilme)).then(function () {
      UI.fecharDialogo(dlgFilme);
      return aposGravar('sessoes', 'Filme cadastrado e sessão agendada.');
    }, function (e) {
      if (e.status === 401) { return tratarErro(e); }
      mostrarErros(formFilme, e.campos || {});
      mensagemNoForm(formFilme, e.campos ? '' : e.message);
      if (!e.campos) { /* mensagem já mostrada na janela */ }
      else {
        var primeiro = formFilme.querySelector('[aria-invalid="true"]');
        if (primeiro) { primeiro.focus(); }
      }
    });
  });

  var dlgSessao = doc.getElementById('dlg-sessao');
  var formSessao = doc.getElementById('form-sessao');

  doc.getElementById('btn-agendar').addEventListener('click', function () {
    var filmes = D.listarFilmes();
    var sel = doc.getElementById('s-filme');
    UI.limpar(sel);
    sel.appendChild(UI.el('option', { value: '', texto: 'Escolha...' }));
    filmes.forEach(function (f) { sel.appendChild(UI.el('option', { value: String(f.id), texto: f.titulo })); });
    formSessao.reset();
    preencherSalaHorario(doc.getElementById('s-sala'), doc.getElementById('s-horario'));
    doc.getElementById('s-data').min = hojeTexto();
    mostrarErros(formSessao, {});
    mensagemNoForm(formSessao, '');
    UI.abrirDialogo(dlgSessao);
    sel.focus();
  });

  formSessao.addEventListener('submit', function (ev) {
    ev.preventDefault();
    D.agendarSessao(valores(formSessao)).then(function () {
      UI.fecharDialogo(dlgSessao);
      return aposGravar('sessoes', 'Sessão agendada.');
    }, function (e) {
      if (e.status === 401) { return tratarErro(e); }
      mostrarErros(formSessao, e.campos || {});
      mensagemNoForm(formSessao, e.campos ? '' : e.message);
      if (!e.campos) { /* mensagem já mostrada na janela */ }
      else {
        var primeiro = formSessao.querySelector('[aria-invalid="true"]');
        if (primeiro) { primeiro.focus(); }
      }
    });
  });

  var dlgEditar = doc.getElementById('dlg-editar');
  var formEditar = doc.getElementById('form-editar');
  var sessaoEditando = null;

  function abrirEdicao(s) {
    sessaoEditando = s;
    formEditar.reset();
    preencherSalaHorario(doc.getElementById('ed-sala'), doc.getElementById('ed-horario'));
    doc.getElementById('ed-titulo').value = s.filme.titulo;
    doc.getElementById('ed-genero').value = s.filme.genero;
    doc.getElementById('ed-duracao').value = String(parseInt(s.filme.duracao, 10) || '');
    doc.getElementById('ed-sala').value = String(s.sala);
    doc.getElementById('ed-data').value = s.dataHora.slice(0, 10);
    doc.getElementById('ed-horario').value = s.dataHora.slice(11, 16);
    mostrarErros(formEditar, {});
    mensagemNoForm(formEditar, '');
    UI.abrirDialogo(dlgEditar);
    doc.getElementById('ed-titulo').focus();
  }

  formEditar.addEventListener('submit', function (ev) {
    ev.preventDefault();
    D.editarSessaoEFilme(sessaoEditando, valores(formEditar)).then(function () {
      UI.fecharDialogo(dlgEditar);
      return aposGravar('sessoes', 'Alterações salvas.');
    }, function (e) {
      if (e.status === 401) { return tratarErro(e); }
      mostrarErros(formEditar, e.campos || {});
      mensagemNoForm(formEditar, e.campos ? '' : e.message); 
      if (!e.campos) { }
      else {
        var primeiro = formEditar.querySelector('[aria-invalid="true"]');
        if (primeiro) { primeiro.focus(); }
      }
    });
  });

  var dlgEstoque = doc.getElementById('dlg-estoque');
  var formEstoque = doc.getElementById('form-estoque');
  var produtoEditando = null;

  function abrirEstoque(p) {
    produtoEditando = p;
    doc.getElementById('dlg-estoque-produto').textContent = p.nome + ' · quantidade atual: ' + p.estoque;
    formEstoque.reset();
    doc.getElementById('e-quantidade').value = String(p.estoque);
    mostrarErros(formEstoque, {});
    UI.abrirDialogo(dlgEstoque);
    doc.getElementById('e-quantidade').select();
  }

  formEstoque.addEventListener('submit', function (ev) {
    ev.preventDefault();
    var v = R.validarEstoque(doc.getElementById('e-quantidade').value);
    if (!v.ok) { mostrarErros(formEstoque, { quantidade: v.mensagem }); return; }
    D.ajustarEstoque(produtoEditando.id, v.valor).then(function () {
      UI.fecharDialogo(dlgEstoque);
      return aposGravar(null, 'Estoque de ' + produtoEditando.nome + ' atualizado.');
    }, function (e) {
      if (e.status === 401) { return tratarErro(e); }
      mostrarErros(formEstoque, { quantidade: e.message });
    });
  });

  var dlgConfirmar = doc.getElementById('dlg-confirmar');
  function confirmar(titulo, texto, rotuloSim) {
    return new Promise(function (resolver) {
      doc.getElementById('dlg-confirmar-titulo').textContent = titulo;
      doc.getElementById('dlg-confirmar-texto').textContent = texto;
      var sim = doc.getElementById('dlg-confirmar-sim');
      var nao = doc.getElementById('dlg-confirmar-nao');
      sim.textContent = rotuloSim || 'Confirmar';
      var resolvido = false;
      function terminar(resposta) {
        if (resolvido) { return; }
        resolvido = true;
        sim.removeEventListener('click', aoSim);
        nao.removeEventListener('click', aoNao);
        dlgConfirmar.removeEventListener('close', aoFechar);
        UI.fecharDialogo(dlgConfirmar);
        resolver(resposta);
      }
      function aoSim() { terminar(true); }
      function aoNao() { terminar(false); }
      function aoFechar() { terminar(false); }
      sim.addEventListener('click', aoSim);
      nao.addEventListener('click', aoNao);
      dlgConfirmar.addEventListener('close', aoFechar);
      UI.abrirDialogo(dlgConfirmar);
      nao.focus();
    });
  }

  function pedirCancelamento(s) {
    var v = R.validarCancelamento(s, R.agora());
    if (!v.ok) {
      UI.mensagem(msg, v.mensagem, 'erro');
      return;
    }
    UI.mensagem(msg, '', '');
    var inicio = R.parseDataHora(s.dataHora);
    confirmar('Cancelar sessão',
      'Deseja realmente cancelar a sessão de "' + s.filme.titulo + '" (' + R.rotuloSala(s.sala) + ', ' +
      R.formatarDataHora(inicio) + ')? Ela deixará de aparecer na lista de filmes.',
      'Cancelar sessão').then(function (sim) {
      if (!sim) { return; }
      D.cancelarSessao(s.id).then(function () {
        return recarregar();
      }).then(function () {
        UI.mensagem(msg, 'Sessão cancelada com sucesso.', 'ok');
      }, tratarErro);
    });
  }

  doc.getElementById('btn-estoque').addEventListener('click', function () { ativarAba('estoque', true); });

  doc.getElementById('btn-sair').addEventListener('click', function () {
    var ir = function () { global.location.href = 'index.html'; };
    D.sair().then(ir, ir); 
  });
  recarregar().then(function () {
    doc.getElementById('conteudo').hidden = false;
    ativarAba('vendas', false);
  }, function (erro) {
    if (erro.status === 401) { return tratarErro(erro); }
    doc.getElementById('conteudo').hidden = false;
    UI.mensagem(msg, erro.message, 'erro');
  });
})(window);
