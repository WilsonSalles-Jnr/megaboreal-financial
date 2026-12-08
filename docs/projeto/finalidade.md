# Finalidade do Projeto — financial (Megaboreal)

## O que é

Serviço de **gestão financeira** da plataforma **Megaboreal**, voltado às
**organizações (tenants)** que usam o SaaS — clínicas veterinárias, sorveterias,
padarias e demais segmentos comerciais. Ele gerencia as finanças **operacionais**
de cada empresa cliente; o billing da própria plataforma (assinaturas, planos e
cobrança dos tenants) pertence ao serviço de autenticação/plataforma.

A autenticação é delegada ao **Keycloak** (IdP central) — esta API é um OAuth2
Resource Server que valida access tokens OIDC e **não emite tokens nem autentica
senhas**. A autorização segue o modelo da plataforma: membership → role →
permission, sempre no contexto da organização.

Responsabilidades:

1. **Contas financeiras** — contas de caixa, banco e carteiras digitais por
   organização (e filial, quando aplicável).
2. **Categorias e classificação** — categorias de receita/despesa e regras de
   classificação de lançamentos.
3. **Transações** — lançamentos de receita e despesa com data, valor, moeda,
   status e vínculo com conta/categoria.
4. **Contas a pagar e a receber** — títulos com vencimento, baixa parcial/total e
   conciliação com transações.
5. **Fluxo de caixa e relatórios** — posição consolidada por período, por conta,
   por categoria e por filial.
6. **Multi-moeda** — valores monetários sempre em `BigDecimal` com moeda ISO 4217
   (`BRL` como padrão), nunca `float`/`double`.

## Perfis de usuário

| Perfil | Origem | Acesso |
|---|---|---|
| Roles de organização (`OWNER`...`BILLING_ADMIN`) | `membership_roles` da organização (resolvidas pela plataforma de autenticação) | Escopo da organização correspondente, limitado pelas permissions `finance:*`/`accounts:*`/`transactions:*` etc. |
| Usuário autenticado (qualquer `sub` do Keycloak) | token OIDC + membership na organização do path | Endpoints sob `/api/organizations/{organizationId}/...` |

## Stack

- Java 21, Spring Boot 4.2, Maven (`mvnw`)
- PostgreSQL + Liquibase (schema `financial`, versionado em `src/main/resources/db/changelog/`)
- Spring Security OAuth2 Resource Server (JWKS do Keycloak, validação de `iss`/`aud`)
- Lombok

## Contexto de negócio

O Keycloak centraliza autenticação (login, MFA, senhas, sessões) e a API de
autenticação (`authentication`) é a fonte de verdade de **autorização e tenancy**:
quem pode o quê, em qual organização, sob qual plano. Esta API consome essa
autorização — todo dado financeiro pertence a uma `organization` (e opcionalmente
a uma `branch`) e nunca pode ser acessado fora desse escopo.

Novos critérios de negócio são adicionados incrementalmente — sempre implementar
seguindo os padrões documentados em `docs/arquitetura/padroes.md` e as regras do
guia de segurança (`docs/segurança/guia-seguranca-identity-platform-saas.md`).
