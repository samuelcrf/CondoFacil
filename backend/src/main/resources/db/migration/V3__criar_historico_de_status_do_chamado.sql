
CREATE TABLE historico_de_status_do_chamado (
    id               BIGSERIAL    PRIMARY KEY,
    chamado_id       BIGINT       NOT NULL REFERENCES chamado (id),
    status_anterior  VARCHAR(30)  NOT NULL,
    status_novo      VARCHAR(30)  NOT NULL,
    alterado_por_id  BIGINT       NOT NULL REFERENCES usuario (id),
    alterado_em      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    -- O banco só aceita os status conhecidos pelo sistema (mesma lista do enum Java StatusDoChamado).
    CONSTRAINT ck_historico_status_anterior
        CHECK (status_anterior IN ('ABERTO', 'EM_ANDAMENTO', 'CONCLUIDO', 'CANCELADO')),
    CONSTRAINT ck_historico_status_novo
        CHECK (status_novo IN ('ABERTO', 'EM_ANDAMENTO', 'CONCLUIDO', 'CANCELADO'))
);


CREATE INDEX idx_historico_status_chamado ON historico_de_status_do_chamado (chamado_id);