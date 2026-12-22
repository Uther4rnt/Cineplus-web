(function (global) {
  'use strict';

  var NS = global.Cineplus;
  var R = NS.Regras, D = NS.Api, UI = NS.UI;

  var form = document.getElementById('form-login');
  var usuario = document.getElementById('usuario');
  var senha = document.getElementById('senha');
  var erroUsuario = document.getElementById('erro-usuario');
  var erroSenha = document.getElementById('erro-senha');
  var msg = document.getElementById('mensagem');
  var btnLimpar = document.getElementById('btn-limpar');
  var btnMostrar = document.getElementById('btn-mostrar');

  function marcar(campo, erroEl, texto) {
    erroEl.textContent = texto || '';
    if (texto) { campo.setAttribute('aria-invalid', 'true'); } else { campo.removeAttribute('aria-invalid'); }
  }

  function limparErros() {
    marcar(usuario, erroUsuario, '');
    marcar(senha, erroSenha, '');
    UI.mensagem(msg, '', '');
  }

  form.addEventListener('submit', function (ev) {
    ev.preventDefault();
    limparErros();
    var v = R.validarLogin(usuario.value, senha.value);
    if (!v.ok) {
      marcar(usuario, erroUsuario, v.erros.usuario);
      marcar(senha, erroSenha, v.erros.senha);
      (v.erros.usuario ? usuario : senha).focus();
      return;
    }
    var botao = document.getElementById('btn-entrar');
    botao.disabled = true;
    D.entrar(usuario.value.trim(), senha.value).then(function () {
      global.location.href = 'admin.html';
    }, function (erro) {
      botao.disabled = false;
      UI.mensagem(msg, erro.message, 'erro');
      senha.value = '';
      senha.focus();
    });
  });
  btnLimpar.addEventListener('click', function () {
    form.reset();
    limparErros();
    usuario.focus();
  });

  btnMostrar.addEventListener('click', function () {
    var mostrando = senha.type === 'text';
    senha.type = mostrando ? 'password' : 'text';
    btnMostrar.textContent = mostrando ? 'Mostrar' : 'Ocultar';
    btnMostrar.setAttribute('aria-pressed', mostrando ? 'false' : 'true');
  });
  usuario.addEventListener('input', function () { marcar(usuario, erroUsuario, ''); });
  senha.addEventListener('input', function () { marcar(senha, erroSenha, ''); });

  usuario.focus();
})(window);
