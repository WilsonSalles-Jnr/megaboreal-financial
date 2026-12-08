---
name: review-code
description: Revisa as alterações não commitadas do projeto contra os padrões documentados
---

# /review-code

Revisa as alterações atuais do working tree (`git status` + `git diff`).
Não recebe argumento obrigatório; se houver, use como foco (ex.: `/review-code só a camada de segurança`).

## Procedimento obrigatório

1. **Mapeie as alterações**: rode `git status` e `git diff` (e `git diff --staged`).

2. **Leia os padrões**: `AGENTS.md`, `docs/arquitetura/padroes.md`, `docs/api/endpoints.md`.

3. **Revise cada alteração verificando:**

   **Arquitetura hexagonal**
   - [ ] `domain/` sem dependências de Spring/JPA/Jackson
   - [ ] Casos de uso em `application/service` implementando portas de `domain/port/in`
   - [ ] Nenhum tipo de `infrastructure` vazando para `domain`/`application`
   - [ ] Entities JPA confinadas em `infrastructure/adapter/out/persistence/entity`
   - [ ] Domain ↔ entity passando por `PersistenceMapper`
   - [ ] Métodos de adapter com associações lazy anotados com `@Transactional`

   **Persistência**
   - [ ] Mudanças de schema via novo changeset Liquibase (nada de editar changeset aplicado)
   - [ ] Entidade JPA consistente com o changelog (nomes, nulabilidade, tipos)
   - [ ] Timestamps `created_at`/`updated_at` presentes em novas tabelas

   **Segurança**
   - [ ] Nenhuma emissão de JWT, autenticação de senha ou JWKS próprio (Resource Server only)
   - [ ] Endpoints novos sob `/api/organizations/{organizationId}/...` com permissão
         correta no contexto da organização
   - [ ] Dados financeiros sempre filtrados pelo `organizationId` do path validado
         contra as memberships do usuário — nunca IDs do cliente sem checagem
   - [ ] Valores monetários em `BigDecimal`/`numeric` — nunca `float`/`double`

   **Qualidade**
   - [ ] Bean Validation nos DTOs de entrada
   - [ ] Erros padronizados; sem stack trace para o cliente
   - [ ] Código compila (`./mvnw.cmd compile`)

   **Documentação**
   - [ ] `docs/api/endpoints.md` reflete os endpoints/DTOs alterados
   - [ ] `docs/projeto/finalidade.md` e `docs/arquitetura/padroes.md` atualizados se necessário

4. **Reporte** os achados em lista, classificados por severidade:
   - 🔴 Bloqueante (viola padrão, bug, falha de segurança)
   - 🟡 Atenção (diverge de convenção, falta teste, doc desatualizada)
   - 🟢 Sugestão (melhoria opcional)

   Para cada achado: arquivo/linha, problema e correção sugerida.

5. **Não corrija nada** — a revisão é somente leitura. Se o usuário pedir, corrija depois.

## Resposta final

Resumo: N alterações revisadas, X bloqueantes, Y atenções, Z sugestões. Se estiver tudo certo,
aprove explicitamente.
