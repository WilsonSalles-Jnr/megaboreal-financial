# Orientação para Agentes

Antes de qualquer alteração neste repositório, leia:

- `docs/projeto/finalidade.md` — o que o sistema faz e os perfis de usuário
- `docs/arquitetura/padroes.md` — arquitetura hexagonal, convenções e checklist de features
- `docs/api/endpoints.md` — especificação da API REST (contratos e autorização)
- `docs/segurança/guia-seguranca-identity-platform-saas.md` — regras de segurança e tenancy da plataforma

Regras rápidas:

- Java 21; build com `./mvnw.cmd` (defina `JAVA_HOME` para JDK 21).
- Arquitetura hexagonal obrigatória: domínio puro, portas em `domain/port`, adapters em `infrastructure/adapter`.
- Schema só muda via Liquibase (`src/main/resources/db/changelog/`), no schema PostgreSQL `financial`.
- Autenticação é delegada ao Keycloak (OIDC Resource Server): **não emitir JWT, não autenticar senhas, não criar JWKS próprio**. Autorização é por membership → role → permission da plataforma, avaliada no contexto da `organizationId` — nunca confiar em IDs do cliente.
- Todo registro financeiro pertence a uma organização (`organization_id`, `branch_id` quando aplicável).
- Valores monetários sempre `BigDecimal`/`numeric` com `currency` ISO 4217 — nunca `float`/`double`.
- Dependências de segurança/persistência (`spring-boot-starter-security`, `oauth2-resource-server`,
  `validation`, `liquibase`) já estão no `pom.xml`.

## Fluxo de trabalho (GitHub Projects)

O backlog vive no GitHub Project **MegaBoreal** (user `WilsonSalles-Jnr`, project #6),
neste repositório. Acesso via **MCP do GitHub** (server `github`) —
não usar token manual nem variável `GITHUB_TOKEN`.

**O agente só deve iniciar uma demanda quando o Status do card estiver `Ideação Aprovada`.**
Cards em `Ideação` são sugestões aguardando avaliação do usuário — não implementar.

Ciclo de vida do Status:

| Status | Quem move | Quando |
|---|---|---|
| `Ideação` | usuário/Devin (criação da issue) | sugestão registrada |
| `Ideação Aprovada` | usuário | validou a ideia e deu sua visão |
| `Em desenvolvimento` | Devin | ao iniciar a execução da demanda |
| `Aguardando Revisão` | Devin | ao abrir o PR |
| `Teste Retornou` / `Teste Aprovado` | usuário | após review/testes manuais |
| `Concluído` | usuário | após deploy em produção |

Consultas ao board via tools do MCP do GitHub (`github`), usando GraphQL
(`user(login:"WilsonSalles-Jnr"){ projectV2(number:6){ items{ ... } } }`).
O campo `Status` é `SINGLE_SELECT` — descubra o id do campo e das options
via query do próprio board antes de mover cards.
