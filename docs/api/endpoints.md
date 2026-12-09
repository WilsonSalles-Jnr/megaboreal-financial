# Especificação de Endpoints

Documento orientador da API REST. Define convenções e o catálogo de endpoints.
**Status: autenticação OIDC e contas financeiras implementados; categorias, transações, contas a pagar/receber e relatórios planejados.**

## Convenções gerais

- Base path: `/api` — todos os paths, atributos JSON, parâmetros e variáveis em **inglês**
- Formato: JSON (`application/json`), UTF-8
- Autenticação: `Authorization: Bearer <jwt>` — **access token emitido pelo Keycloak** (OIDC).
  Esta API **não emite tokens nem autentica senhas**: é um OAuth2 Resource Server.
- Autorização: permissão avaliada no backend por membership → role → permission,
  **no contexto da organização** (`organizationId` do path). O JWT prova identidade;
  autorização nunca vem de claim do token.
- Escopo multi-tenant: todos os endpoints de negócio ficam sob
  `/api/organizations/{organizationId}/...` — o `organizationId` é sempre validado
  contra as memberships do usuário autenticado.
- IDs: `UUID` expostos como string
- Internacionalização: header `Accept-Language` (`en` default, `pt-BR`, `es`); mensagens de erro
  são localizadas via `i18n/messages*.properties`
- Erros: corpo JSON `{ "status": <http>, "message": "...", "timestamp": "..." }`;
  erros de validação incluem `fields` com detalhes por campo
- Listagens: retornar apenas registros ativos, salvo indicação contrária
- Valores monetários: `BigDecimal` serializado como string ou número decimal JSON;
  sempre acompanhados de `currency` (ISO 4217, `BRL` padrão). Nunca ponto flutuante.
- Datas: `occurredOn`/`dueDate` como `YYYY-MM-DD` (`LocalDate`); timestamps como ISO-8601 (`Instant`).
- Rate limiting: janela fixa por IP (`app.security.rate-limit`, default 300 req/60s);
  excesso retorna `429` com `error.rate.limit.exceeded`.
- Proteção contra replay: métodos mutáveis (`POST`/`PUT`/`PATCH`/`DELETE`) em `/api/**`
  exigem header `X-Nonce` (obrigatório, único por `nonce-ttl-seconds`, default 600s;
  duplicado retorna `409`). Header opcional `X-Request-Timestamp` (epoch millis)
  é rejeitado se fora da janela `max-clock-skew-seconds` (default 300s).
- CORS: restrito a `app.security.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`,
  default vazio = sem origens cross-origin); credenciais desabilitadas.
- Escopos: `TokenScopes` extrai claims `scope`/`scp` do JWT para enforcement
  de service accounts (client credentials) — autorização de negócio segue
  por membership → permission via `/api/me`.

## Autenticação — Resource Server OIDC ✅ implementado

Configuração em `SecurityConfig` + `JwtDecoderConfig` (`infrastructure/adapter/in/security`):

- JWKS do emissor configurado via `app.security.oidc` (`OIDC_ISSUER_URI` ou `OIDC_JWK_SET_URI` —
  pelo menos um é obrigatório; sem configuração o app falha no startup).
- Validação de `iss` (issuer) e, quando `JWT_AUDIENCE` está definido, do claim `aud`
  (`AudienceValidator`). Vazio = audience não enforceada (dev).
- Sessões stateless, CSRF desabilitado, **deny-by-default**: `anyRequest().authenticated()`.
- Resolução de identidade: o `sub` do JWT é usado apenas para autenticação. A autorização é
  resolvida chamando `GET /api/me` da API `authentication` com o mesmo Bearer token; a resposta
  traz `memberships[].permissions` efetivas por organização. O financial nunca confia em claims
  de autorização do token nem em IDs enviados pelo cliente sem validar a membership/permission.
- Configuração da API de autenticação: `AUTHENTICATION_API_BASE_URL` (default `http://localhost:8080`).

## Contas financeiras — `/api/organizations/{organizationId}/accounts` ✅ implementado

Gerencia contas de caixa, banco e carteiras digitais da organização.

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/accounts` | `accounts:read` | Lista contas ativas da organização; filtro opcional `branchId`. |
| POST | `/api/organizations/{organizationId}/accounts` | `accounts:write` | Cria conta financeira (`name`, `type`, `currency`, `initialBalance`, `branchId?`, dados bancários opcionais). |
| GET | `/api/organizations/{organizationId}/accounts/{accountId}` | `accounts:read` | Detalhe da conta com saldo atual. |
| PATCH | `/api/organizations/{organizationId}/accounts/{accountId}` | `accounts:write` | Atualização parcial dos dados cadastrais da conta. |
| DELETE | `/api/organizations/{organizationId}/accounts/{accountId}` | `accounts:delete` | Inativa a conta logicamente (soft delete). |

### DTOs

- `CreateFinancialAccountRequest { name*, type*, currency*, initialBalance*, branchId?, bankCode?, agency?, accountNumber? }`
- `UpdateFinancialAccountRequest { name?, type?, currency?, initialBalance?, branchId?, bankCode?, agency?, accountNumber?, status? }` — campos omitidos não são alterados.
- `FinancialAccountResponse { id, organizationId, tenantId, ownerUserId, branchId, name, type, bankCode, agency, accountNumber, currency, initialBalance, balance, status, createdAt, updatedAt }`

`tenantId` é o identificador do tenant de isolamento (para contas organizacionais
equivale à `organizationId`); `ownerUserId` é nulo em registros B2B e identifica o
dono em registros B2C individuais (ver convenção de ownership em
`docs/arquitetura/padroes.md`).

`type`: `CASH`, `BANK`, `DIGITAL_WALLET`, `PAYMENT_PROCESSOR`, `OTHER`.
`status`: `ACTIVE`, `INACTIVE`. `balance` é derivado do saldo inicial até a implementação de transações.

## Categorias — `/api/organizations/{organizationId}/categories` ⏳ planejado

Categorias de receita/despesa para classificação de lançamentos.

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/categories` | `categories:read` | Lista categorias. |
| POST | `/api/organizations/{organizationId}/categories` | `categories:write` | Cria categoria (`name`, `kind`: INCOME/EXPENSE, `parentId?`). |
| PATCH | `/api/organizations/{organizationId}/categories/{categoryId}` | `categories:write` | Atualiza categoria. |
| DELETE | `/api/organizations/{organizationId}/categories/{categoryId}` | `categories:delete` | Remove categoria (somente sem uso em lançamentos). |

## Transações — `/api/organizations/{organizationId}/transactions` ⏳ planejado

Lançamentos de receita e despesa já efetivados.

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/transactions` | `transactions:read` | Lista transações com filtros (`accountId`, `categoryId`, `kind`, `from`, `to`). |
| POST | `/api/organizations/{organizationId}/transactions` | `transactions:write` | Cria transação (`accountId`, `categoryId`, `kind`, `amount`, `currency`, `occurredOn`, `description`). |
| GET | `/api/organizations/{organizationId}/transactions/{transactionId}` | `transactions:read` | Detalhe da transação. |
| PATCH | `/api/organizations/{organizationId}/transactions/{transactionId}` | `transactions:write` | Estorna/corrige transação (nunca editar em silêncio — estorno gera contra-lançamento). |
| DELETE | `/api/organizations/{organizationId}/transactions/{transactionId}` | `transactions:delete` | Estorna transação (soft). |

## Contas a pagar — `/api/organizations/{organizationId}/payables` ⏳ planejado

Títulos de obrigações da organização.

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/payables` | `payables:read` | Lista títulos com filtros (`status`, `dueDateFrom`, `dueDateTo`, `accountId`). |
| POST | `/api/organizations/{organizationId}/payables` | `payables:write` | Cria título (`description`, `amount`, `currency`, `dueDate`, `categoryId?`, `installment?`). |
| GET | `/api/organizations/{organizationId}/payables/{payableId}` | `payables:read` | Detalhe com histórico de baixas. |
| POST | `/api/organizations/{organizationId}/payables/{payableId}/settlements` | `payables:settle` | Baixa total ou parcial (`amount`, `accountId`, `paidOn`). Gera transação de saída. |
| PATCH | `/api/organizations/{organizationId}/payables/{payableId}` | `payables:write` | Atualiza título em aberto. |
| DELETE | `/api/organizations/{organizationId}/payables/{payableId}` | `payables:delete` | Cancela título em aberto. |

## Contas a receber — `/api/organizations/{organizationId}/receivables` ⏳ planejado

Títulos de direitos da organização.

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/receivables` | `receivables:read` | Lista títulos com filtros (`status`, `dueDateFrom`, `dueDateTo`, `accountId`). |
| POST | `/api/organizations/{organizationId}/receivables` | `receivables:write` | Cria título (`description`, `amount`, `currency`, `dueDate`, `categoryId?`, `installment?`). |
| GET | `/api/organizations/{organizationId}/receivables/{receivableId}` | `receivables:read` | Detalhe com histórico de recebimentos. |
| POST | `/api/organizations/{organizationId}/receivables/{receivableId}/settlements` | `receivables:settle` | Recebimento total ou parcial (`amount`, `accountId`, `receivedOn`). Gera transação de entrada. |
| PATCH | `/api/organizations/{organizationId}/receivables/{receivableId}` | `receivables:write` | Atualiza título em aberto. |
| DELETE | `/api/organizations/{organizationId}/receivables/{receivableId}` | `receivables:delete` | Cancela título em aberto. |

## Relatórios e fluxo de caixa — `/api/organizations/{organizationId}/reports` ⏳ planejado

| Método | Endpoint | Permissão | Descrição |
|---|---|---|---|
| GET | `/api/organizations/{organizationId}/reports/cash-flow` | `reports:read` | Fluxo de caixa por período (`from`, `to`, `groupBy`: DAY/WEEK/MONTH, `accountId?`, `branchId?`). |
| GET | `/api/organizations/{organizationId}/reports/balance` | `reports:read` | Saldos por conta na data de referência. |
| GET | `/api/organizations/{organizationId}/reports/dre` | `reports:read` | Resultado por categoria no período (receitas − despesas). |

## Modelo de dados (schema `financial`)

Todas as tabelas ficam no schema PostgreSQL `financial` (não `public`), gerenciado por
Liquibase (`ddl-auto=validate`). Todas as tabelas seguem a convenção de ownership
(`tenant_id`, `organization_id`, `owner_user_id` — ver `docs/arquitetura/padroes.md`).
Modelo previsto (a refinar incrementalmente):

- `financial_accounts` ✅ implementado — contas de caixa/banco/carteira (`organization_id`, `tenant_id`, `owner_user_id`, `branch_id?`, `type`, `currency`, `initial_balance`, `status`, `version`). Ownership: registro B2B exige `organization_id`+`tenant_id`; registro B2C exige `owner_user_id` (CHECK constraint).
- `categories` — categorias hierárquicas (`organization_id`, `kind`: INCOME/EXPENSE, `parent_id?`)
- `transactions` — lançamentos efetivados (`organization_id`, `account_id`, `category_id`, `kind`, `amount numeric`, `currency`, `occurred_on`, `description`, `status`, `reverses_transaction_id?`)
- `payables` — títulos a pagar (`organization_id`, `amount`, `currency`, `due_date`, `status`, `category_id?`, `installment`)
- `receivables` — títulos a receber (mesma estrutura de `payables`)
- `settlements` — baixas/recebimentos parciais ou totais (`payable_id`/`receivable_id`, `account_id`, `amount`, `paid_on`/`received_on`, `transaction_id`)
- `financial_audit_log` ✅ implementado — trilha de auditoria imutável das mutações financeiras (`actor_type`/`actor_id`, `organization_id`, `tenant_id`, `operation`, `resource_type`/`resource_id`, `previous_state`/`new_state` JSONB, `correlation_id`, `origin_service`, `ip_address`, `occurred_at`). Sem endpoints de leitura/alteração — imutável por trigger e RLS.

**Regras de integridade:**

- `amount` sempre `numeric` + `currency` ISO 4217; nunca float.
- Toda baixa gera uma `transaction` correspondente (rastreabilidade financeiro ↔ caixa).
- Estorno/correção de transação gera contra-lançamento — nunca UPDATE destrutivo de valor.
- Todo registro pertence a uma `organization`; `branch_id` opcional para escopo de filial.

## Regras de autorização

- Autorização é por **membership + role → permission**, avaliada no backend a cada request,
  no contexto da `organizationId` do path. O JWT não é fonte única de autorização.
- Mecanismo implementado: `AuthorizationService` → `IdentityGateway` →
  `AuthenticationApiIdentityAdapter`, que chama `GET /api/me` da API `authentication`
  com o Bearer token do usuário (cacheado por request) e compara a permissão exigida
  com `memberships[].permissions` da organização do path. Os contextos
  `CurrentUser`/`OrganizationContext`/`TenantContext` (`domain/context`, implementados
  por `RequestSecurityContext`) expõem o usuário autenticado, a organização do path
  e o tenant de isolamento — nunca confiar em IDs do cliente fora deles.
- Permissões implementadas no catálogo da API `authentication`: `accounts:read`,
  `accounts:write`, `accounts:delete`.
- Permissões previstas para os próximos módulos: `categories:*`, `transactions:*`,
  `payables:*`, `receivables:*`, `reports:read` — cada uma deve ser registrada via
  changeset Liquibase no schema `authentication` antes de proteger endpoints.
- Todo acesso a dados financeiros deve ser filtrado pelo `organizationId` do path validado
  contra as memberships do usuário autenticado — nunca confiar em IDs do cliente sem essa checagem.
- Novos endpoints: registrar a permissão necessária no catálogo via changeset Liquibase e
  proteger com `@PreAuthorize` resolvendo permissão no contexto da organização.
