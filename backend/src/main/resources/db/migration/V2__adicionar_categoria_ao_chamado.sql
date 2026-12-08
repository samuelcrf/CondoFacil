

-- Chamados que já existissem (se houver) ficam como "OUTROS".
ALTER TABLE chamado
    ADD COLUMN categoria VARCHAR(30) NOT NULL DEFAULT 'OUTROS';

-- O banco só aceita as categorias conhecidas pelo sistema (mesma lista do enum Java CategoriaDoChamado).
ALTER TABLE chamado
    ADD CONSTRAINT ck_chamado_categoria
    CHECK (categoria IN ('HIDRAULICA', 'ELETRICA', 'ELEVADOR', 'ESTRUTURA', 'LIMPEZA', 'SEGURANCA', 'OUTROS'));

-- A partir de agora a categoria precisa ser informada em todo novo chamado (sem valor padrão).
ALTER TABLE chamado
    ALTER COLUMN categoria DROP DEFAULT;