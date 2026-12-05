# Raízes do Nordeste – API

Back-end (Spring Boot 3.5, Java 17, Maven) da rede de restaurantes **Raízes do Nordeste**. Projeto acadêmico.

## Requisitos
- Java 17+ (testado com JDK 25, `release 17`) e Maven 3.9+
- PostgreSQL 16 (ou Docker + Docker Compose)

## Configuração
```powershell
copy .env.example .env      # ajuste os valores; variáveis: DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET
docker compose up -d db     # sobe o PostgreSQL (banco "raizes")
```
A aplicação lê variáveis de ambiente (padrões em `application.yml`). Exporte-as no terminal, p.ex. `$env:JWT_SECRET="..."`, ou use as configurações padrão (localhost, postgres/postgres).

## Executar
```powershell
mvn spring-boot:run          # Flyway cria o schema (V1) e o seed (V2)
mvn test                     # 31 testes, H2 em modo PostgreSQL
docker compose up --build     # banco + aplicação
```
- API: `http://localhost:8080/api/v1`
- **Swagger UI: `http://localhost:8080/api/v1/swagger-ui.html`** (OpenAPI em `/api/v1/v3/api-docs`)
- Health: `/api/v1/actuator/health`

## Usuários de seed (senha `Senha@123`)
| E-mail | Perfil |
|---|---|
| admin@raizes.com | ADMIN |
| gerente@raizes.com | GERENTE |
| atendente@raizes.com | ATENDENTE |
| cozinha@raizes.com | COZINHA |
| cliente@raizes.com | CLIENTE |

O seed (V2) roda sempre via Flyway (inclusive nos testes). Em produção, remova/ajuste a migração V2.

## Endpoints (prefixo `/api/v1`)
| Método | Rota | Acesso |
|---|---|---|
| POST | /auth/login | público |
| POST | /usuarios | público (cria CLIENTE) |
| GET | /usuarios/me | autenticado |
| PATCH | /usuarios/{id}/perfil | ADMIN |
| DELETE | /usuarios/me | autenticado (anonimização LGPD, 204) |
| GET | /unidades, /unidades/{id}/cardapio?categoria= | público |
| POST | /unidades | ADMIN |
| GET | /produtos?page=&limit=&categoria=, /produtos/{id} | autenticado |
| POST/PUT | /produtos, /produtos/{id} | GERENTE, ADMIN |
| PATCH | /produtos/{id}/ativo | GERENTE, ADMIN |
| GET | /estoque?unidadeId=&produtoId=, /estoque/movimentos | GERENTE, ADMIN |
| POST | /estoque/movimentos | GERENTE, ADMIN |
| POST | /pedidos (header opcional `Idempotency-Key`) | CLIENTE, ATENDENTE |
| GET | /pedidos?canalPedido=&status=&de=&ate=&page=&limit= | CLIENTE (só os seus); equipe (todos) |
| GET | /pedidos/{id} | dono ou equipe |
| PATCH | /pedidos/{id}/status | COZINHA (EM_PREPARO→PRONTO), ATENDENTE (PRONTO→ENTREGUE), GERENTE/ADMIN |
| POST | /pedidos/{id}/cancelamento | ATENDENTE, GERENTE, ADMIN; CLIENTE dono antes de EM_PREPARO |
| GET | /pedidos/{id}/historico | ATENDENTE, GERENTE, ADMIN |
| GET | /pedidos/{id}/pagamento | dono ou equipe |
| POST | /pagamentos | nova tentativa de pagamento (AGUARDANDO_PAGAMENTO), 201 |

Paginação: `page` começa em 0, `limit` 1–100; resposta `{content,page,limit,totalElements,totalPages}`.
O `canalPedido` (APP, TOTEM, BALCAO, PICKUP, WEB) é obrigatório e imutável.

### Pedido e pagamento (Fluxo A)
Numa única transação: valida unidade/produtos (404), calcula valores pelo preço do banco (valores do cliente são ignorados), baixa estoque com lock pessimista (409 `ESTOQUE_INSUFICIENTE`), grava CRIADO → AGUARDANDO_PAGAMENTO e chama o gateway mock. Parâmetro de teste `simularPagamento`: APROVADO | RECUSADO | PENDENTE | ERRO.

| Resultado | Pedido | HTTP |
|---|---|---|
| APROVADO | EM_PREPARO | 201 |
| RECUSADO | CANCELADO (motivo "Pagamento recusado", estoque estornado) | 201 (corpo mostra o status) |
| PENDENTE / ERRO | AGUARDANDO_PAGAMENTO | 202 |
| Mesma `Idempotency-Key` | pedido original, sem nova baixa | 200 |

## Padrão de erro
```json
{ "error": "VALIDACAO", "message": "...", "details": [{"field": "canalPedido", "issue": "..."}],
  "timestamp": "...", "path": "/pedidos", "requestId": "..." }
```
Códigos: VALIDACAO (400), NAO_AUTENTICADO (401), ACESSO_NEGADO (403), RECURSO_NAO_ENCONTRADO (404), ESTOQUE_INSUFICIENTE / TRANSICAO_INVALIDA / EMAIL_JA_CADASTRADO / CONFLITO (409), ERRO_INTERNO (500). O `requestId` vem do header `X-Request-Id` (ou é gerado) e volta no header da resposta.

## Estrutura de pacotes (`br.com.raizesdonordeste`)
- `api`: controllers, dto, exception (handler), security (filtros, config)
- `application`: serviços
- `domain`: entidades, enums, exceções, interface `PagamentoGateway`
- `infrastructure`: repositórios JPA, gateway de pagamento mock, JWT

## Testes e Postman
`mvn test` cobre T01–T15, idempotência e transição inválida (ids nos `@DisplayName`).
Importe `postman/raizes-do-nordeste.postman_collection.json` e `postman/local.postman_environment.json` e execute no Collection Runner (pastas Auth, Produtos, Estoque, Pedidos, Pagamento, Erros).

## Implementado x planejado
- **Implementado:** autenticação JWT, usuários (LGPD), unidades/cardápio, produtos, estoque com movimentos, pedidos com pagamento mock (Fluxo A), status, cancelamento, histórico, auditoria.
- **Planejado (tabelas criadas, sem endpoints):** campanhas, fidelidade/pontos (descontos = 0 hoje), cache.
- Equipe vê pedidos de todas as unidades (sem escopo por unidade).

## Publicação no GitHub

Antes de publicar, mantenha os arquivos locais e credenciais fora do controle de versão:

```powershell
git status
git add .
git commit -m "feat: atualizar projeto"
git push -u origin master
```

Não envie `.env`, arquivos dentro de `target/`, configurações pessoais de IDE ou backups de banco. Use `.env.example` como modelo de configuração.

## PostgreSQL e pgAdmin

O banco principal pode ser iniciado com:

```powershell
docker compose up -d db
```

Para executar o pgAdmin em um container separado:

```powershell
docker run --name raizes-pgadmin -e PGADMIN_DEFAULT_EMAIL=admin@raizes.com -e PGADMIN_DEFAULT_PASSWORD=admin -p 5050:80 --network raizes-do-nordeste-api_default -d dpage/pgadmin4
```

Acesse `http://localhost:5050` e cadastre o servidor com host `db`, porta `5432`, banco `raizes`, usuário `postgres` e a senha configurada localmente.

## Declaração de uso de IA
> Este projeto utilizou a ferramenta de IA GitHub Copilot para auxiliar na geração de código, especialmente em trechos repetitivos ou baseados em padrões conhecidos. O autor revisou e validou todo o código gerado, garantindo que estivesse de acordo com os requisitos do projeto e funcionando corretamente.