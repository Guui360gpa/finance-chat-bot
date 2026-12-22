-- Usuários novos ganham as categorias padrão no primeiro acesso (ObterOuCriarUsuario).
-- Esta migration faz o mesmo por quem já usava o bot antes disso existir.
INSERT INTO categoria (usuario_id, nome)
SELECT u.id, padrao.nome
FROM usuario u
CROSS JOIN (VALUES ('Alimentação'), ('Transporte'), ('Moradia'), ('Saúde'),
                   ('Lazer'), ('Salário'), ('Outros')) AS padrao (nome)
ON CONFLICT (usuario_id, nome) DO NOTHING;
