# Padrões de Projeto

Este documento define as convenções obrigatórias para qualquer alteração neste repositório.
Todo agente deve segui-lo ao criar ou modificar código.

## Arquitetura: Hexagonal (Ports & Adapters)

O projeto segue arquitetura hexagonal. O domínio é o centro e **não pode depender de frameworks**.

```
com.megaboreal.financial
├── domain/                        # NÚCLEO — Java puro, sem anotações de framework
│   ├── model/                     # Modelos de domínio (POJOs com Lombok): FinancialAccount,
│   │                              #   Category, Transaction, Payable, Receivable, Transfer...
│   ├── exception/                 # Exceções de domínio: DomainException, ForbiddenException
│   └── port/
│       ├── in/                    # Casos de uso (interfaces que a app expõe)
│       └── out/                   # Portas de saída (o que o domínio precisa do mundo)
├── application/                   # Camada de aplicação
│   └── service/                   # Implementações dos casos de uso (port in)
└── infrastructure/
    └── adapter/
        ├── in/
        │   ├── web/               # Controllers REST e DTOs (records)
        │   └── security/          # SecurityConfig, JwtDecoderConfig, AudienceValidator,
        │                          #   AppSecurityProperties, resolução de autorização
        └── out/
            ├── persistence/       # JPA entities, Spring Data repos, mappers, adapters
            ├── authentication/    # AuthorizationGateway via API authentication (/api/me)
            └── i18n/              # SpringMessagesAdapter
```

### Regras por camada

| Camada | Pode depender de | Não pode depender de |
|---|---|---|
| `domain` | Java puro, Lombok | Spring, JPA, Jackson |
| `application` | `domain` | `infrastructure` (exceto via portas) |
| `infrastructure/adapter/in` | `domain`, `application` | — |
| `infrastructure/adapter/out` | `domain` (implementa portas) | `application` |

## Convenções de código

- **Nomenclatura**: URLs, atributos JSON, parâmetros, variáveis, classes, métodos, campos,
  tabelas, colunas e chaves i18n em **inglês**. Única exceção conceitual: `cpf` e `cnpj`
  (identificadores fiscais brasileiros, mantidos por serem siglas do domínio).
- **i18n**: mensagens voltadas ao usuário nunca são hardcoded — usar a porta `Messages`
  (`domain/port/out`). Arquivos em `src/main/resources/i18n/messages*.properties`, UTF-8,
  com `messages.properties` em inglês (default), `messages_pt_BR.properties` e
  `messages_es.properties`. Novas chaves devem ser adicionadas nos três arquivos.
- **Lombok**: `@Getter @Setter` em models e entities; injeção por construtor (sem `@Autowired` em campo).
- **Nomenclatura de portas**: interfaces em `domain/port/out` terminam em `Repository` (ex.: `TransactionRepository`).
  Implementações JPA em `infrastructure/adapter/out/persistence/repository` terminam em `JpaRepository`
  (ex.: `TransactionJpaRepository`), e os adapters que implementam as portas terminam em `Adapter`.
- **Exceções de domínio**: `DomainException` (400) e `ForbiddenException` (403) em
  `domain/exception`, traduzidas pelo `GlobalExceptionHandler`.
- **Mapeamento**: conversão domain ↔ entity é centralizada em `PersistenceMapper`
  (`infrastructure/adapter/out/persistence/mapper`). Nunca vazar `Entity` para fora do adapter.
- **Transações**: métodos de adapter que acessam associações lazy devem ser anotados com
  `@Transactional(readOnly = true)` (leitura) ou `@Transactional` (escrita).
- **Entidades JPA**: ficam em `infrastructure/adapter/out/persistence/entity`, sufixo `Entity`,
  `@Table(schema = "financial")`, nomes de tabela em plural snake_case.
- **Modelos de domínio**: POJOs em `domain/model`, sem anotações JPA. Enums de domínio em `domain/model`.
- **Validação de entrada**: Bean Validation (`jakarta.validation`) nos DTOs de entrada (records).
- **Erros**: respostas de erro padronizadas; exceções de domínio não devem vazar stack trace para o cliente.
- **Valores monetários**: sempre `BigDecimal` no domínio e `numeric` no banco — **nunca `float`/`double`**.
  Moeda em ISO 4217 (`BRL` padrão), armazenada por registro (`currency`), não assumida.
  Datas financeiras usam `LocalDate` (vencimento/competência) e `Instant`/`timestamptz` (lançamento).

## Persistência e migrations

- **Liquibase é a única fonte de verdade do schema.** `spring.jpa.hibernate.ddl-auto=validate`.
- Todas as tabelas ficam no schema PostgreSQL **`financial`** (não `public`), via
  `spring.jpa.properties.hibernate.default_schema=financial` e `referencedTableSchemaName`
  nas FKs dos changesets.
- Toda mudança de schema = novo changeset em `src/main/resources/db/changelog/changes/NNN-descricao.yaml`,
  incluído no `db.changelog-master.yaml`. Nunca editar changeset já aplicado.
- IDs: `UUID` (identidade) ou `bigint` auto-increment; timestamps `created_at`/`updated_at` (`timestamptz`).
- Tabelas e colunas em **inglês**, plural snake_case (`transactions`, `payables`, `receivables`...).
- **Todo registro financeiro carrega `organization_id`** (tenant) e, quando aplicável,
  `branch_id` (filial). Não existe dado financeiro "global".
- **Modelo de ownership (convencão definida na issue #2):** toda tabela financeira
  possui `tenant_id`, `organization_id` e `owner_user_id`, com exatamente um modo
  de posse garantido por CHECK constraint:
  - **Registro organizacional (B2B):** `organization_id` + `tenant_id` preenchidos,
    `owner_user_id` nulo. `tenant_id` identifica o espaço de isolamento lógico;
    enquanto a plataforma não expõe tenants dedicados via contexto de segurança,
    `tenant_id = organization_id`. O valor **nunca** vem do cliente — é derivado
    do contexto validado.
  - **Registro individual (B2C):** `owner_user_id` preenchido (id do usuário no
    Keycloak/`sub` resolvido), `organization_id` nulo e `tenant_id` nulo até que
    a plataforma defina tenant pessoal.
  Novas tabelas devem replicar essa convenção e o CHECK de ownership.
- Valores monetários: colunas `numeric` (ex.: `numeric(19,4)` para valores,
  `numeric(5,2)` para quantidades quando necessário); nunca `float`/`double`/`real`.
- Soft delete via flag de status (`active`/`status`) em vez de remoção física, quando aplicável.
- Dependências de segurança/persistência já adicionadas ao `pom.xml`:
  `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server`,
  `spring-boot-starter-validation` e `spring-boot-starter-liquibase`.

## Segurança

- **Esta API é um OAuth2 Resource Server — não emite tokens nem autentica senhas.**
  O IdP é o **Keycloak** (ver `docs/segurança/guia-seguranca-identity-platform-saas.md`).
  Não adicionar emissão de JWT, login por senha ou JWKS próprio.
- JWKS configurado via `app.security.oidc` (`OIDC_ISSUER_URI` / `OIDC_JWK_SET_URI`);
  audience opcional via `JWT_AUDIENCE`. Validação de `iss` sempre; `aud` quando configurada.
- **Autorização é da plataforma**: membership → role → permission, com a fonte de verdade
  no serviço `authentication`. O JWT prova identidade; autorização é avaliada no backend
  por permissão (`accounts:*`, `categories:*`, `transactions:*`, `payables:*`, `receivables:*`,
  `reports:read`...) **no contexto da `organizationId`** — nunca confiar em IDs do cliente.
- Resolução implementada: `IdentityGateway` (porta de domínio) é implementada por
  `AuthenticationApiIdentityAdapter`, que chama `GET /api/me` da API `authentication`
  com o Bearer token do usuário — uma única vez por request (escopo `request`) —
  e lê `memberships[].permissions` da organização do path.
  A API `authentication` é a fonte de verdade do catálogo `permissions`/`role_permissions`;
  novas permissões financeiras devem ser registradas lá via Liquibase antes do endpoint.
- **Contextos de segurança** (`domain/context`): `CurrentUser`, `OrganizationContext`
  e `TenantContext` são abstrações de domínio implementadas por `RequestSecurityContext`
  (request-scoped). `OrganizationContext` resolve a `organizationId` do path
  (`/api/organizations/{organizationId}/...`) e expõe membership/roles/permissions;
  `TenantContext` resolve o `tenantId` — hoje igual à `organizationId` (ver convenção
  de ownership). Nenhum ID do cliente é confiável sem passar por esses contextos.
- **Isolamento de tenant é obrigatório**: toda query de dados financeiros filtra por
  `organization_id` validado contra as memberships do usuário autenticado.
- **PostgreSQL RLS (defesa em profundidade):** tabelas financeiras têm
  `ENABLE` + `FORCE ROW LEVEL SECURITY` e policy por `tenant_id`/`owner_user_id`.
  O contexto é estabelecido por transação via `TenantRlsSupport.applyCurrentContext()`
  (`set_config(..., true)` = `SET LOCAL`), chamado **no início de todo método
  `@Transactional` de adapter de persistência**, antes de qualquer query protegida.
  Variáveis: `app.tenant_id`, `app.organization_id`, `app.user_id` (UUID nil quando
  ausente — nunca string vazia, que quebraria o cast). Novas tabelas financeiras
  devem habilitar RLS + policy equivalente no changeset de criação.
  **A role do banco da aplicação não pode ser superuser nem ter `BYPASSRLS`** —
  em produção usar role dedicada `NOBYPASSRLS`; `FORCE RLS` garante que nem o
  owner da tabela contorne as policies.
- **Auditoria:** mutações financeiras são registradas via `AuditService`
  (`application/service`) → porta `AuditLogRepository` → tabela imutável
  `financial_audit_log` (trigger bloqueia UPDATE/DELETE; RLS habilitado).
  O evento carrega actor (USER/SERVICE), organization/tenant, operação,
  recurso, estados anterior/novo (JSONB), correlation ID (header
  `X-Correlation-Id` ou UUID gerado pelo `CorrelationIdFilter`, propagado via MDC),
  origin service e IP. Auditoria nunca é exposta por endpoints de negócio.
- Exceções de negócio ficam em `domain/exception` (`DomainException`, `ForbiddenException`)
  e são traduzidas para HTTP pelo `GlobalExceptionHandler`
  (`infrastructure/adapter/in/web`).
- Endpoints são **deny-by-default**: `anyRequest().authenticated()` no `SecurityConfig`.
  Não criar rotas públicas sem justificativa explícita (exceções atuais:
  `/actuator/health*`, `/actuator/info`, `/actuator/prometheus`).
- **Hardening implementado:**
  - `RateLimitFilter` — janela fixa por IP em `/api/**` (429 ao exceder).
  - `ReplayProtectionFilter` — `X-Nonce` obrigatório em métodos mutáveis de `/api/**`
    (cache em memória com TTL; duplicado → 409) e `X-Request-Timestamp` opcional
    com tolerância de clock skew. Idempotência de negócio por chave de idempotência
    será entregue na Fase 2.
  - CORS restritivo via `app.security.cors.allowed-origins` (vazio = nega cross-origin).
  - `TokenScopes` — leitura dos claims `scope`/`scp` do JWT para futura autorização
    service-to-service (Fase 6).
  - `SanitizedMessageJsonProvider` — mascara Bearer tokens, JWTs e campos
    `password|secret|token|...` nos logs JSON. Nunca logar tokens ou dados sensíveis.
- Nunca logar dados sensíveis (tokens, credenciais bancárias completas, documentos).

## Como adicionar uma feature (checklist)

1. Modelos de domínio em `domain/model` (se novos).
2. Portas de saída em `domain/port/out` (se precisar persistir/consultar algo novo).
3. Caso de uso: interface em `domain/port/in` + implementação em `application/service`.
4. Adapter de entrada em `infrastructure/adapter/in/web` (controller + DTOs).
5. Adapter de saída em `infrastructure/adapter/out` (se aplicável).
6. Autorização: definir a permissão necessária (`<recurso>:<ação>`) e protegê-la com
   `@PreAuthorize` resolvendo no contexto da organização.
7. Changeset Liquibase se houver mudança de schema (tabela nova sempre com
   `organization_id` e `branch_id` quando aplicável).
8. Testes unitários do domínio/caso de uso; compilar com `./mvnw compile` (JDK 21).

## Observabilidade

- **Actuator + Micrometer + Prometheus + OpenTelemetry** configurados:
  endpoints expostos `health`, `info`, `metrics`, `prometheus`
  (`/actuator/health*`, `/actuator/info`, `/actuator/prometheus` públicos para
  probes/scrape; `/actuator/metrics` permanece autenticado).
- Métricas HTTP via `MetricsFilter`: `financial_api_request_duration` (timer),
  `financial_api_requests_total`, `financial_api_errors_total` — tags apenas
  `method`/`route`/`status` (route = pattern do handler, nunca IDs de tenant).
- Métricas de negócio via porta `Metrics` (`domain/port/out`) implementada por
  `MicrometerMetricsAdapter` — ex.: `financial_accounts_mutation_total`.
  **Nunca incluir `organization_id`/`tenant_id`/`user_id` como tags** (cardinalidade
  e exposição de dados sensíveis).
- Tracing distribuído via `micrometer-tracing-bridge-otel` + exporter OTLP
  (`OTEL_EXPORTER_OTLP_ENDPOINT`, sampling em `TRACING_SAMPLING_PROBABILITY`).
- Logs estruturados JSON (`logback-spring.xml` + logstash encoder) com
  `correlationId` do MDC (definido pelo `CorrelationIdFilter` a partir do header
  `X-Correlation-Id` ou UUID gerado, devolvido no response).

## Testes

- Testes de integração usam **Testcontainers** (`postgres:16-alpine` via
  `@ServiceConnection`) — exigem **Docker** rodando. Sem Docker, `mvnw test`
  falha; `mvnw test-compile` continua válido para verificação de compilação.
- Cobertura atual:
  - `FinancialApplicationTests` — contexto, Liquibase, colunas de ownership,
    RLS habilitado/forçado e imutabilidade do audit log.
  - `FinancialAccountsIT` — MockMvc: 401 sem auth, 403 cross-org/sem permissão,
    200 listagem, 400 sem `X-Nonce`, 201 com auditoria, 409 nonce duplicado.
  - `RlsIsolationIT` — JDBC com role `NOBYPASSRLS`: isolamento por tenant,
    fail-closed sem contexto, CHECK de ownership, audit imutável.
  - `RateLimitIT` — 429 após estourar `app.security.rate-limit.max-requests`.
  - `JwtDecoderValidationTest` — unitário: token válido/expirado, audience e
    issuer errados, audience ausente.
- `IdentityGateway` é substituído por `@MockitoBean` nos ITs de API (não há
  chamada real à Authentication API).

## Build e execução

- JDK 21 obrigatório (`JAVA_HOME` deve apontar para JDK 21).
- `./mvnw.cmd compile` / `./mvnw.cmd test` / `./mvnw.cmd spring-boot:run`.
- Banco: PostgreSQL; configure via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
- IdP: configure `OIDC_ISSUER_URI` (ou `OIDC_JWK_SET_URI`) — sem isso a aplicação não sobe.
  Em dev local, use o Keycloak da plataforma (realm `megaboreal`), disponível no
  repositório `authentication` (`docker compose up -d keycloak`, `:8180`).
