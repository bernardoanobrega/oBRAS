-- V10: lock otimista na edição do diário e da ocorrência (ADR-23).
-- Cada UPDATE pelo Hibernate soma 1 em versao e só vale se a versão lida ainda for a atual.
-- Linhas já existentes começam na versão 0.
ALTER TABLE registro_diario ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;
ALTER TABLE ocorrencia      ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;
