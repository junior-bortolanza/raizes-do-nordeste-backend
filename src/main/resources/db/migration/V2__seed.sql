-- Dados iniciais (desenvolvimento/testes). Senha de todos os usuários: Senha@123
INSERT INTO unidade (nome, cidade, uf, ativa) VALUES ('Raízes Recife - Boa Viagem', 'Recife', 'PE', TRUE);
INSERT INTO unidade (nome, cidade, uf, ativa) VALUES ('Raízes Fortaleza - Meireles', 'Fortaleza', 'CE', TRUE);

INSERT INTO categoria (nome) VALUES ('Pratos Principais');
INSERT INTO categoria (nome) VALUES ('Lanches');
INSERT INTO categoria (nome) VALUES ('Bebidas');
INSERT INTO categoria (nome) VALUES ('Sobremesas');

INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Pratos Principais'), 'Baião de Dois', 'Arroz, feijão-de-corda, queijo coalho e manteiga de garrafa', 32.90, TRUE);
INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Pratos Principais'), 'Carne de Sol com Macaxeira', 'Carne de sol acebolada com macaxeira cozida', 45.00, TRUE);
INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Lanches'), 'Tapioca de Queijo Coalho', 'Tapioca recheada com queijo coalho', 14.50, TRUE);
INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Lanches'), 'Cuscuz com Ovo', 'Cuscuz nordestino com ovo e manteiga', 16.00, TRUE);
INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Bebidas'), 'Suco de Caju', 'Suco natural de caju 400 ml', 9.00, TRUE);
INSERT INTO produto (categoria_id, nome, descricao, preco, ativo)
VALUES ((SELECT id FROM categoria WHERE nome = 'Sobremesas'), 'Bolo de Rolo', 'Fatia de bolo de rolo pernambucano', 12.00, TRUE);

INSERT INTO estoque (unidade_id, produto_id, saldo, versao, atualizado_em)
SELECT u.id, p.id, 50, 0, CURRENT_TIMESTAMP FROM unidade u CROSS JOIN produto p;

INSERT INTO usuario (id, nome, email, telefone, unidade_id, senha_hash, perfil, ativo, criado_em) VALUES
('00000000-0000-0000-0000-000000000001', 'Administrador', 'admin@raizes.com', NULL, NULL, '$2a$10$PsZL/v8zmWHOmlShtdXZiOiOXhHIB2NusZxtf71x/1uhQe1qwbrK6', 'ADMIN', TRUE, CURRENT_TIMESTAMP),
('00000000-0000-0000-0000-000000000002', 'Gerente Recife', 'gerente@raizes.com', NULL, (SELECT MIN(id) FROM unidade), '$2a$10$PsZL/v8zmWHOmlShtdXZiOiOXhHIB2NusZxtf71x/1uhQe1qwbrK6', 'GERENTE', TRUE, CURRENT_TIMESTAMP),
('00000000-0000-0000-0000-000000000003', 'Atendente Recife', 'atendente@raizes.com', NULL, (SELECT MIN(id) FROM unidade), '$2a$10$PsZL/v8zmWHOmlShtdXZiOiOXhHIB2NusZxtf71x/1uhQe1qwbrK6', 'ATENDENTE', TRUE, CURRENT_TIMESTAMP),
('00000000-0000-0000-0000-000000000004', 'Cozinha Recife', 'cozinha@raizes.com', NULL, (SELECT MIN(id) FROM unidade), '$2a$10$PsZL/v8zmWHOmlShtdXZiOiOXhHIB2NusZxtf71x/1uhQe1qwbrK6', 'COZINHA', TRUE, CURRENT_TIMESTAMP),
('00000000-0000-0000-0000-000000000005', 'Cliente Exemplo', 'cliente@raizes.com', '81999990000', NULL, '$2a$10$PsZL/v8zmWHOmlShtdXZiOiOXhHIB2NusZxtf71x/1uhQe1qwbrK6', 'CLIENTE', TRUE, CURRENT_TIMESTAMP);
