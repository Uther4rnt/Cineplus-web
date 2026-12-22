CREATE DATABASE IF NOT EXISTS cineplus CHARACTER SET utf8mb4;
USE cineplus;

CREATE TABLE IF NOT EXISTS Filme (
  idFilme    INT NOT NULL AUTO_INCREMENT,
  titulo     VARCHAR(100) NOT NULL,
  duracao    VARCHAR(45) NOT NULL,
  genero     VARCHAR(45) NOT NULL,
  poster_url BLOB NULL,
  PRIMARY KEY (idFilme)
);

CREATE TABLE IF NOT EXISTS Sala (
  idSala            INT NOT NULL AUTO_INCREMENT,
  Numero_sala       VARCHAR(45) NOT NULL,
  Capacidade_maxima INT NOT NULL,
  PRIMARY KEY (idSala)
);

CREATE TABLE IF NOT EXISTS Assento (
  idAssento      INT NOT NULL AUTO_INCREMENT,
  id_sala        INT NOT NULL,
  numero_assento INT NOT NULL,
  fila           VARCHAR(45) NOT NULL,
  PRIMARY KEY (idAssento),
  INDEX idx_assento_sala (id_sala),
  CONSTRAINT fk_assento_sala FOREIGN KEY (id_sala) REFERENCES Sala (idSala)
);

CREATE TABLE IF NOT EXISTS Sessao (
  idsessao  INT NOT NULL AUTO_INCREMENT,
  id_filme  INT NOT NULL,
  id_sala   INT NOT NULL,
  data_hora DATETIME NOT NULL,
  status    VARCHAR(45) NOT NULL,
  PRIMARY KEY (idsessao),
  INDEX idx_sessao_filme (id_filme),
  INDEX idx_sessao_sala (id_sala),
  CONSTRAINT fk_sessao_filme FOREIGN KEY (id_filme) REFERENCES Filme (idFilme),
  CONSTRAINT fk_sessao_sala  FOREIGN KEY (id_sala)  REFERENCES Sala (idSala)
);

CREATE TABLE IF NOT EXISTS Produto (
  idproduto  INT NOT NULL AUTO_INCREMENT,
  nome       VARCHAR(100) NOT NULL,
  preco      DECIMAL(10, 2) NOT NULL,
  imagem_url BLOB NULL,
  PRIMARY KEY (idproduto)
);

CREATE TABLE IF NOT EXISTS Estoque (
  idestoque        INT NOT NULL AUTO_INCREMENT,
  id_produto       INT NOT NULL,
  quantidade_atual INT NOT NULL,
  min_estoque      INT NOT NULL,
  PRIMARY KEY (idestoque),
  UNIQUE KEY uk_estoque_produto (id_produto),
  CONSTRAINT fk_estoque_produto FOREIGN KEY (id_produto) REFERENCES Produto (idproduto)
);

CREATE TABLE IF NOT EXISTS Venda (
  idvenda          INT NOT NULL AUTO_INCREMENT,
  data_hora_venda  DATETIME NOT NULL,
  valor_total      DECIMAL(10, 2) NOT NULL,
  status_pagamento VARCHAR(45) NOT NULL,
  PRIMARY KEY (idvenda)
);

CREATE TABLE IF NOT EXISTS Pagamento (
  idpagamento          INT NOT NULL AUTO_INCREMENT,
  id_venda             INT NOT NULL,
  tipo_pagamento       VARCHAR(45) NOT NULL,
  gateway_transacao_id VARCHAR(45) NULL,
  status_aprovacao     VARCHAR(45) NULL,
  PRIMARY KEY (idpagamento),
  INDEX idx_pagamento_venda (id_venda),
  CONSTRAINT fk_pagamento_venda FOREIGN KEY (id_venda) REFERENCES Venda (idvenda)
);

CREATE TABLE IF NOT EXISTS Ingresso (
  idingresso INT NOT NULL AUTO_INCREMENT,
  id_sessao  INT NOT NULL,
  id_venda   INT NOT NULL,
  id_assento INT NOT NULL,
  qr_code    BLOB NOT NULL,
  status     VARCHAR(45) NOT NULL,
  PRIMARY KEY (idingresso),
  UNIQUE KEY uk_ingresso_sessao_assento (id_sessao, id_assento),
  INDEX idx_ingresso_sessao (id_sessao),
  INDEX idx_ingresso_venda (id_venda),
  INDEX idx_ingresso_assento (id_assento),
  CONSTRAINT fk_ingresso_sessao  FOREIGN KEY (id_sessao)  REFERENCES Sessao (idsessao),
  CONSTRAINT fk_ingresso_venda   FOREIGN KEY (id_venda)   REFERENCES Venda (idvenda),
  CONSTRAINT fk_ingresso_assento FOREIGN KEY (id_assento) REFERENCES Assento (idAssento)
);

CREATE TABLE IF NOT EXISTS Item_venda (
  idItem_venda INT NOT NULL AUTO_INCREMENT,
  id_venda     INT NOT NULL,
  tipo_item    VARCHAR(45) NOT NULL,
  quantidade   VARCHAR(45) NULL,
  id_produto   INT NULL,
  PRIMARY KEY (idItem_venda),
  INDEX idx_item_venda_venda (id_venda),
  INDEX idx_item_venda_produto (id_produto),
  CONSTRAINT fk_item_venda_venda   FOREIGN KEY (id_venda)   REFERENCES Venda (idvenda),
  CONSTRAINT fk_item_venda_produto FOREIGN KEY (id_produto) REFERENCES Produto (idproduto)
);

CREATE TABLE IF NOT EXISTS assentos_ocupados (
  id             INT NOT NULL AUTO_INCREMENT,
  id_sessao      INT NOT NULL,
  numero_assento VARCHAR(10) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_assentos_ocupados_sessao FOREIGN KEY (id_sessao) REFERENCES Sessao (idsessao)
);
