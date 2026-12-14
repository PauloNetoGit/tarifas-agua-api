# Tarifas de Água - API REST

API REST para gerenciar tabelas tarifárias de água e calcular o valor a pagar com base em categorias de consumidores e faixas progressivas de consumo.

## Stack
- **Java 17**
- **Spring Boot 3.2.5** (Web, Data JPA, Validation)
- **PostgreSQL**
- **Maven**

## Funcionalidades
- Criar tabela tarifária completa (com todas as categorias e faixas)
- Listar tabelas tarifárias (todas ou filtradas por categoria)
- Consultar tabela por ID
- Excluir (inativar) tabela tarifária — tabelas inativas não podem ser usadas em cálculos
- Calcular valor a pagar por categoria/consumo com detalhamento por faixa
- Validações de consistência: sem sobreposição, sem lacunas, início < fim, primeira faixa iniciando em 0, cobertura suficiente para o consumo

## Regras de negócio implementadas
- **Categorias suportadas**: `COMERCIAL`, `INDUSTRIAL`, `PARTICULAR`, `PUBLICO` (todas obrigatórias ao criar uma tabela).
- **Parametrização total**: faixas e valores ficam no banco; alterações refletem automaticamente nos cálculos (sem mudança de código).
- **Cálculo progressivo por faixas**: cada faixa cobra apenas os m³ que caem dentro do seu intervalo.
- **Exclusão segura**: exclusão é lógica (`ativa=false`), impedindo uso futuro em cálculos e preservando histórico.
- **Validação das faixas** (por categoria):
  - `inicio < fim`
  - primeira faixa começa em `0`
  - sem sobreposição
  - sem lacunas (cobertura contínua)
  - consumo deve estar dentro da cobertura configurada

## Modelo de dados (relacional)
- `tabelas_tarifarias` (1) — tabela tarifária (nome, vigência, ativa, criada_em)
- `categorias_tarifa` (N) — vínculo tabela x categoria (unique por tabela+categoria)
- `faixas_consumo` (N) — faixas da categoria (inicio, fim, valor_unitario)

Script SQL de referência: `src/main/resources/schema.sql` (o projeto também pode gerar/atualizar o schema via JPA com `ddl-auto=update`).

## Pré-requisitos
- Java 17+
- Maven 3.9+ (ou use sua IDE com suporte Maven)
- PostgreSQL 13+ (ou compatível)

## Configuração do banco de dados
1. Crie o banco:
   ```sql
   CREATE DATABASE tarifas_agua;
   ```
2. Ajuste as credenciais (opcional) via variáveis de ambiente ou edite `src/main/resources/application.properties`:

   | Propriedade | Variável de ambiente | Padrão |
   |---|---|---|
   | `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/tarifas_agua` |
   | `spring.datasource.username` | `DB_USERNAME` | `postgres` |
   | `spring.datasource.password` | `DB_PASSWORD` | `postgres` |
   | `server.port` | `SERVER_PORT` | `8080` |

> Por padrão o JPA está com `spring.jpa.hibernate.ddl-auto=update`, o que cria/atualiza as tabelas automaticamente no startup.

## Como executar
```bash
# na raiz do projeto
mvn spring-boot:run
```

Ou gerar o JAR:
```bash
mvn clean package
java -jar target/tarifas-agua-api-0.0.1-SNAPSHOT.jar
```

A API sobe em `http://localhost:8080`.

## Endpoints

### 1) Criar tabela tarifária
`POST /api/tabelas-tarifarias`

**Request body (exemplo):**
```json
{
  "nome": "Tabela Padrão 2026",
  "vigenciaInicio": "2026-01-01T00:00:00",
  "vigenciaFim": null,
  "categorias": [
    {
      "categoria": "COMERCIAL",
      "faixas": [
        { "inicio": 0, "fim": 10, "valorUnitario": 2.50 },
        { "inicio": 11, "fim": 20, "valorUnitario": 3.50 },
        { "inicio": 21, "fim": 99999, "valorUnitario": 5.00 }
      ]
    },
    {
      "categoria": "INDUSTRIAL",
      "faixas": [
        { "inicio": 0, "fim": 10, "valorUnitario": 1.00 },
        { "inicio": 11, "fim": 20, "valorUnitario": 2.00 },
        { "inicio": 21, "fim": 99999, "valorUnitario": 3.00 }
      ]
    },
    {
      "categoria": "PARTICULAR",
      "faixas": [
        { "inicio": 0, "fim": 10, "valorUnitario": 1.20 },
        { "inicio": 11, "fim": 20, "valorUnitario": 1.80 },
        { "inicio": 21, "fim": 99999, "valorUnitario": 2.40 }
      ]
    },
    {
      "categoria": "PUBLICO",
      "faixas": [
        { "inicio": 0, "fim": 10, "valorUnitario": 0.90 },
        { "inicio": 11, "fim": 20, "valorUnitario": 1.30 },
        { "inicio": 21, "fim": 99999, "valorUnitario": 1.70 }
      ]
    }
  ]
}
```

**Response (201 Created):** retorna a tabela criada com IDs gerados (tabela, categorias e faixas).

### 2) Listar tabelas tarifárias
`GET /api/tabelas-tarifarias`

Retorna todas as tabelas cadastradas.

**Filtro por categoria (tarifas/faixas por categoria):**
`GET /api/tabelas-tarifarias?categoria=INDUSTRIAL`

Retorna as tabelas ativas contendo apenas a categoria informada e suas faixas.

### 3) Buscar tabela por ID
`GET /api/tabelas-tarifarias/{id}`

### 4) Excluir tabela tarifária
`DELETE /api/tabelas-tarifarias/{id}`

- Retorna `204 No Content` em caso de sucesso.
- A exclusão é lógica (marca como inativa). Tabelas inativas **não podem** ser usadas em cálculos.

### 5) Calcular valor a pagar
`POST /api/calculos`

**Request body:**
```json
{
  "categoria": "INDUSTRIAL",
  "consumo": 18
}
```

Campo opcional:
- `tabelaTarifariaId` (number): calcula usando uma tabela específica. Se omitido, usa a tabela ativa mais recente.

**Response (200 OK):**
```json
{
  "tabelaTarifariaId": 1,
  "tabelaTarifariaNome": "Tabela Padrão 2026",
  "categoria": "INDUSTRIAL",
  "consumoTotal": 18,
  "valorTotal": 26.00,
  "detalhamento": [
    {
      "faixa": { "inicio": 0, "fim": 10 },
      "m3Cobrados": 10,
      "valorUnitario": 1.00,
      "subtotal": 10.00
    },
    {
      "faixa": { "inicio": 11, "fim": 20 },
      "m3Cobrados": 8,
      "valorUnitario": 2.00,
      "subtotal": 16.00
    }
  ]
}
```

## Exemplos com curl

### Criar tabela
```bash
curl.exe -X POST http://localhost:8080/api/tabelas-tarifarias ` -H "Content-Type: application/json" ` -d "{\"nome\":\"Teste\",\"categorias\":[{\"categoria\":\"COMERCIAL\",\"faixas\":[{\"inicio\":0,\"fim\":10,\"valorUnitario\":2.00},{\"inicio\":11,\"fim\":99999,\"valorUnitario\":4.00}]},{\"categoria\":\"INDUSTRIAL\",\"faixas\":[{\"inicio\":0,\"fim\":5,\"valorUnitario\":1.00},{\"inicio\":6,\"fim\":99999,\"valorUnitario\":2.50}]},{\"categoria\":\"PARTICULAR\",\"faixas\":[{\"inicio\":0,\"fim\":15,\"valorUnitario\":1.50},{\"inicio\":16,\"fim\":99999,\"valorUnitario\":3.00}]},{\"categoria\":\"PUBLICO\",\"faixas\":[{\"inicio\":0,\"fim\":20,\"valorUnitario\":1.00},{\"inicio\":21,\"fim\":99999,\"valorUnitario\":2.00}]}]}"
```

### Listar todas
```bash
curl http://localhost:8080/api/tabelas-tarifarias
```

### Listar por categoria
```bash
curl "http://localhost:8080/api/tabelas-tarifarias?categoria=INDUSTRIAL"
```

### Calcular
```bash
curl -X POST http://localhost:8080/api/calculos \
  -H "Content-Type: application/json" \
  -d '{"categoria":"INDUSTRIAL","consumo":18}'
```

### Excluir
```bash
curl -X DELETE http://localhost:8080/api/tabelas-tarifarias/1
```

## Exemplo de erro (validação)
Quando as faixas são inválidas (sobreposição, lacuna, não inicia em 0, etc.), a API retorna `400 Bad Request` com detalhes:
```json
{
  "timestamp": "2026-01-01T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "A primeira faixa da categoria INDUSTRIAL deve iniciar em 0",
  "path": "/api/tabelas-tarifarias"
}
```

## Observações de design
- A convenção de cálculo segue o exemplo do enunciado: a faixa `0-10` corresponde aos primeiros 10 m³ e a faixa `11-20` aos m³ seguintes (contiguidade por `inicio = fimAnterior + 1`).
- Para suportar "qualquer consumo informado", recomenda-se definir a última faixa com um `fim` suficientemente alto (ex.: `99999`).
- O cálculo usa a **tabela ativa mais recente** por padrão, garantindo que ajustes de tarifas no banco passem a valer imediatamente para novos cálculos.

## Estrutura do projeto
```
src/main/java/com/example/tarifas/
  controller/    # Endpoints REST
  service/       # Regras de negócio, validação e cálculo
  repository/    # Acesso a dados (Spring Data JPA)
  model/         # Entidades JPA
  dto/           # Contratos de entrada/saída da API
  exception/     # Erros de negócio e handler global
src/main/resources/
  application.properties
  schema.sql
```
