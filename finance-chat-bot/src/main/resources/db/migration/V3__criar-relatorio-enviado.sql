-- Evita mandar duas vezes o relatório do mesmo mês. A chave primária garante uma marca por usuário e mês.
CREATE TABLE relatorio_enviado (
    usuario_id     BIGINT      NOT NULL REFERENCES usuario(id),
    mes_referencia DATE        NOT NULL,                    -- sempre o dia 1 do mês do relatório
    enviado_em     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (usuario_id, mes_referencia)
);
