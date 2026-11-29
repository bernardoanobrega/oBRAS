-- Módulo Cronograma (UC06 a UC09). Mesmo esquema de mapeamento-objeto-relacional.sql.

CREATE TABLE cronograma (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    obra_id                  BIGINT NOT NULL REFERENCES obra(id),
    data_ultima_atualizacao  DATE NOT NULL,
    status                   VARCHAR(15) NOT NULL
        CONSTRAINT ck_cronograma_status CHECK (status IN
            ('VAZIO','PLANEJADO','EM_ANDAMENTO','CONCLUIDO','CANCELADO')),
    CONSTRAINT uk_cronograma_obra UNIQUE (obra_id)                   -- 1:1 com Obra
);

CREATE TABLE fase (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cronograma_id    BIGINT NOT NULL REFERENCES cronograma(id) ON DELETE CASCADE,
    nome             VARCHAR(150) NOT NULL,
    descricao        VARCHAR(1000),
    ordem            INTEGER NOT NULL CHECK (ordem > 0),
    inicio_previsto  DATE NOT NULL,
    fim_previsto     DATE NOT NULL,
    inicio_real      DATE,
    fim_real         DATE,
    status           VARCHAR(15) NOT NULL
        CONSTRAINT ck_fase_status CHECK (status IN
            ('NAO_INICIADA','EM_ANDAMENTO','CONCLUIDA','CANCELADA')),
    CONSTRAINT ck_fase_previsto CHECK (fim_previsto >= inicio_previsto),
    CONSTRAINT ck_fase_real     CHECK (fim_real IS NULL OR inicio_real IS NULL OR fim_real >= inicio_real)
);
CREATE INDEX ix_fase_cronograma ON fase(cronograma_id, ordem);

CREATE TABLE avanco_fisico (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fase_id               BIGINT NOT NULL REFERENCES fase(id) ON DELETE CASCADE,
    usuario_id            BIGINT NOT NULL REFERENCES usuario(id),
    data_registro         DATE NOT NULL,
    percentual_acumulado  DOUBLE PRECISION NOT NULL
        CONSTRAINT ck_avanco_percentual CHECK (percentual_acumulado BETWEEN 0 AND 100),
    observacao            VARCHAR(1000)
);
CREATE INDEX ix_avanco_fase    ON avanco_fisico(fase_id, data_registro);
CREATE INDEX ix_avanco_usuario ON avanco_fisico(usuario_id);
