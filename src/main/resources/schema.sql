-- Schema de referência (PostgreSQL)
-- A aplicação também pode gerar este schema automaticamente via JPA (ddl-auto=update).

CREATE TABLE IF NOT EXISTS tabelas_tarifarias (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(255) NOT NULL,
    vigencia_inicio TIMESTAMP,
    vigencia_fim    TIMESTAMP,
    ativa           BOOLEAN NOT NULL DEFAULT TRUE,
    criada_em       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS categorias_tarifa (
    id                  BIGSERIAL PRIMARY KEY,
    tabela_tarifaria_id BIGINT NOT NULL REFERENCES tabelas_tarifarias(id) ON DELETE CASCADE,
    categoria           VARCHAR(30) NOT NULL,
    CONSTRAINT uk_tabela_categoria UNIQUE (tabela_tarifaria_id, categoria),
    CONSTRAINT ck_categoria_valida CHECK (categoria IN ('COMERCIAL', 'INDUSTRIAL', 'PARTICULAR', 'PUBLICO'))
);

CREATE TABLE IF NOT EXISTS faixas_consumo (
    id                 BIGSERIAL PRIMARY KEY,
    categoria_tarifa_id BIGINT NOT NULL REFERENCES categorias_tarifa(id) ON DELETE CASCADE,
    inicio             INTEGER NOT NULL,
    fim                INTEGER NOT NULL,
    valor_unitario     NUMERIC(12,2) NOT NULL,
    CONSTRAINT ck_faixa_intervalo CHECK (inicio >= 0 AND fim >= 0 AND inicio < fim),
    CONSTRAINT ck_valor_unitario CHECK (valor_unitario >= 0)
);

CREATE INDEX IF NOT EXISTS idx_categorias_tarifa_tabela ON categorias_tarifa(tabela_tarifaria_id);
CREATE INDEX IF NOT EXISTS idx_faixas_categoria ON faixas_consumo(categoria_tarifa_id);
CREATE INDEX IF NOT EXISTS idx_tabelas_ativas_criada_em ON tabelas_tarifarias(ativa, criada_em DESC);
