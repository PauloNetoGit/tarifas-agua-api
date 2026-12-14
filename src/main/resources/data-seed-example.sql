-- Exemplo de seed (opcional). Ajuste conforme necessário.
-- Insere uma tabela tarifária de exemplo com as 4 categorias.

INSERT INTO tabelas_tarifarias (nome, vigencia_inicio, vigencia_fim, ativa, criada_em)
VALUES ('Tabela Padrão 2026', '2026-01-01 00:00:00', NULL, TRUE, NOW());

-- Assumindo que a tabela acima recebeu id = 1 (ambiente limpo).
INSERT INTO categorias_tarifa (tabela_tarifaria_id, categoria) VALUES
(1, 'COMERCIAL'),
(1, 'INDUSTRIAL'),
(1, 'PARTICULAR'),
(1, 'PUBLICO');

-- Faixas INDUSTRIAL (id categoria depende da ordem; em uso real consulte os IDs)
-- Exemplo abaixo assume IDs 1..4 na ordem inserida.
INSERT INTO faixas_consumo (categoria_tarifa_id, inicio, fim, valor_unitario) VALUES
-- COMERCIAL
(1, 0, 10, 2.50),
(1, 11, 20, 3.50),
(1, 21, 99999, 5.00),
-- INDUSTRIAL
(2, 0, 10, 1.00),
(2, 11, 20, 2.00),
(2, 21, 99999, 3.00),
-- PARTICULAR
(3, 0, 10, 1.20),
(3, 11, 20, 1.80),
(3, 21, 99999, 2.40),
-- PUBLICO
(4, 0, 10, 0.90),
(4, 11, 20, 1.30),
(4, 21, 99999, 1.70);
