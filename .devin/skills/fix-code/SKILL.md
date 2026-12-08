---
name: fix-code
description: Corrige um problema no código e atualiza a documentação se necessário
---

# /fix-code

Argumento esperado: `<detalhe do problema e o esperado>`
(ex.: `/fix-code login de cliente retorna 500 quando email não existe; esperado: 401`).

## Procedimento obrigatório

1. **Leia a documentação orientadora:** `AGENTS.md`, `docs/arquitetura/padroes.md` e,
   se envolver API, `docs/api/endpoints.md`.

2. **Reproduza o problema** antes de corrigir: teste manual, teste unitário ou leitura
   cuidadosa do fluxo. Identifique a **causa raiz** — não trate sintomas.

3. **Corrija respeitando a arquitetura hexagonal:**
   - Regras de negócio vão em `domain`/`application`, nunca em controllers ou entities.
   - Não vaze tipos de `infrastructure` para `domain`/`application`.
   - Se o bug for de schema, crie um **novo** changeset Liquibase (nunca edite um já aplicado).

4. **Verifique**: `./mvnw.cmd compile` e `./mvnw.cmd test`. Se possível, escreva um teste
   que falhava antes e passa agora.

5. **Avalie o impacto na documentação** (obrigatório):
   - Se o comportamento corrigido estava documentado errado em `docs/api/endpoints.md`
     (status codes, contratos, regras de autorização), corrija o MD.
   - Se a correção revelar um padrão novo ou mudar convenções, atualize
     `docs/arquitetura/padroes.md`.
   - `docs/projeto/finalidade.md` só se o propósito do sistema for afetado.
   - Se nada documental mudou, diga isso explicitamente na resposta.

6. **Avalie o impacto na collection Postman `financial-smoke-test`** (use o MCP `postman`;
   collection `financial-smoke-test` — descubra o workspace e os ids via
   `getWorkspaces`/`getCollections`, não hardcode; use o workspace padrão definido
   nas regras do usuário):
   - Se a correção mudar status code, contrato (request/response) ou regra de
     autorização de um endpoint coberto pela collection, atualize o request
     correspondente (`updateCollectionRequest`) — body, headers, scripts `pm.test`.
   - Se um endpoint coberto deixou de existir, remova o request.
   - Se a correção criar endpoint novo, adicione o request seguindo o padrão dos
     existentes (variáveis `{{baseUrl}}`, `{{jwt}}`, scripts de teste).
   - Se nada na API mudou, diga isso explicitamente na resposta.
   - **Crie também uma collection dedicada à demanda** no mesmo workspace, nomeada
     `Issue <n> - <descrição do fix>` (use o número da issue/card do GitHub Project;
     se não houver issue, use o slug curto do problema). Nela inclua os requests que
     reproduzem o bug e validam a correção (ex.: o caso que retornava 500 e agora deve
     retornar o status correto), com scripts `pm.test` espelhando o comportamento
     esperado. Se a issue já tiver collection, atualize-a em vez de duplicar.

## Resposta final

Explique: causa raiz, o que foi alterado (arquivos), como foi verificado, se docs
foram atualizados e quais collections Postman foram criadas/atualizadas
(`financial-smoke-test` e a da issue).
