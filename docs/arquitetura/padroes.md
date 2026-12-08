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
- Resolução implementada: `AuthorizationGateway` (porta de domínio) é implementada por
  `AuthenticationApiAuthorizationAdapter`, que chama `GET /api/me` da API `authentication`
  com o Bearer token do usuário e lê `memberships[].permissions` da organização do path.
  A API `authentication` é a fonte de verdade do catálogo `permissions`/`role_permissions`;
  novas permissões financeiras devem ser registradas lá via Liquibase antes do endpoint.
- **Isolamento de tenant é obrigatório**: toda query de dados financeiros filtra por
  `organization_id` validado contra as memberships do usuário autenticado.
- Exceções de negócio ficam em `domain/exception` (`DomainException`, `ForbiddenException`)
  e são traduzidas para HTTP pelo `GlobalExceptionHandler`
  (`infrastructure/adapter/in/web`).
- Endpoints são **deny-by-default**: `anyRequest().authenticated()` no `SecurityConfig`.
  Não criar rotas públicas sem justificativa explícita.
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

## Build e execução

- JDK 21 obrigatório (`JAVA_HOME` deve apontar para JDK 21).
- `./mvnw.cmd compile` / `./mvnw.cmd test` / `./mvnw.cmd spring-boot:run`.
- Banco: PostgreSQL; configure via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
- IdP: configure `OIDC_ISSUER_URI` (ou `OIDC_JWK_SET_URI`) — sem isso a aplicação não sobe.
  Em dev local, use o Keycloak da plataforma (realm `megaboreal`), disponível no
  repositório `authentication` (`docker compose up -d keycloak`, `:8180`).
