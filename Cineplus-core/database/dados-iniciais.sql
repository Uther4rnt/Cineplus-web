USE cineplus;
SET NAMES utf8mb4;

INSERT INTO Sala (idSala, Numero_sala, Capacidade_maxima) VALUES
  (1, 'Sala 01', 50),
  (2, 'Sala 02', 50),
  (3, 'Sala 03', 60),
  (4, 'Sala 04', 40)
ON DUPLICATE KEY UPDATE idSala = idSala;

INSERT INTO Produto (idproduto, nome, preco) VALUES
  (1, 'Pipoca Grande', 20.00),
  (2, 'Pipoca Média',  15.00),
  (3, 'Refri Grande',  10.00),
  (4, 'Refri Médio',    7.00)
ON DUPLICATE KEY UPDATE idproduto = idproduto;

INSERT INTO Estoque (id_produto, quantidade_atual, min_estoque)
SELECT p.idproduto, 100, 5
FROM Produto p
WHERE p.idproduto IN (1, 2, 3, 4)
  AND NOT EXISTS (SELECT 1 FROM Estoque e WHERE e.id_produto = p.idproduto);
