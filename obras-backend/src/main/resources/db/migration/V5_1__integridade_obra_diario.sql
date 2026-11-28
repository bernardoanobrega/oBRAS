-- ADR-15 (Proposto): aprovação do Thierry pendente.

ALTER TABLE registro_diario_equipe
    DROP CONSTRAINT fk_reg_diario_equipe_alocacao;

ALTER TABLE registro_diario_equipe
    ADD CONSTRAINT fk_reg_diario_equipe_alocacao
        FOREIGN KEY (alocacao_obra_id) REFERENCES alocacao_obra(id)
        DEFERRABLE INITIALLY DEFERRED;

ALTER TABLE ocorrencia
    DROP CONSTRAINT fk_ocorrencia_registro_diario;

ALTER TABLE ocorrencia
    ADD CONSTRAINT fk_ocorrencia_registro_diario
        FOREIGN KEY (registro_diario_id) REFERENCES registro_diario(id)
        ON DELETE CASCADE;

ALTER TABLE ocorrencia
    DROP CONSTRAINT fk_ocorrencia_alocacao;

ALTER TABLE ocorrencia
    ADD CONSTRAINT fk_ocorrencia_alocacao
        FOREIGN KEY (alocacao_obra_id) REFERENCES alocacao_obra(id)
        DEFERRABLE INITIALLY DEFERRED;

ALTER TABLE registro_fotografico
    DROP CONSTRAINT fk_reg_fotografico_ocorrencia;

ALTER TABLE registro_fotografico
    ADD CONSTRAINT fk_reg_fotografico_ocorrencia
        FOREIGN KEY (ocorrencia_id) REFERENCES ocorrencia(id)
        ON DELETE CASCADE;

CREATE FUNCTION validar_alocacao_mesma_obra_diario() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_obra_diario   BIGINT;
    v_obra_alocacao BIGINT;
BEGIN
    SELECT d.obra_id, a.obra_id
      INTO v_obra_diario, v_obra_alocacao
      FROM registro_diario d, alocacao_obra a
     WHERE d.id = NEW.registro_diario_id
       AND a.id = NEW.alocacao_obra_id;

    IF v_obra_diario IS NOT NULL
       AND v_obra_alocacao IS NOT NULL
       AND v_obra_diario <> v_obra_alocacao THEN
        RAISE EXCEPTION USING
            ERRCODE = 'check_violation',
            CONSTRAINT = 'ck_alocacao_mesma_obra_diario',
            MESSAGE = 'ck_alocacao_mesma_obra_diario: alocação de obra diferente do diário';
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_validar_alocacao_mesma_obra_diario_equipe
BEFORE INSERT OR UPDATE ON registro_diario_equipe
FOR EACH ROW
EXECUTE FUNCTION validar_alocacao_mesma_obra_diario();

CREATE TRIGGER trg_validar_alocacao_mesma_obra_ocorrencia
BEFORE INSERT OR UPDATE ON ocorrencia
FOR EACH ROW
EXECUTE FUNCTION validar_alocacao_mesma_obra_diario();
