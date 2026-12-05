# Raízes do Nordeste — API Back-End

> Projeto Multidisciplinar · Trilha Back-End · UNINTER
> **Aluno:** Gelson Bortolanza Junior · **RU:** 3555670

> **Repositório:** <https://github.com/junior-bortolanza/raizes-do-nordeste-backend>

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)
![Testes](https://img.shields.io/badge/testes-31%20passando-success)

## Sumário

1. [Resumo](#1-resumo)
2. [Escopo e status](#2-escopo-e-status)
3. [Arquitetura](#3-arquitetura)
4. [Tecnologias](#4-tecnologias)
5. [Pré-requisitos](#5-pré-requisitos)
6. [Instalação e execução](#6-instalação-e-execução)
7. [Documentação da API](#7-documentação-da-api)
8. [Endpoints](#8-endpoints)
9. [Fluxo principal: pedido e pagamento](#9-fluxo-principal-pedido-e-pagamento)
10. [Padrão de erros](#10-padrão-de-erros)
11. [Segurança, LGPD e auditoria](#11-segurança-lgpd-e-auditoria)
12. [Testes](#12-testes)
13. [Estrutura do repositório](#13-estrutura-do-repositório)
14. [Publicação no GitHub](#14-publicação-no-github)
15. [Declaração de uso de IA](#15-declaração-de-uso-de-ia)

---

## 1. Resumo

API REST que atende a rede de lanchonetes **Raízes do Nordeste** nos canais
`APP`, `TOTEM`, `BALCAO`, `PICKUP` e `WEB`. O sistema trata cadastro e autenticação,
cardápio, pedidos, controle de estoque e pagamento por um serviço externo simulado
(*mock*), com foco em regras de negócio, persistência, segurança e conformidade com a LGPD.
Não há interface gráfica; todo o acesso é feito pela API.

## 2. Escopo e status

| Módulo | Status |
|---|---|
| Autenticação JWT e perfis (RBAC) | Implementado |
| Usuários e direitos LGPD (anonimização) | Implementado |
| Unidades e cardápio | Implementado |
| Produtos | Implementado |
| Estoque e movimentações | Implementado |
| Pedidos, status, cancelamento e histórico | Implementado |
| Pagamento mock (idempotência, status APROVADO/RECUSADO/PENDENTE/ERRO) | Implementado |
| Auditoria | Implementado |
| Campanhas e fidelidade | Planejado (tabelas criadas, sem endpoints; desconto = 0) |
| Cache de cardápio | Planejado |
| `refresh token` e `logout` | Planejado (JWT sem estado) |

Observação: a equipe enxerga pedidos de todas as unidades (sem escopo por unidade).

## 3. Arquitetura

Arquitetura em camadas, com separação de responsabilidades
(pacote base `br.com.raizesdonordeste`):

| Camada | Responsabilidade |
|---|---|
| `api` | Controllers, DTOs, tratamento global de exceções e segurança (filtros e configuração) |
| `application` | Serviços com as regras de negócio e transações |
| `domain` | Entidades, enums, exceções de domínio e a interface `PagamentoGateway` |
| `infrastructure` | Repositórios JPA, gateway de pagamento mock e JWT |

O gateway de pagamento é uma interface do domínio, o que permite trocar o mock por um
provedor real sem alterar as regras de negócio. O esquema do banco é versionado com Flyway
(`V1` esquema, `V2` dados iniciais).

## 4. Tecnologias

- Java 17 (testado com JDK 25 usando `release 17`)
- Spring Boot 3.5 (Web, Data JPA, Security, Validation)
- PostgreSQL 16 e Flyway
- JWT para autenticação
- OpenAPI / Swagger UI
- JUnit 5, Spring Test e H2 (modo PostgreSQL) para testes
- Maven, Docker e Docker Compose

## 5. Pré-requisitos

- JDK 17 ou superior
- Maven 3.9 ou superior
- Docker e Docker Compose (ou uma instância local do PostgreSQL 16)

## 6. Instalação e execução

### 6.1 Configuração

```powershell
git clone https://github.com/junior-bortolanza/raizes-do-nordeste-backend.git
cd raizes-do-nordeste-backend
copy .env.example .env
```

| Variável | Descrição | Padrão (`.env.example`) |
|---|---|---|
| `DB_URL` | URL JDBC | `jdbc:postgresql://localhost:5432/raizes` |
| `DB_USER` | Usuário do banco | `postgres` |
| `DB_PASSWORD` | Senha do banco | `postgres` |
| `JWT_SECRET` | Segredo de assinatura (mín. 32 bytes) | **altere antes de usar** |

A aplicação lê as variáveis de ambiente do terminal; exporte-as, por exemplo
`$env:JWT_SECRET="..."`, ou use os padrões de `application.yml`.

### 6.2 Execução local

```powershell
docker compose up -d db      # PostgreSQL (banco "raizes")
mvn spring-boot:run          # Flyway cria o esquema e os dados iniciais
```

### 6.3 Execução completa com Docker

```powershell
docker compose up --build    # banco + aplicação
```

Endereços (prefixo `/api/v1`):

| Recurso | URL |
|---|---|
| API | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/api/v1/swagger-ui.html` |
| OpenAPI (JSON) | `http://localhost:8080/api/v1/v3/api-docs` |
| Health check | `http://localhost:8080/api/v1/actuator/health` |

### 6.4 Usuários iniciais (senha `Senha@123`)

| E-mail | Perfil |
|---|---|
| admin@raizes.com | ADMIN |
| gerente@raizes.com | GERENTE |
| atendente@raizes.com | ATENDENTE |
| cozinha@raizes.com | COZINHA |
| cliente@raizes.com | CLIENTE |

> O seed (migração `V2`) é executado sempre pelo Flyway. Em produção, remova ou ajuste essa migração.

## 7. Documentação da API

- **Swagger/OpenAPI:** disponível na URL acima, com exemplos de requisição, resposta e erros.
- **Postman:** importe `postman/raizes-do-nordeste.postman_collection.json` e
  `postman/local.postman_environment.json`; execute pelo *Collection Runner*
  (pastas Auth, Produtos, Estoque, Pedidos, Pagamento e Erros).

## 8. Endpoints

Prefixo `/api/v1`.

| Método | Rota | Acesso |
|---|---|---|
| POST | `/auth/login` | Público |
| POST | `/usuarios` | Público (cria CLIENTE) |
| GET | `/usuarios/me` | Autenticado |
| PATCH | `/usuarios/{id}/perfil` | ADMIN |
| DELETE | `/usuarios/me` | Autenticado (anonimização LGPD, 204) |
| GET | `/unidades`, `/unidades/{id}/cardapio?categoria=` | Público |
| POST | `/unidades` | ADMIN |
| GET | `/produtos?page=&limit=&categoria=`, `/produtos/{id}` | Autenticado |
| POST / PUT | `/produtos`, `/produtos/{id}` | GERENTE, ADMIN |
| PATCH | `/produtos/{id}/ativo` | GERENTE, ADMIN |
| GET | `/estoque?unidadeId=&produtoId=`, `/estoque/movimentos` | GERENTE, ADMIN |
| POST | `/estoque/movimentos` | GERENTE, ADMIN |
| POST | `/pedidos` (cabeçalho opcional `Idempotency-Key`) | CLIENTE, ATENDENTE |
| GET | `/pedidos?canalPedido=&status=&de=&ate=&page=&limit=` | CLIENTE (somente os seus); equipe (todos) |
| GET | `/pedidos/{id}` | Dono ou equipe |
| PATCH | `/pedidos/{id}/status` | COZINHA (EM_PREPARO→PRONTO), ATENDENTE (PRONTO→ENTREGUE), GERENTE/ADMIN |
| POST | `/pedidos/{id}/cancelamento` | ATENDENTE, GERENTE, ADMIN; CLIENTE dono antes de EM_PREPARO |
| GET | `/pedidos/{id}/historico` | ATENDENTE, GERENTE, ADMIN |
| GET | `/pedidos/{id}/pagamento` | Dono ou equipe |
| POST | `/pagamentos` | Nova tentativa de pagamento (pedido em AGUARDANDO_PAGAMENTO) |

**Convenções:** paginação com `page` iniciando em 0 e `limit` de 1 a 100; resposta
`{content, page, limit, totalElements, totalPages}`. O `canalPedido`
(`APP`, `TOTEM`, `BALCAO`, `PICKUP`, `WEB`) é obrigatório e imutável.

## 9. Fluxo principal: pedido e pagamento

Em uma única transação, o sistema valida unidade e produtos (404), calcula os valores
com o preço do banco (valores enviados pelo cliente são ignorados), baixa o estoque com
*lock* pessimista (409 `ESTOQUE_INSUFICIENTE`), registra o pedido (CRIADO →
AGUARDANDO_PAGAMENTO) e chama o gateway de pagamento mock.

Ciclo de status: `CRIADO → AGUARDANDO_PAGAMENTO → EM_PREPARO → PRONTO → ENTREGUE`,
com `CANCELADO` permitido antes de `PRONTO`.

O campo `simularPagamento` (`APROVADO`, `RECUSADO`, `PENDENTE`, `ERRO`) existe apenas para testes.

| Resultado do pagamento | Pedido | HTTP |
|---|---|---|
| APROVADO | EM_PREPARO | 201 |
| RECUSADO | CANCELADO (motivo "Pagamento recusado"; estoque estornado) | 201 (corpo mostra o status) |
| PENDENTE / ERRO | AGUARDANDO_PAGAMENTO | 202 |
| Mesma `Idempotency-Key` | Pedido original, sem nova baixa ou cobrança | 200 |

Exemplo de requisição:

```json
{
  "canalPedido": "APP",
  "itens": [{ "produtoId": 10, "quantidade": 2 }],
  "formaPagamento": "PIX"
}
```

## 10. Padrão de erros

```json
{
  "error": "VALIDACAO",
  "message": "...",
  "details": [{ "field": "canalPedido", "issue": "..." }],
  "timestamp": "...",
  "path": "/pedidos",
  "requestId": "..."
}
```

| Código | HTTP |
|---|---|
| `VALIDACAO` | 400 |
| `NAO_AUTENTICADO` | 401 |
| `ACESSO_NEGADO` | 403 |
| `RECURSO_NAO_ENCONTRADO` | 404 |
| `ESTOQUE_INSUFICIENTE`, `TRANSICAO_INVALIDA`, `EMAIL_JA_CADASTRADO`, `CONFLITO` | 409 |
| `ERRO_INTERNO` | 500 |

O `requestId` vem do cabeçalho `X-Request-Id` (ou é gerado) e retorna no cabeçalho da resposta.

## 11. Segurança, LGPD e auditoria

- Autenticação JWT sem estado, com expiração; controle de acesso por perfil (RBAC) com 401 e 403.
- Senhas armazenadas somente com hash; dados de cartão não são armazenados.
- Coleta mínima de dados; exclusão de conta por anonimização (`DELETE /usuarios/me`).
- Auditoria de ações sensíveis (tabela `log_auditoria`) e histórico de status dos pedidos.
- Segredos fora do código: use `.env` (não versionado) e `.env.example` como modelo.

## 12. Testes

```powershell
mvn test
```

A suíte tem 31 testes (H2 em modo PostgreSQL) e cobre os cenários T01–T15, idempotência
e transição inválida; os identificadores constam nos `@DisplayName`. A coleção Postman
repete esses cenários contra a API em execução.

## 13. Estrutura do repositório

```text
raizes-do-nordeste-api/
├── src/main/java/br/com/raizesdonordeste/   # api, application, domain, infrastructure
├── src/main/resources/                      # application.yml e migrações Flyway
├── src/test/                                # testes automatizados
├── postman/                                 # coleção e ambiente Postman
├── Dockerfile
├── docker-compose.yml
├── .env.example
└── pom.xml
```

## 14. Publicação no GitHub

Não envie `.env`, a pasta `target/`, configurações pessoais de IDE ou backups de banco.

```powershell
git status
git add .
git commit -m "docs: atualizar README"
git push -u origin master
```

### pgAdmin (opcional)

```powershell
docker run --name raizes-pgadmin -e PGADMIN_DEFAULT_EMAIL=admin@raizes.com -e PGADMIN_DEFAULT_PASSWORD=admin -p 5050:80 --network raizes-do-nordeste-api_default -d dpage/pgadmin4
```

Acesse `http://localhost:5050` e cadastre o servidor com host `db`, porta `5432`,
banco `raizes`, usuário `postgres` e a senha configurada localmente. Use essas
credenciais do pgAdmin apenas em ambiente de desenvolvimento.

## 15. Declaração de uso de IA

Este projeto utilizou a ferramenta de IA GitHub Copilot para auxiliar na geração de
código, especialmente em trechos repetitivos ou baseados em padrões conhecidos. O autor
revisou e validou o código gerado, garantindo que atendesse aos requisitos do projeto.
