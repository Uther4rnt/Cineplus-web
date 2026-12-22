(function (global) {
  'use strict';

  var NS = (global.Cineplus = global.Cineplus || {});
  var PRECO_INGRESSO = 35.0;
  var MAX_ASSENTOS_POR_COMPRA = 10;

  var HORARIOS = ['14:00', '16:00', '19:00'];
  var ASSENTOS_POR_FILA = 10;
  var SALAS = [
    { numero: 1, capacidade: 50 },
    { numero: 2, capacidade: 50 },
    { numero: 3, capacidade: 60 },
    { numero: 4, capacidade: 40 }
  ];

  var FORMAS_PAGAMENTO = [
    { id: 'PIX', descricao: 'Pix' },
    { id: 'DEBITO', descricao: 'Débito' },
    { id: 'CREDITO', descricao: 'Crédito' },
    { id: 'DINHEIRO', descricao: 'Dinheiro' }
  ];
  function dois(n) { return (n < 10 ? '0' : '') + n; }

  function formatarMoeda(valor) {
    var negativo = valor < 0;
    var partes = Math.abs(valor).toFixed(2).split('.');
    var inteiro = partes[0].replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    return (negativo ? '-' : '') + 'R$ ' + inteiro + ',' + partes[1];
  }

  function rotuloSala(numero) { return 'Sala ' + dois(numero); }

  function parseDataHora(texto) {
    var m = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/.exec(String(texto));
    if (!m) { return null; }
    return new Date(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], 0, 0);
  }
  function paraTexto(data) {
    return data.getFullYear() + '-' + dois(data.getMonth() + 1) + '-' + dois(data.getDate()) +
      'T' + dois(data.getHours()) + ':' + dois(data.getMinutes());
  }

  /** Date -> "2026-06-08" */
  function chaveData(data) {
    return data.getFullYear() + '-' + dois(data.getMonth() + 1) + '-' + dois(data.getDate());
  }

  function formatarData(data) { return dois(data.getDate()) + '/' + dois(data.getMonth() + 1) + '/' + data.getFullYear(); }
  function formatarHora(data) { return dois(data.getHours()) + ':' + dois(data.getMinutes()); }
  function formatarDataHora(data) { return formatarData(data) + ' ' + formatarHora(data); }
  function formatarIdVenda(id) {
    var s = String(id);
    while (s.length < 8) { s = '0' + s; }
    return s;
  }

  function assentoValido(codigo) {
    return /^[A-Z]\d{1,3}$/.test(String(codigo));
  }

  function filasDaSala(numeroSala) {
    var sala = null;
    for (var i = 0; i < SALAS.length; i++) { if (SALAS[i].numero === numeroSala) { sala = SALAS[i]; } }
    if (!sala) { return []; }
    var total = Math.round(sala.capacidade / ASSENTOS_POR_FILA);
    var letras = [];
    for (var f = 0; f < total; f++) { letras.push(String.fromCharCode(65 + f)); }
    return letras;
  }

  function ordenarAssentos(lista) {
    return lista.slice().sort(function (a, b) {
      if (a.charAt(0) !== b.charAt(0)) { return a.charAt(0) < b.charAt(0) ? -1 : 1; }
      return parseInt(a.slice(1), 10) - parseInt(b.slice(1), 10);
    });
  }

  function textoAssentos(lista) {
    return lista.length ? ordenarAssentos(lista).join(', ') : '-';
  }
  function alternarAssento(selecionados, codigo, ocupados) {
    if (!assentoValido(codigo)) {
      return { ok: false, selecionados: selecionados, mensagem: 'Assento inválido: ' + codigo };
    }
    var i = selecionados.indexOf(codigo);
    if (i >= 0) {
      var menos = selecionados.slice();
      menos.splice(i, 1);
      return { ok: true, selecionados: menos, mensagem: '' };
    }
    if (ocupados.indexOf(codigo) >= 0) {
      return { ok: false, selecionados: selecionados, mensagem: 'O assento ' + codigo + ' já está ocupado!' };
    }
    if (selecionados.length >= MAX_ASSENTOS_POR_COMPRA) {
      return {
        ok: false, selecionados: selecionados,
        mensagem: 'Você pode escolher no máximo ' + MAX_ASSENTOS_POR_COMPRA + ' assentos por compra.'
      };
    }
    return { ok: true, selecionados: selecionados.concat([codigo]), mensagem: '' };
  }

  function sessaoJaIniciada(sessao, agora) {
    var inicio = parseDataHora(sessao.dataHora);
    return !(inicio.getTime() > agora.getTime());
  }

  function sessaoCancelada(sessao) { return sessao.status === 'Cancelada'; }
  function descricaoSessao(sessao, filme) {
    if (!sessao || !filme) { return 'Apenas Lanches'; }
    var inicio = parseDataHora(sessao.dataHora);
    return filme.titulo + ' (' + formatarHora(inicio) + ') - ' + rotuloSala(sessao.sala);
  }

  function validarQuantidade(texto, estoque, nomeProduto) {
    var s = String(texto).trim();
    if (s === '') { return { ok: false, valor: 0, mensagem: 'Informe uma quantidade.' }; }
    if (!/^-?\d+$/.test(s)) { return { ok: false, valor: 0, mensagem: 'Use apenas números inteiros.' }; }
    var n = parseInt(s, 10);
    if (n < 0) { return { ok: false, valor: 0, mensagem: 'A quantidade não pode ser negativa!' }; }
    if (n > estoque) { return { ok: false, valor: estoque, mensagem: 'Estoque insuficiente para ' + nomeProduto + '!' }; }
    return { ok: true, valor: n, mensagem: '' };
  }

  function calcularResumo(carrinho, produtos) {
    var qtdAssentos = carrinho.assentos.length;
    var subtotalIngressos = qtdAssentos * PRECO_INGRESSO;
    var linhas = [];
    var subtotalLanches = 0;
    var qtdLanches = 0;
    produtos.forEach(function (p) {
      var q = carrinho.lanches[p.id] || 0;
      if (q > 0) {
        var sub = q * p.preco;
        subtotalLanches += sub;
        qtdLanches += q;
        linhas.push({ nome: p.nome, quantidade: q, preco: p.preco, subtotal: sub });
      }
    });
    return {
      qtdAssentos: qtdAssentos,
      subtotalIngressos: subtotalIngressos,
      linhasLanches: linhas,
      qtdLanches: qtdLanches,
      subtotalLanches: subtotalLanches,
      total: subtotalIngressos + subtotalLanches
    };
  }

  function textoResumoCurto(resumo, sessao) {
    var partes = [];
    if (resumo.qtdAssentos > 0) {
      partes.push(resumo.qtdAssentos + (resumo.qtdAssentos === 1 ? ' ingresso' : ' ingressos') +
        (sessao ? ' (' + rotuloSala(sessao.sala) + ')' : ''));
    }
    if (resumo.qtdLanches > 0) { partes.push(resumo.qtdLanches + (resumo.qtdLanches === 1 ? ' lanche' : ' lanches')); }
    return partes.length ? partes.join(' + ') : 'Nenhum item escolhido';
  }

  function validarPagamento(formaId) {
    for (var i = 0; i < FORMAS_PAGAMENTO.length; i++) {
      if (FORMAS_PAGAMENTO[i].id === formaId) { return { ok: true, mensagem: '' }; }
    }
    return { ok: false, mensagem: 'Selecione uma forma de pagamento antes de finalizar!' };
  }

  function descricaoForma(formaId) {
    for (var i = 0; i < FORMAS_PAGAMENTO.length; i++) {
      if (FORMAS_PAGAMENTO[i].id === formaId) { return FORMAS_PAGAMENTO[i].descricao; }
    }
    return '';
  }

  function statusDaVenda(formaId) { return 'Finalizado (' + descricaoForma(formaId) + ')'; }

  function validarLogin(usuario, senha) {
    var erros = {};
    var u = String(usuario).trim();
    if (u === '') { erros.usuario = 'Informe o usuário.'; }
    else if (u.length < 3) { erros.usuario = 'O usuário precisa ter pelo menos 3 caracteres.'; }
    if (String(senha) === '') { erros.senha = 'Informe a senha.'; }
    else if (String(senha).length < 4) { erros.senha = 'A senha precisa ter pelo menos 4 caracteres.'; }
    return { ok: Object.keys(erros).length === 0, erros: erros };
  }

  function validarFilme(d) {
    var erros = {};
    var titulo = String(d.titulo || '').trim();
    if (titulo === '') { erros.titulo = 'Informe o título.'; }
    else if (titulo.length > 100) { erros.titulo = 'O título pode ter no máximo 100 caracteres.'; }
    var genero = String(d.genero || '').trim();
    if (genero === '') { erros.genero = 'Informe o gênero.'; }
    var dur = String(d.duracao === undefined ? '' : d.duracao).trim();
    if (dur === '') { erros.duracao = 'Informe a duração em minutos.'; }
    else if (!/^\d+$/.test(dur) || parseInt(dur, 10) < 1 || parseInt(dur, 10) > 600) {
      erros.duracao = 'A duração deve ser um número inteiro de 1 a 600 minutos.';
    }
    var poster = String(d.poster || '').trim();
    if (poster !== '' && !/^https?:\/\/\S+$/i.test(poster)) {
      erros.poster = 'Use um endereço que comece com http:// ou https://, ou deixe em branco.';
    }
    return { ok: Object.keys(erros).length === 0, erros: erros };
  }

  function validarSessao(d, sessoes, agora) {
    var erros = {};
    if (!d.filmeId) { erros.filme = 'Escolha o filme.'; }
    var sala = parseInt(d.sala, 10);
    var salaExiste = SALAS.some(function (s) { return s.numero === sala; });
    if (!salaExiste) { erros.sala = 'Escolha uma sala.'; }
    if (HORARIOS.indexOf(d.horario) < 0) { erros.horario = 'Escolha um horário.'; }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(String(d.data || ''))) { erros.data = 'Informe a data.'; }
    if (!erros.data && !erros.horario) {
      var inicio = parseDataHora(d.data + 'T' + d.horario);
      if (!inicio || paraTexto(inicio).slice(0, 10) !== d.data) {
        erros.data = 'Data inválida.';
      } else if (!(inicio.getTime() > agora.getTime())) {
        erros.data = 'A sessão precisa ser em um horário futuro.';
      } else if (!erros.sala) {
        var texto = paraTexto(inicio);
        var conflito = sessoes.some(function (s) {
          return s.sala === sala && s.dataHora === texto && !sessaoCancelada(s);
        });
        if (conflito) { erros.horario = rotuloSala(sala) + ' já tem uma sessão nesse dia e horário.'; }
      }
    }
    return { ok: Object.keys(erros).length === 0, erros: erros };
  }

  function validarCancelamento(sessao, agora) {
    if (sessaoCancelada(sessao)) { return { ok: false, mensagem: 'Esta sessão já está cancelada.' }; }
    if (sessaoJaIniciada(sessao, agora)) {
      return { ok: false, mensagem: 'Não é permitido cancelar sessões já iniciadas ou concluídas!' };
    }
    return { ok: true, mensagem: '' };
  }

  function validarEstoque(texto) {
    var s = String(texto).trim();
    if (s === '') { return { ok: false, valor: 0, mensagem: 'Informe a quantidade.' }; }
    if (!/^-?\d+$/.test(s)) { return { ok: false, valor: 0, mensagem: 'Use apenas números inteiros.' }; }
    var n = parseInt(s, 10);
    if (n < 0) { return { ok: false, valor: 0, mensagem: 'A quantidade não pode ser negativa!' }; }
    if (n > 100000) { return { ok: false, valor: 0, mensagem: 'Quantidade alta demais (máximo 100000).' }; }
    return { ok: true, valor: n, mensagem: '' };
  }

  NS.Regras = {
    PRECO_INGRESSO: PRECO_INGRESSO,
    MAX_ASSENTOS_POR_COMPRA: MAX_ASSENTOS_POR_COMPRA,
    HORARIOS: HORARIOS,
    ASSENTOS_POR_FILA: ASSENTOS_POR_FILA,
    SALAS: SALAS,
    FORMAS_PAGAMENTO: FORMAS_PAGAMENTO,
    agora: function () { return new Date(); },
    formatarMoeda: formatarMoeda,
    rotuloSala: rotuloSala,
    parseDataHora: parseDataHora,
    paraTexto: paraTexto,
    chaveData: chaveData,
    formatarData: formatarData,
    formatarHora: formatarHora,
    formatarDataHora: formatarDataHora,
    formatarIdVenda: formatarIdVenda,
    assentoValido: assentoValido,
    filasDaSala: filasDaSala,
    ordenarAssentos: ordenarAssentos,
    textoAssentos: textoAssentos,
    alternarAssento: alternarAssento,
    sessaoJaIniciada: sessaoJaIniciada,
    sessaoCancelada: sessaoCancelada,
    descricaoSessao: descricaoSessao,
    validarQuantidade: validarQuantidade,
    calcularResumo: calcularResumo,
    textoResumoCurto: textoResumoCurto,
    validarPagamento: validarPagamento,
    descricaoForma: descricaoForma,
    statusDaVenda: statusDaVenda,
    validarLogin: validarLogin,
    validarFilme: validarFilme,
    validarSessao: validarSessao,
    validarCancelamento: validarCancelamento,
    validarEstoque: validarEstoque
  };
})(window);
