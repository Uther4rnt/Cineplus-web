(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;

  var titulo = document.getElementById('titulo-compra');
  var voltar = document.getElementById('voltar');
  var erroPagina = document.getElementById('erro-pagina');
  var areaCompra = document.getElementById('area-compra');
  var listaLanches = document.getElementById('lista-lanches');
  var resumoCurto = document.getElementById('resumo-curto');
  var resumoItens = document.getElementById('resumo-itens');
  var txtTotal = document.getElementById('total');
  var formas = document.getElementById('formas');
  var msg = document.getElementById('mensagem');
  var btnFinalizar = document.getElementById('btn-finalizar');

  var carrinho = null;
  var sessao = null;
  var produtos = [];
  var campos = {}; 

  function bloquear(texto, linkTexto, linkHref) {
    titulo.textContent = 'Compra indisponível';
    erroPagina.hidden = false;
    erroPagina.textContent = texto + ' ';
    erroPagina.appendChild(UI.el('a', { href: linkHref, texto: linkTexto }));
  }

  function iniciar() {
    carrinho = D.Carrinho.ler();
    if (!carrinho) {
      return bloquear('Nenhuma compra em andamento.', 'Voltar para a lista de filmes', 'index.html');
    }
    Promise.all([D.carregarSessoes(), D.carregarProdutos()]).then(montarTela, function (erro) {
      bloquear(erro.message, 'Voltar para a lista de filmes', 'index.html');
    });
  }
  function montarTela() {

    if (carrinho.modo === 'ingressos') {
      sessao = D.buscarSessao(carrinho.sessaoId);
      if (!sessao) { return bloquear('Sessão não encontrada.', 'Voltar para a lista de filmes', 'index.html'); }
      if (carrinho.assentos.length === 0) {
        global.location.replace('assentos.html?sessao=' + encodeURIComponent(carrinho.sessaoId));
        return;
      }
      voltar.textContent = '< Voltar para assentos';
      voltar.href = 'assentos.html?sessao=' + encodeURIComponent(carrinho.sessaoId);
      var inicio = R.parseDataHora(sessao.dataHora);
      titulo.textContent = sessao.filme.titulo + ' · ' + R.rotuloSala(sessao.sala) + ' · ' +
        UI.rotuloDia(inicio, R.agora()) + ' às ' + R.formatarHora(inicio);
    } else {
      voltar.textContent = '< Voltar para filmes';
      voltar.href = 'index.html';
      titulo.textContent = 'Apenas lanches';
    }

    produtos = D.listarProdutos();
    produtos.forEach(function (p) {
      if ((carrinho.lanches[p.id] || 0) > p.estoque) { carrinho.lanches[p.id] = p.estoque; }
    });

    montarLanches();
    montarFormas();
    atualizarResumo();
    areaCompra.hidden = false;
  }

  function montarLanches() {
    UI.limpar(listaLanches);
    produtos.forEach(function (p) {
      var idCampo = 'qtd-' + p.id;
      var campo = UI.el('input', {
        class: 'quantidade__campo', id: idCampo, type: 'text', inputmode: 'numeric',
        autocomplete: 'off', value: String(carrinho.lanches[p.id] || 0), 'aria-describedby': 'erro-' + p.id
      });
      var menos = UI.el('button', { type: 'button', class: 'quantidade__botao', 'aria-label': 'Diminuir ' + p.nome, texto: '−' });
      var mais = UI.el('button', { type: 'button', class: 'quantidade__botao', 'aria-label': 'Aumentar ' + p.nome, texto: '+' });
      var erro = UI.el('p', { class: 'lanche__erro', id: 'erro-' + p.id, role: 'alert' });

      var classeEstoque = p.estoque === 0 ? 'estoque--zero' : (p.estoque <= p.minEstoque ? 'estoque--baixo' : '');
      var nome = p.nome + (p.detalhe ? ' (' + p.detalhe + ')' : '');

      var li = UI.el('li', { class: 'lanche' }, [
        UI.el('div', { class: 'lanche__info' }, [
          UI.el('h3', { class: 'lanche__nome', texto: nome }),
          UI.el('div', { class: 'lanche__dados' }, [
            UI.el('p', { texto: 'Preço: ' + R.formatarMoeda(p.preco) }),
            UI.el('p', { class: classeEstoque, texto: 'Em estoque: ' + p.estoque + (p.estoque === 0 ? ' (esgotado)' : '') }),
            UI.el('span', { class: 'quantidade' }, [
              UI.el('label', { class: 'so-leitor-de-tela', for: idCampo, texto: 'Quantidade de ' + p.nome }),
              menos, campo, mais
            ])
          ]),
          erro
        ]),
        UI.el('img', { class: 'lanche__imagem', src: p.imagem, alt: p.nome, width: 96, height: 96 })
      ]);
      listaLanches.appendChild(li);
      campos[p.id] = { campo: campo, erro: erro, menos: menos, mais: mais, produto: p };

      menos.addEventListener('click', function () { definir(p, (carrinho.lanches[p.id] || 0) - 1); });
      mais.addEventListener('click', function () { definir(p, (carrinho.lanches[p.id] || 0) + 1); });
      campo.addEventListener('input', function () { digitou(p); });
      campo.addEventListener('blur', function () { restaurar(p); });
    });
  }

  function mostrarErro(p, texto) {
    var c = campos[p.id];
    c.erro.textContent = texto;
    if (texto) { c.campo.setAttribute('aria-invalid', 'true'); } else { c.campo.removeAttribute('aria-invalid'); }
  }

  function definir(p, quantidade) {
    var v = R.validarQuantidade(String(quantidade), p.estoque, p.nome);
    if (!v.ok) {
      mostrarErro(p, v.mensagem); // mantém o valor atual
      return;
    }
    carrinho.lanches[p.id] = v.valor;
    campos[p.id].campo.value = String(v.valor);
    mostrarErro(p, '');
    atualizarResumo();
  }

  function digitou(p) {
    var c = campos[p.id];
    var v = R.validarQuantidade(c.campo.value, p.estoque, p.nome);
    if (v.ok) {
      carrinho.lanches[p.id] = v.valor;
      mostrarErro(p, '');
      atualizarResumo();
    } else {
      mostrarErro(p, v.mensagem);
    }
  }

  function restaurar(p) {
    var c = campos[p.id];
    var v = R.validarQuantidade(c.campo.value, p.estoque, p.nome);
    if (!v.ok) {
      c.campo.value = String(carrinho.lanches[p.id] || 0);
      mostrarErro(p, '');
    }
  }
  function montarFormas() {
    UI.limpar(formas);
    R.FORMAS_PAGAMENTO.forEach(function (f) {
      var radio = UI.el('input', { type: 'radio', name: 'forma', value: f.id, checked: carrinho.forma === f.id });
      var rotulo = UI.el('label', { class: 'forma' + (carrinho.forma === f.id ? ' forma--marcada' : '') }, [radio, f.descricao]);
      radio.addEventListener('change', function () {
        carrinho.forma = f.id;
        formas.querySelectorAll('.forma').forEach(function (l) { l.classList.remove('forma--marcada'); });
        rotulo.classList.add('forma--marcada');
        UI.mensagem(msg, '', '');
        D.Carrinho.gravar(carrinho);
      });
      formas.appendChild(rotulo);
    });
  }

  function atualizarResumo() {
    var resumo = R.calcularResumo(carrinho, produtos);
    resumoCurto.textContent = R.textoResumoCurto(resumo, sessao);
    UI.limpar(resumoItens);
    if (resumo.qtdAssentos > 0) {
      resumoItens.appendChild(UI.el('li', null, [
        UI.el('span', { texto: resumo.qtdAssentos + ' × Ingresso (' + R.textoAssentos(carrinho.assentos) + ')' }),
        UI.el('span', { texto: R.formatarMoeda(resumo.subtotalIngressos) })
      ]));
    }
    resumo.linhasLanches.forEach(function (l) {
      resumoItens.appendChild(UI.el('li', null, [
        UI.el('span', { texto: l.quantidade + ' × ' + l.nome }),
        UI.el('span', { texto: R.formatarMoeda(l.subtotal) })
      ]));
    });
    txtTotal.textContent = R.formatarMoeda(resumo.total);
    D.Carrinho.gravar(carrinho);
    produtos.forEach(function (p) {
      var q = carrinho.lanches[p.id] || 0;
      campos[p.id].menos.disabled = q <= 0;
      campos[p.id].mais.disabled = q >= p.estoque;
    });
  }
  btnFinalizar.addEventListener('click', function () {
    var resumo = R.calcularResumo(carrinho, produtos);
    if (resumo.qtdAssentos === 0 && resumo.qtdLanches === 0) {
      UI.mensagem(msg, 'Escolha pelo menos um ingresso ou um lanche.', 'erro');
      return;
    }
    var pg = R.validarPagamento(carrinho.forma);
    if (!pg.ok) {
      UI.mensagem(msg, pg.mensagem, 'erro');
      var primeira = formas.querySelector('input');
      if (primeira) { primeira.focus(); }
      return;
    }
    btnFinalizar.disabled = true;
    UI.mensagem(msg, 'Finalizando a compra...', '');
    D.finalizarVenda(carrinho, carrinho.forma).then(function (venda) {
      D.ultimaVenda.gravar(venda);
      D.Carrinho.limpar();
      global.location.href = 'confirmacao.html?venda=' + encodeURIComponent(venda.id);
    }, function (erro) {
      btnFinalizar.disabled = false;
      UI.mensagem(msg, erro.message, 'erro');
      if (erro.status === 400 && carrinho.modo === 'ingressos') {
        D.carregarAssentos(carrinho.sessaoId).then(function (ocupados) {
          var antes = carrinho.assentos.length;
          carrinho.assentos = carrinho.assentos.filter(function (a) { return ocupados.indexOf(a) < 0; });
          D.Carrinho.gravar(carrinho);
          if (carrinho.assentos.length === 0 && antes > 0) {
            UI.mensagem(msg, erro.message + ' Volte e escolha outros assentos.', 'erro');
          }
        }, function () {});
      }
    });
  });

  iniciar();
})(window);
