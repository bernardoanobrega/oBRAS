-- Medições do cronograma (UC08 e UC09 | RF-25 a RF-29): quantidades de serviço aferidas por fase,
-- validadas (aprovadas ou rejeitadas) pelo Gestor da Obra.

CREATE TABLE medicao (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fase_id               BIGINT NOT NULL REFERENCES fase(id) ON DELETE CASCADE,
    descricao_servico     VARCHAR(200) NOT NULL,
    unidade               VARCHAR(20) NOT NULL,
    quantidade_executada  NUMERIC(15,3) NOT NULL
        CONSTRAINT ck_medicao_quantidade CHECK (quantidade_executada > 0),
    data_afericao         DATE NOT NULL,
    observacao            VARCHAR(500),
    aferidor_id           BIGINT NOT NULL REFERENCES usuario(id),
    status                VARCHAR(25) NOT NULL
        CONSTRAINT ck_medicao_status CHECK (status IN ('AGUARDANDO_VALIDACAO','APROVADA','REJEITADA')),
    avaliador_id          BIGINT REFERENCES usuario(id),
    data_avaliacao        DATE,
    motivo_rejeicao       VARCHAR(500),
    CONSTRAINT ck_medicao_avaliacao CHECK (
        (status = 'AGUARDANDO_VALIDACAO' AND avaliador_id IS NULL AND data_avaliacao IS NULL)
        OR (status <> 'AGUARDANDO_VALIDACAO' AND avaliador_id IS NOT NULL AND data_avaliacao IS NOT NULL)),
    CONSTRAINT ck_medicao_motivo_rejeicao CHECK (status <> 'REJEITADA' OR motivo_rejeicao IS NOT NULL)
);
CREATE INDEX ix_medicao_fase      ON medicao(fase_id, data_afericao);
CREATE INDEX ix_medicao_aferidor  ON medicao(aferidor_id);
CREATE INDEX ix_medicao_avaliador ON medicao(avaliador_id);
CREATE INDEX ix_medicao_status    ON medicao(status);
