---
name: create-feat
description: Implementa uma nova feature no projeto seguindo a arquitetura hexagonal e atualizando a documentação
---

# /create-feat

Argumento esperado: `<detalhe da feat>` (ex.: `/create-feat endpoint de listagem de pedidos do cliente`).

## Procedimento obrigatório

1. **Leia a documentação orientadora antes de qualquer ação:**
   - `AGENTS.md`
   - `docs/projeto/finalidade.md` — confirme que a feature faz sentido no domínio
   - `docs/arquitetura/padroes.md` — siga o checklist de feature à risca
   - `docs/api/endpoints.md` — verifique se o endpoint já está especificado

2. **Modele no domínio primeiro** (`domain/model`, `domain/port/in`, `domain/port/out`).
   O domínio não pode ter dependência de Spring/JPA.

3. **Implemente a camada de aplicação** (`application/service`) com os casos de uso.

4. **Implemente os adapters**:
   - Entrada: `infrastructure/adapter/in/web` (controller + DTOs com Bean Validation)
   - Saída: `infrastructure/adapter/out/persistence` (entity, JpaRepository, mapper, adapter)

5. **Schema**: se a feature exigir mudança de banco, crie um novo changeset Liquibase em
   `src/main/resources/db/changelog/changes/` e inclua no `db.changelog-master.yaml`.
   Nunca edite changeset já aplicado. `ddl-auto` é `validate` — entidade e changelog devem bater.

6. **Segurança**: endpoints de negócio ficam sob `/api/organizations/{organizationId}/...`
   e exigem permissão avaliada no contexto da organização (membership → role → permission
   da plataforma de autenticação). Nunca emitir JWT, autenticar senhas ou expor dados
   de outros tenants. Valores monetários sempre `BigDecimal`/`numeric` — nunca float/double.

7. **Verifique**: rode `./mvnw.cmd compile` (JDK 21) e, se houver testes, `./mvnw.cmd test`.

8. **Atualize a documentação** (obrigatório — o código e os docs não podem divergir):
   - `docs/api/endpoints.md` — adicione/ajuste endpoints, DTOs e regras de autorização
   - `docs/projeto/finalidade.md` — se a feature alterar o propósito ou perfis do sistema
   - `docs/arquitetura/padroes.md` — somente se um novo padrão/convenção for introduzido

9. **Atualize a collection Postman `financial-smoke-test`** (obrigatório quando a feature
   criar/alterar endpoints ou contratos — use o MCP `postman`):
   - Workspace: descubra via `getWorkspaces` (ou use o workspace padrão definido nas
     regras do usuário); não hardcode o id.
   - Collection: `financial-smoke-test` (id pode ser descoberto via `getCollections` com
     `workspace` + `name`). Se não existir, crie-a.
   - Crie/atualize requests espelhando os endpoints implementados: método, path
     (`{{baseUrl}}/...`), headers (`Content-Type`, `Authorization: Bearer {{jwt}}`
     quando aplicável), body raw JSON e scripts de teste `pm.test` com o status code
     esperado. Remova requests de endpoints que deixaram de existir.
   - Se o endpoint for protegido, garanta que o fluxo de smoke test (ex.: login que
     salva `jwt` na collection variable) continua funcionando antes dele.
   - **Crie também uma collection dedicada à demanda** no mesmo workspace, nomeada
     `Issue <n> - <descrição da feat>` (use o número da issue/card do GitHub Project;
     se não houver issue, use o slug curto da feature). Nela coloque os requests
     específicos da feature (payloads válidos e casos de erro), reaproveitando as
     variáveis do fluxo (`{{baseUrl}}`, `{{jwt}}`, etc.) e scripts `pm.test` com os
     status codes esperados. Se a issue já tiver collection, atualize-a em vez de
     duplicar.

## Resposta final

Resuma: o que foi criado (arquivos/camadas), mudanças de schema, endpoints afetados,
docs atualizados e as collections Postman criadas/atualizadas (`financial-smoke-test` e a
da issue).
