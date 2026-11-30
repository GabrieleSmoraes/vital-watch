ALTER TABLE alertas
    ADD COLUMN aviso_familia      VARCHAR(1000),
    ADD COLUMN familia_avisada_em TIMESTAMP;
