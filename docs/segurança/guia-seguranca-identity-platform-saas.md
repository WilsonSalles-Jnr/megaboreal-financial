# Guia de Segurança e Arquitetura — Identity Platform SaaS Whitelabel

**Versão:** 1.0  
**Data:** 07/12/2026  
**Finalidade:** orientar um agente de desenvolvimento (IA ou humano) na implementação, revisão e evolução de uma plataforma de identidade e autorização para um SaaS whitelabel multi-tenant, com suporte a B2B e B2C.

---

## 1. Objetivo e princípios obrigatórios

Este documento define os requisitos mínimos de arquitetura, segurança, modelagem e implementação da plataforma de identidade.

O SaaS atende segmentos comerciais distintos — por exemplo, clínicas veterinárias, sorveterias, panificadoras e outros prestadores de serviços. A autenticação deve ser independente do segmento. As particularidades de cada segmento pertencem aos módulos de negócio e às políticas de autorização, não ao mecanismo central de identidade.

A plataforma deve suportar simultaneamente:

- **B2C:** consumidores que utilizam os serviços sem necessariamente pertencer a uma empresa.
- **B2B:** empresas que contratam o SaaS e cadastram vários usuários, conforme o plano contratado.
- **Múltiplas organizações por identidade:** uma mesma pessoa pode ser consumidora B2C e também participar de uma ou mais empresas B2B.
- **Matriz e filiais:** uma empresa pode possuir uma matriz e várias unidades/filiais, com usuários e permissões compartilhados ou limitados por unidade.
- **Planos comerciais:** cada organização possui uma assinatura/plano que determina limites e funcionalidades, incluindo quantidade de usuários.
- **Whitelabel:** domínio, logotipo, cores, identidade visual e, quando contratado, provedor de identidade/SSO próprio.
- **Evolução segura:** permitir crescimento sem criar dependência de um único segmento ou de regras comerciais codificadas no provedor de identidade.

### 1.1 Princípios que não podem ser violados

1. A identidade global de uma pessoa é diferente de sua associação a uma empresa.
2. O usuário não é o tenant. Uma pessoa pode pertencer a vários tenants.
3. A organização/matriz é a titular da assinatura B2B; os usuários são membros/assentos dessa organização.
4. O plano não é uma role e não deve ser representado como uma role.
5. O frontend nunca é fonte confiável de identidade, tenant, organização, plano, limite ou permissão.
6. Toda operação sobre dados B2B deve ser autorizada no contexto da organização e do tenant/unidade corretos.
7. A autenticação deve utilizar padrões consolidados: OAuth 2.0 e OpenID Connect (OIDC).
8. Não implementar criptografia, protocolo OAuth, emissão de tokens ou armazenamento de senhas próprios quando uma solução consolidada já oferece esses recursos.
9. Negar por padrão: ausência de autorização explícita significa acesso negado.
10. Segurança não pode depender exclusivamente de claims presentes em um JWT que pode permanecer válido após uma alteração de plano ou permissão.
11. Segredos, tokens, senhas, códigos MFA e dados sensíveis nunca devem aparecer em logs.
12. Toda mudança de segurança deve possuir testes automatizados e trilha de auditoria.

---

## 2. Stack tecnológica obrigatória/recomendada

A implementação deve priorizar tecnologias maduras, mantidas e integradas ao ecossistema Java.

| Camada | Tecnologia recomendada | Responsabilidade |
|---|---|---|
| Linguagem | Java 21 LTS ou versão LTS posterior homologada | Backend |
| Framework | Spring Boot 4.x, em versão estável compatível | Aplicação |
| Segurança das APIs | Spring Security 7.x | Resource Server, autorização e proteção HTTP |
| Provedor de identidade | Keycloak, versão estável suportada | Login, identidade, OIDC, MFA, SSO e emissão de tokens |
| Protocolo | OAuth 2.0 + OpenID Connect | Autorização e autenticação federada |
| Banco transacional | PostgreSQL | Organizações, memberships, planos, entitlements e dados de negócio |
| Migrações | Liquibase | Versionamento do schema |
| Cache/controle distribuído | Redis | Rate limiting, cache e dados efêmeros cuidadosamente definidos |
| Criptografia/segredos | AWS KMS ou HashiCorp Vault | Proteção e rotação de chaves/segredos |
| Infraestrutura | Docker; orquestração gerenciada quando necessário | Execução e isolamento |
| Observabilidade | OpenTelemetry, Prometheus e Grafana | Métricas, traces e alertas |
| Logs | Plataforma centralizada com redação de dados sensíveis | Auditoria operacional |
| Testes | JUnit 5, Mockito, Spring Security Test e Testcontainers | Testes automatizados |
| Segurança contínua | OWASP ASVS, OWASP ZAP e análise de dependências | Verificação de segurança |

### 2.1 Decisão arquitetural: Keycloak + Spring Security

**Usar Keycloak como Identity Provider (IdP) central e Spring Security como camada de proteção das APIs.**

O Keycloak será responsável por:

- Cadastro e autenticação de credenciais, quando o login local for habilitado.
- Verificação de senha.
- Recuperação de conta e fluxos de verificação.
- MFA e autenticação federada.
- Sessões de autenticação e SSO.
- OAuth 2.0 e OIDC.
- Emissão, assinatura e renovação de tokens.
- Publicação das chaves públicas por JWKS.
- Integração com provedores externos de identidade.
- Organizações e membros B2B, quando a funcionalidade Organizations estiver habilitada e validada na versão adotada.

A aplicação Spring será responsável por:

- Perfil e preferências de usuário do produto.
- Organizações, matriz, filiais e estrutura comercial.
- Memberships e escopo de acesso.
- Planos, assinaturas, limites e entitlements.
- Papéis e permissões específicas do produto.
- Seleção e validação do contexto de organização/tenant.
- Regras de negócio, auditoria e autorização contextual.
- Integrações com faturamento e módulos comerciais.

**Não implementar um segundo Authorization Server próprio em paralelo ao Keycloak.** Não utilizar Spring Authorization Server simultaneamente para emitir tokens equivalentes, salvo decisão arquitetural formal que substitua o Keycloak.

### 2.2 Versões e compatibilidade

- Fixar versões estáveis e suportadas no build e nas imagens de produção.
- Não usar `latest` em imagens de produção.
- Atualizar Spring Boot, Spring Security e Keycloak em conjunto, após testes de compatibilidade.
- Java 21 é a linha inicial recomendada. Confirmar a matriz de compatibilidade da versão estável escolhida.
- Registrar versões e CVEs em cada release.
- Não atualizar bibliotecas criptográficas ou de segurança sem executar a suíte completa de testes.

---

## 3. Modelo conceitual: identidade, conta, organização e tenant

Os conceitos abaixo devem permanecer separados.

### 3.1 Identidade global

Representa a pessoa física ou conta técnica que autentica no sistema.

Exemplo:

- `user_id`: identificador interno imutável.
- `identity_provider_subject`: valor `sub` emitido pelo Keycloak.
- E-mail e telefone verificados.
- Nome e dados de perfil.
- Status global da identidade.

O `sub` do OIDC é a referência externa da identidade. Persistir uma associação estável entre o `sub` e o usuário interno. Não usar e-mail como chave primária: e-mails podem mudar, ser reciclados ou não ser únicos em todos os provedores.

### 3.2 Organização e matriz

Representa o cliente empresarial que contrata o SaaS. A assinatura B2B deve estar associada à organização raiz/matriz.

Exemplo:

- Organização: `Padaria Exemplo Ltda.`
- Matriz: unidade administrativa principal.
- Filiais: unidade Centro, unidade Shopping e unidade Bairro.
- Assinatura: plano contratado pela organização raiz.

Uma organização pode possuir uma ou várias unidades. Não presumir que toda organização terá filiais.

### 3.3 Tenant e unidade

O tenant é o contexto de isolamento lógico dos dados. A unidade/filial pode ser modelada como um tenant subordinado, unidade organizacional ou escopo de dados, conforme o domínio do produto.

Recomendação inicial:

- `organization` representa o cliente empresarial e titular da assinatura.
- `tenant` representa o espaço lógico de dados isolado.
- `branch` representa uma unidade física/operacional vinculada à organização.
- Se cada filial precisar de isolamento de dados e políticas independentes, associar cada filial a um tenant.
- Se todas as filiais compartilharem o mesmo conjunto de dados com separação operacional, manter um tenant organizacional e utilizar `branch_id` como escopo adicional.

Essa decisão deve ser documentada por módulo. Não usar os termos organização, tenant, matriz e filial como sinônimos.

### 3.4 Membership

É o vínculo entre uma identidade e uma organização.

Uma pessoa pode ter:

- Uma identidade global.
- Nenhuma ou várias memberships B2B.
- Um perfil B2C independente.
- Roles diferentes em cada organização.
- Escopo de acesso a uma ou várias filiais.

Exemplo:

- Usuário A: administrador da Clínica Alfa.
- Usuário A: funcionário da Panificadora Beta.
- Usuário A: consumidor B2C da Sorveteria Gama.

A remoção da membership de uma empresa não deve excluir a identidade global nem a conta B2C.

### 3.5 B2C

O consumidor B2C não precisa pertencer a uma organização empresarial para autenticar.

Dados B2C devem ser associados à identidade global e, quando aplicável, a um contexto comercial específico. O fato de o usuário ser consumidor de uma empresa não concede acesso administrativo ou operacional àquela organização.

---

## 4. Modelo de dados de referência

A estrutura abaixo é conceitual. Ajustar nomes e cardinalidades ao domínio, mantendo as invariantes de segurança.

### 4.1 Entidades principais

| Entidade | Responsabilidade |
|---|---|
| `users` | Perfil e identidade interna global |
| `identity_links` | Associação entre usuário interno e `issuer`/`subject` do IdP |
| `organizations` | Empresa cliente e organização raiz |
| `branches` | Matriz/unidades/filiais |
| `tenants` | Contextos de isolamento lógico |
| `memberships` | Associação de usuário a organização |
| `membership_branch_scopes` | Filiais às quais uma membership tem acesso |
| `roles` | Papéis de autorização |
| `permissions` | Permissões atômicas |
| `role_permissions` | Permissões atribuídas a cada role |
| `membership_roles` | Roles atribuídas no contexto de uma membership |
| `subscriptions` | Assinatura comercial da organização |
| `plans` | Catálogo de planos |
| `plan_versions` | Versões imutáveis de configuração comercial |
| `plan_entitlements` | Limites e funcionalidades de cada versão do plano |
| `invitations` | Convites para entrada de membros |
| `audit_events` | Eventos de auditoria |
| `organization_domains` | Domínios verificados e configuração de domínio |
| `external_identity_providers` | Referências/configurações de SSO corporativo |
| `security_events` | Eventos de risco e segurança, sem segredos |

### 4.2 Campos mínimos sugeridos

`users`:
- `id` UUID.
- `status` (`ACTIVE`, `LOCKED`, `DISABLED`, `PENDING`).
- `display_name`.
- `created_at`, `updated_at`, `deleted_at`.
- Não armazenar senha se o Keycloak for o responsável pelas credenciais.

`identity_links`:
- `id`.
- `user_id`.
- `issuer`.
- `subject`.
- `created_at`.
- Restrição única para `(issuer, subject)`.

`organizations`:
- `id`.
- `legal_name`, `display_name`.
- `status`.
- `root_organization_id` ou estrutura equivalente, se houver hierarquia.
- `subscription_owner`/referência à assinatura.
- `created_at`, `updated_at`.

`branches`:
- `id`.
- `organization_id`.
- `name`.
- `status`.
- `tenant_id`, quando a filial possuir tenant próprio.
- `created_at`, `updated_at`.

`memberships`:
- `id`.
- `user_id`.
- `organization_id`.
- `status` (`INVITED`, `ACTIVE`, `SUSPENDED`, `REVOKED`).
- `membership_type` se houver distinção entre proprietário, funcionário, contador ou prestador.
- `created_at`, `updated_at`, `revoked_at`.

`subscriptions`:
- `id`.
- `organization_id`.
- `plan_version_id`.
- `status` (`TRIAL`, `ACTIVE`, `PAST_DUE`, `SUSPENDED`, `CANCELED`, `EXPIRED`).
- `current_period_start`, `current_period_end`.
- `grace_period_until`, se aplicável.
- Identificadores do sistema de cobrança.
- Não armazenar dados de cartão diretamente.

`plan_entitlements`:
- `plan_version_id`.
- `entitlement_key`.
- `value_type`.
- `value`.
- `effective_from`, quando necessário.

### 4.3 Restrições e integridade

- IDs internos devem ser UUIDs ou outro identificador não previsível.
- Criar FKs e índices para todas as relações críticas.
- Garantir unicidade de `(issuer, subject)`.
- Garantir uma membership ativa por par usuário/organização, salvo regra explícita.
- Não permitir que uma role atribuída em uma organização seja aplicada automaticamente em outra.
- Não confiar em `organization_id`, `tenant_id`, `branch_id` ou `user_id` enviados pelo cliente sem validação.
- Evitar exclusões em cascata que apaguem identidades ou dados de outras organizações.
- Preferir desativação/revogação lógica para memberships e organizações, com política de retenção definida.
- Aplicar constraints para impedir relações entre entidades de organizações diferentes.

---

## 5. Planos B2B e limite de usuários por matriz

Este é um requisito central do produto.

### 5.1 Regra de propriedade da assinatura

A assinatura B2B pertence à organização raiz/matriz, e não a cada usuário individual.

Exemplo:

```text
Organização: Grupo Pão Quente
  ├── Matriz
  ├── Filial Centro
  ├── Filial Shopping
  └── Filial Bairro

Assinatura:
  Plano: Professional
  Limite de usuários: 15
  Usuários ativos: 11
  Convites pendentes que reservam assento: 2
  Assentos disponíveis: 2
```

As filiais herdam os entitlements da organização raiz por padrão. Caso o produto permita contratação independente por filial, isso deverá ser uma modalidade comercial explícita, não uma consequência acidental da estrutura de dados.

### 5.2 Limite de usuários é um entitlement, não uma role

Representar o limite como uma configuração comercial, por exemplo:

```text
users.max_active = 15
branches.max_active = 5
features.audit_log = true
features.advanced_reports = false
features.sso = false
```

Não criar roles como `PLAN_5_USERS`, `PLAN_10_USERS` ou `PLAN_ENTERPRISE`. Plano define o que foi contratado; role define o que uma pessoa pode fazer.

### 5.3 Definição de usuário/assento faturável

Definir explicitamente o que consome um assento. Recomendação inicial:

- Membership ativa consome um assento.
- Convite pendente com prazo de validade reserva um assento, para evitar que vários convites sejam aceitos acima do limite.
- Membership revogada ou suspensa deixa de consumir assento, conforme regra comercial formal.
- Contas técnicas/service accounts devem ter entitlement próprio e não ser contadas como usuários humanos, salvo regra comercial explícita.
- O mesmo usuário em duas organizações consome um assento em cada organização.
- A mesma pessoa com acesso a várias filiais da mesma organização consome apenas um assento na organização raiz, salvo contrato diferente.

A regra deve ser consistente no backend, faturamento, painel administrativo e relatórios.

### 5.4 Operação de inclusão de usuário

A operação de convite deve ser transacional e segura:

1. Autenticar o administrador solicitante.
2. Validar a membership e a permissão `members:invite` na organização.
3. Carregar a assinatura efetiva da organização raiz.
4. Verificar status da assinatura e entitlement `users.max_active`.
5. Contabilizar memberships que consomem assento e convites pendentes válidos.
6. Reservar o assento de forma atômica.
7. Criar convite com token aleatório, de uso único, armazenando somente hash do token.
8. Enviar convite por canal confiável.
9. Ao aceitar, verificar token, validade, organização, status e reserva.
10. Criar ou associar a identidade e ativar membership.
11. Registrar auditoria.

A checagem do limite e a reserva devem ocorrer em transação com bloqueio adequado ou mecanismo equivalente para evitar race condition. Duas requisições simultâneas não podem ultrapassar o limite.

Não realizar apenas `SELECT COUNT(*)` seguido de `INSERT` sem proteção concorrente.

### 5.5 Alteração de plano

- Upgrade pode aumentar o limite imediatamente, conforme regra de cobrança.
- Downgrade que reduza o limite abaixo do uso atual deve ser bloqueado ou entrar em estado de excesso com prazo de regularização definido pelo produto.
- Nunca remover usuários automaticamente e silenciosamente para satisfazer um downgrade.
- Em excesso, bloquear novas inclusões e convites; manter o acesso existente conforme política contratual.
- Suspensão por inadimplência deve possuir estados e prazos claros.
- O status de assinatura não deve ser inferido de um claim antigo do JWT.
- Eventos de billing devem ser idempotentes e autenticados.
- Alterações devem gerar auditoria e atualizar o cache de entitlements.

### 5.6 Plano e autorização são dimensões independentes

Para permitir uma ação, validar no mínimo:

```text
identidade autenticada
AND membership ativa na organização
AND acesso ao tenant/filial solicitado
AND permissão necessária
AND assinatura/entitlement permite o recurso
AND recurso pertence ao escopo autorizado
```

Uma role `ADMIN` não deve permitir ignorar o limite do plano, a menos que a regra de produto permita explicitamente.

O proprietário da organização pode administrar a assinatura, mas isso não significa que possa acessar recursos de outros tenants ou dados de outras empresas.

---

## 6. Keycloak: configuração e responsabilidades

### 6.1 Realm e organizações

Começar avaliando um realm dedicado ao ambiente/produto, com a funcionalidade Organizations habilitada para os casos B2B. Não criar automaticamente um realm por cliente.

Um realm por cliente aumenta o custo operacional de atualização, monitoramento, provisionamento e integração. Só adotar realms separados quando houver requisito real de isolamento regulatório, criptográfico, operacional ou de identidade.

A funcionalidade Organizations do Keycloak pode ajudar a representar organizações e membros B2B, mas **não substitui o modelo de organização, assinatura, matriz, filiais, limites e autorização de negócio da aplicação**.

A aplicação deve manter seu próprio registro de organização e sincronizar os dados estritamente necessários com o Keycloak. Definir claramente qual sistema é a fonte de verdade de cada atributo.

### 6.2 Identidade global e organizações

- Um usuário pode ser membro de várias organizações.
- A associação a uma organização não deve duplicar a identidade global.
- A remoção de uma membership não deve excluir a identidade global.
- Convites devem ser vinculados a uma organização e expirar.
- Não inferir associação empresarial apenas pelo domínio do e-mail.
- Domínio de e-mail pode ajudar no roteamento de login, mas não substitui convite, verificação e autorização.
- Evitar auto-provisionamento de administrador apenas por domínio de e-mail.

### 6.3 Configurações de segurança do Keycloak

- Habilitar TLS de ponta a ponta.
- Restringir o console administrativo à rede e aos operadores autorizados.
- Separar credenciais administrativas das credenciais de aplicação.
- Desabilitar fluxos OAuth que não serão utilizados.
- Não habilitar Direct Access Grants/password grant.
- Utilizar Authorization Code Flow com PKCE `S256` para aplicações públicas e, por padrão, também para clientes web confidenciais quando suportado.
- Configurar redirect URIs exatos; nunca usar curingas amplos em produção.
- Configurar Web Origins estritamente.
- Usar clientes separados para frontend web, mobile, backend e integrações.
- Não colocar `client_secret` em SPA ou aplicativo mobile.
- Rotacionar secrets de clientes confidenciais.
- Configurar MFA para administradores e contas privilegiadas.
- Configurar política de senha, proteção contra brute force e verificação de e-mail conforme risco.
- Configurar eventos de autenticação e administração e encaminhá-los para monitoramento.
- Proteger endpoints administrativos e APIs de administração.
- Manter banco de dados do Keycloak isolado da aplicação, com credenciais próprias.
- Fazer backup e testar restauração.
- Monitorar atualizações de segurança e CVEs do Keycloak.

### 6.4 Fluxos permitidos

- Web: Authorization Code + PKCE.
- SPA: Authorization Code + PKCE, preferencialmente com padrão BFF para reduzir exposição de tokens ao JavaScript.
- Mobile: Authorization Code + PKCE usando navegador do sistema e redirect URI/app link seguro.
- Comunicação serviço a serviço: Client Credentials, com scopes mínimos e credenciais rotacionáveis.
- SSO corporativo: OIDC ou SAML conforme provedor do cliente, via federação do Keycloak.
- Login social B2C: OIDC via provedores externos, com política segura de vinculação de contas.

Não implementar:
- Implicit Flow.
- Resource Owner Password Credentials / password grant.
- Login enviando senha do usuário diretamente às APIs de negócio.
- Tokens em query string ou URL.
- Redirect URI arbitrária recebida do frontend.
- Compartilhamento de um único client secret entre aplicações.

---

## 7. OAuth 2.0, OIDC e tokens

### 7.1 Access token

- Preferir access tokens curtos, por exemplo 5 a 10 minutos, ajustados ao risco.
- Restringir `aud` ao serviço destinatário.
- Validar assinatura, `iss`, `aud`, `exp`, `nbf` quando presente e algoritmo permitido.
- Não aceitar `alg=none`.
- Não selecionar algoritmo com base em entrada não confiável sem allowlist.
- Não confiar em claims sem validar assinatura e emissor.
- Não utilizar ID Token como access token.
- Não aceitar token emitido para outro ambiente.
- Não incluir informações pessoais ou sensíveis desnecessárias.
- Não incluir listas extensas de permissões ou memberships no token.
- Não incluir segredos, credenciais ou dados financeiros.

Claims conceituais, quando realmente necessárias:

```json
{
  "iss": "https://auth.example.com/realms/platform",
  "sub": "identity-provider-subject",
  "aud": ["orders-api"],
  "iat": 1796600000,
  "exp": 1796600600,
  "jti": "unique-token-id",
  "organization_id": "org-uuid",
  "tenant_id": "tenant-uuid",
  "membership_id": "membership-uuid",
  "scope": "orders:read orders:create"
}
```

O exemplo é ilustrativo. A aplicação deve seguir os nomes e formatos reais configurados no IdP.

### 7.2 Contexto B2B

O token pode representar um contexto empresarial selecionado, mas o backend deve validar se:

- O `sub` corresponde a uma identidade conhecida.
- A membership está ativa.
- A membership pertence à organização informada.
- O tenant pertence à organização.
- A pessoa tem acesso à filial/unidade solicitada.
- A organização está habilitada.
- A assinatura permite o recurso solicitado.

Não aceitar que o cliente troque `organization_id` ou `tenant_id` e mantenha o restante do token. Para mudar de organização, realizar fluxo de seleção/troca de contexto no backend ou novo fluxo de autorização que resulte em contexto validado.

### 7.3 Permissões e dados dinâmicos

Não usar o JWT como única fonte para dados que mudam frequentemente, como:

- Limite de usuários do plano.
- Status de pagamento.
- Suspensão da organização.
- Revogação de membership.
- Permissões recém-removidas.
- Limite de filiais.
- Recursos habilitados por assinatura.

Consultar a fonte de verdade ou cache invalidável para essas decisões. Claims podem ser usadas como contexto auxiliar, nunca como substituto da validação de autorização atual quando o risco exigir revogação imediata.

### 7.4 Refresh tokens

Preferir a gestão de refresh tokens pelo Keycloak.

- Habilitar rotação/reutilização controlada conforme recursos e configuração suportados.
- Aplicar expiração absoluta e por inatividade.
- Revogar sessões em eventos críticos.
- Vincular refresh token ao cliente autorizado.
- Não registrar refresh token em logs.
- Armazenar tokens em cookie `HttpOnly`, `Secure`, `SameSite` quando aplicável ao padrão BFF.
- Para SPA/mobile, seguir as recomendações específicas do fluxo e plataforma.
- Detectar reutilização/replay conforme os mecanismos do IdP.
- Não criar tabela duplicada de refresh tokens na aplicação sem necessidade arquitetural comprovada.

### 7.5 Chaves e JWKS

- A chave privada de assinatura deve permanecer no IdP ou em mecanismo seguro integrado.
- APIs devem validar tokens usando as chaves públicas do JWKS.
- Implementar cache de chaves com atualização segura.
- Suportar rotação de chave e período de sobreposição.
- Não copiar chave privada para microsserviços.
- Proteger backup e acesso administrativo às chaves.
- Considerar KMS/HSM conforme requisitos de risco e infraestrutura.

---

## 8. Spring Security nas APIs

Toda API protegida deve atuar como OAuth2 Resource Server, validando tokens emitidos pelo Keycloak.

Requisitos:

- Configurar `issuer-uri` ou `jwk-set-uri` confiável.
- Validar issuer e audience.
- Validar expiração e assinatura.
- Definir allowlist de algoritmos.
- Desabilitar sessões HTTP em APIs stateless quando não houver necessidade de sessão.
- Não desabilitar CSRF indiscriminadamente: a decisão depende de autenticação por bearer token ou cookie/sessão. Em BFF com cookie, manter proteção CSRF adequada.
- Configurar CORS com origens exatas, métodos e headers mínimos.
- Não utilizar `*` com credenciais.
- Proteger endpoints administrativos separadamente.
- Aplicar autorização por método e por recurso, além de regras de URL.
- Negar por padrão.
- Retornar `401` para ausência/invalidade de autenticação e `403` para identidade autenticada sem autorização.
- Não expor stack traces, detalhes internos ou existência de contas.

### 8.1 Validação de audience

Não basta validar apenas a assinatura e o issuer. Cada API deve confirmar que o token foi emitido para ela.

Exemplo conceitual de configuração:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://auth.example.com/realms/platform
```

Adicionar validador de audience específico para cada API. O nome exato da claim e a configuração devem refletir os tokens efetivamente emitidos.

### 8.2 Autorização por método

- Usar `@EnableMethodSecurity`.
- Utilizar `@PreAuthorize` para verificações de permissão.
- Preferir serviços de autorização explícitos para regras contextuais complexas.
- Não espalhar expressões SpEL complexas e duplicadas em controllers.
- Controllers devem delegar a autorização de domínio para serviços/policies.
- Testar todos os caminhos de acesso, inclusive acesso negado.

Exemplo conceitual:

```java
@PreAuthorize("@authorizationService.hasPermission(authentication, 'members:invite')")
public Invitation inviteMember(InviteMemberCommand command) {
    // O serviço ainda valida organização, plano, limite e escopo.
}
```

O método `hasPermission` não pode confiar em IDs fornecidos pelo cliente sem validar o contexto e a membership.

---

## 9. Autorização: RBAC + ABAC

Utilizar RBAC para papéis e permissões gerais, combinado com ABAC para contexto e atributos.

### 9.1 RBAC

Exemplos de roles por organização:

- `OWNER`
- `ORG_ADMIN`
- `MANAGER`
- `EMPLOYEE`
- `VIEWER`
- `BILLING_ADMIN`

Roles devem ser atribuídas por membership, não globalmente à pessoa.

### 9.2 Permissões

Utilizar permissões granulares e independentes do segmento:

```text
organization:read
organization:update

members:read
members:invite
members:update
members:remove

branches:read
branches:create
branches:update
branches:manage

subscription:read
subscription:manage

customers:read
customers:create
customers:update

products:read
products:create
products:update

orders:read
orders:create
orders:cancel

reports:read
audit:read
```

Módulos específicos podem adicionar permissões próprias:

```text
veterinary:appointments:read
veterinary:medical_records:read

bakery:inventory:manage
icecream:production:manage
```

O catálogo de permissões deve ser extensível e não deve pressupor que todos os clientes usam todos os módulos.

### 9.3 ABAC

Verificar atributos como:

- Organização atual.
- Tenant atual.
- Filial atual.
- Membership ativa.
- Papel do usuário.
- Proprietário do recurso.
- Status do recurso.
- Sensibilidade do dado.
- Entitlement do plano.
- Contexto da operação.

Exemplo: um funcionário pode consultar pedidos da filial à qual está associado, mas não os pedidos de outra filial.

### 9.4 Hierarquia de matriz e filiais

A hierarquia organizacional não deve conceder acesso automaticamente a todos os dados.

- Um administrador da matriz pode receber acesso a todas as filiais se uma permissão explícita conceder isso.
- Um gerente de filial deve permanecer limitado à sua unidade.
- A role `OWNER` não deve ser interpretada como acesso universal fora da organização.
- O escopo de filiais deve ser verificável em cada operação.
- Acesso consolidado entre filiais deve ser uma permissão própria.

---

## 10. Isolamento multi-tenant

Esta seção é crítica. Uma falha de isolamento pode expor dados de uma empresa para outra.

### 10.1 Regras gerais

- Toda tabela de negócio tenant-scoped deve possuir referência explícita ao tenant ou organização adequada.
- O tenant deve ser resolvido no backend a partir de contexto autenticado e membership validada.
- Nunca utilizar somente o `tenant_id` enviado em header, query string ou body como prova de autorização.
- Todas as consultas, atualizações, exclusões e exportações devem aplicar o escopo correto.
- Verificar ownership antes de retornar recursos por ID.
- Evitar endpoints que busquem registros globalmente e só depois filtrem no Java.
- Cache deve incluir o tenant no namespace/chave.
- Arquivos devem ser isolados por tenant e autorizados antes de download/upload.
- Jobs assíncronos devem carregar e validar o contexto de tenant explicitamente.
- Eventos de fila devem conter identificadores de escopo e ser validados pelo consumidor.
- Logs e traces devem permitir correlação sem vazar dados sensíveis.

### 10.2 PostgreSQL

Considerar Row-Level Security (RLS) como camada adicional de defesa, especialmente para tabelas de alto risco.

RLS não substitui autorização da aplicação. Ao utilizar RLS:

- Definir políticas `USING` e `WITH CHECK`.
- Configurar contexto de tenant de forma segura por transação.
- Usar `SET LOCAL` ou mecanismo transacional equivalente para evitar vazamento de contexto entre conexões do pool.
- Nunca permitir que o cliente final execute SQL ou defina livremente a variável de tenant.
- Não executar a aplicação com superuser ou proprietário de tabela que ignore RLS.
- Avaliar `FORCE ROW LEVEL SECURITY`.
- Testar conexão reutilizada pelo pool para garantir que o tenant anterior não permaneça.
- Criar testes de isolamento cruzado.

### 10.3 Redis e cache

- Incluir organização/tenant em toda chave tenant-scoped.
- Nunca reutilizar cache de um tenant para outro.
- Evitar armazenar tokens, senhas ou segredos no cache.
- Definir TTL e invalidação.
- Não confiar em dados de autorização armazenados indefinidamente.
- Proteger Redis com autenticação, rede privada, TLS quando aplicável e ACLs.
- Não expor Redis à internet.

---

## 11. Autenticação B2C e B2B

### 11.1 B2C

- Cadastro público controlado por políticas antiabuso.
- Verificação de e-mail ou telefone conforme o risco e o fluxo.
- MFA opcional ou adaptativo para consumidores, com exigência em operações de maior risco.
- Login social por OIDC quando necessário.
- Vinculação de identidades externas somente após prova de controle de ambas as contas.
- Recuperação de conta com fluxo seguro e mensagens que não permitam enumeração.
- Dados e consentimentos separados por finalidade e contexto comercial.
- Um consumidor não ganha membership B2B por comprar ou interagir com uma empresa.

### 11.2 B2B

- Organização criada por fluxo comercial/administração controlado.
- Primeiro proprietário definido por convite ou onboarding verificado.
- Convites com token aleatório de uso único, validade curta e armazenamento somente do hash.
- O convidado autentica ou cria uma identidade global.
- Se já existir identidade com o mesmo provedor e `sub`, associar a membership sem duplicar a conta.
- Administradores podem convidar membros conforme `members:invite` e limite de plano.
- Alterações de role e escopo exigem autorização e auditoria.
- Revogar membership deve invalidar o acesso empresarial imediatamente ou dentro do SLA de revogação definido.
- Administradores da empresa não podem consultar ou redefinir a senha de outros usuários.
- Administradores não devem poder elevar a própria role sem autorização independente.

### 11.3 Seleção de organização

Após login, se o usuário possuir mais de uma membership, a aplicação pode apresentar seletor de organização.

Ao selecionar:

1. Backend recebe a organização solicitada.
2. Busca membership pelo usuário autenticado e organização.
3. Verifica status da organização e membership.
4. Resolve tenant e escopos de filial autorizados.
5. Verifica se o contexto é válido.
6. Cria contexto de aplicação ou inicia fluxo de token/contexto apropriado.
7. Todas as APIs subsequentes revalidam o escopo.

A seleção visual no frontend nunca constitui autorização.

---

## 12. MFA, senhas e recuperação de conta

### 12.1 MFA

Exigir MFA para:

- Administradores do SaaS.
- Administradores do Keycloak.
- Proprietários e administradores de organizações, preferencialmente.
- Operações de alto risco.
- Acesso a configurações de segurança e cobrança.

Métodos preferidos:

1. WebAuthn/passkeys ou chaves FIDO2.
2. TOTP como alternativa amplamente compatível.
3. Códigos de recuperação de uso único, armazenados de forma protegida.

SMS deve ser tratado como método de menor garantia e não como fator preferencial para contas privilegiadas.

### 12.2 Senhas

Se o Keycloak gerenciar credenciais, manter a senha exclusivamente nele.

Se houver um requisito excepcional de autenticação própria:

- Utilizar Argon2id com parâmetros calibrados para o ambiente.
- Salt único por senha.
- Nunca armazenar senha em texto puro.
- Nunca utilizar SHA-256 simples, MD5 ou SHA-1 para hash de senha.
- Nunca criar algoritmo próprio.
- Comparar hashes por biblioteca consolidada.
- Aplicar política de senha e proteção contra tentativas automatizadas.
- Não exigir troca periódica sem evidência de comprometimento; exigir troca em caso de suspeita ou incidente.

### 12.3 Recuperação de conta

- Resposta genérica para não revelar se o e-mail existe.
- Token aleatório criptograficamente seguro.
- Token de uso único, armazenado como hash e com expiração curta.
- Invalidar token após uso.
- Não enviar senha atual ou senha temporária por e-mail.
- Notificar o usuário sobre alteração de credencial.
- Revogar sessões conforme política de risco.
- Aplicar rate limit e proteção contra abuso.
- Não permitir que administrador B2B redefina a senha de outro membro.

---

## 13. Cookies, navegador, CORS e frontend

Preferir o padrão Backend for Frontend (BFF) para aplicações web quando a arquitetura permitir.

### 13.1 BFF

- O navegador mantém cookie de sessão `HttpOnly`, `Secure` e `SameSite` adequado.
- Access token e refresh token ficam no backend/BFF, não em `localStorage`.
- O BFF realiza chamadas às APIs com token apropriado.
- Implementar proteção CSRF para operações autenticadas por cookie.
- Não expor tokens em URLs, logs, analytics ou mensagens de erro.

### 13.2 SPA sem BFF

Se uma SPA precisar falar diretamente com o IdP e APIs:

- Authorization Code + PKCE `S256`.
- Não armazenar tokens persistentes em `localStorage` quando houver alternativa mais segura.
- Manter tokens em memória quando possível.
- Tratar XSS como risco prioritário.
- Não incluir client secret no bundle.
- Definir CORS estrito.
- Restringir redirect URIs.
- Evitar dependências JavaScript desnecessárias.

### 13.3 CORS

- Permitir apenas origens cadastradas e verificadas.
- Não refletir qualquer `Origin`.
- Não combinar `Access-Control-Allow-Origin: *` com credenciais.
- Limitar métodos e headers.
- CORS não é mecanismo de autenticação ou autorização.
- Validar também CSRF quando cookies forem utilizados.

---

## 14. Rate limiting e proteção contra abuso

Implementar rate limiting distribuído com Redis ou mecanismo equivalente.

Aplicar limites separados para:

- Login por IP e identificador normalizado.
- Recuperação de senha.
- Verificação de código MFA.
- Cadastro público.
- Envio e reenvio de convites.
- Endpoint de token.
- Seleção/troca de organização.
- Operações administrativas sensíveis.
- APIs públicas B2C.

Requisitos:

- Não depender apenas do IP: usuários podem compartilhar NAT.
- Considerar IP, conta, dispositivo, client e endpoint.
- Aplicar backoff progressivo e respostas controladas.
- Evitar bloqueio permanente fácil de explorar para negar serviço a terceiros.
- Alertar sobre padrões de credential stuffing.
- Configurar limites distintos para clientes confiáveis e públicos.
- Proteger endpoints de alto custo contra abuso.

---

## 15. Auditoria e observabilidade

Registrar eventos relevantes de segurança:

- Login bem-sucedido e malsucedido.
- MFA habilitado, desabilitado ou alterado.
- Recuperação e alteração de senha.
- Criação, convite, ativação, suspensão e revogação de membership.
- Alteração de roles e permissões.
- Alteração de escopo de filiais.
- Mudança de plano e entitlements.
- Acesso administrativo.
- Alteração de domínio ou SSO.
- Revogação de sessões.
- Tentativas de acesso cruzado entre tenants.
- Falhas de validação de token.

Cada evento deve conter, quando disponível:

- `event_id`.
- Timestamp UTC.
- Ator (`user_id` ou client).
- Organização e tenant envolvidos.
- Tipo de evento.
- Resultado.
- IP e user-agent tratados conforme política de privacidade.
- Correlation/trace ID.
- Motivo/código seguro.

Nunca registrar:

- Senhas.
- Access tokens.
- Refresh tokens.
- Authorization codes.
- Client secrets.
- Chaves privadas.
- Códigos TOTP ou recuperação.
- Dados completos de cartão.
- Dados pessoais sem necessidade.

Logs de auditoria devem ser protegidos contra alteração não autorizada e possuir política de retenção.

---

## 16. Gestão de segredos e infraestrutura

- Segredos de produção devem ficar em AWS Secrets Manager, AWS KMS ou HashiCorp Vault, conforme infraestrutura.
- Não armazenar secrets no Git, Dockerfile, imagem ou arquivo `.env` versionado.
- Utilizar identidade de workload/role sempre que possível, em vez de credenciais estáticas.
- Separar credenciais por ambiente e serviço.
- Rotacionar secrets e documentar o procedimento.
- Restringir acesso administrativo por MFA e princípio do menor privilégio.
- Banco de dados do Keycloak e banco de dados da aplicação devem ter usuários e permissões distintos.
- Aplicação não deve conectar como superuser.
- Redis, PostgreSQL e consoles administrativos não devem ser expostos diretamente à internet.
- Exigir TLS entre componentes em redes não confiáveis.
- Fazer backups criptografados e testar restauração periodicamente.
- Definir RPO/RTO e plano de resposta a incidentes.
- Fixar imagens por versão e, preferencialmente, digest.
- Executar containers sem root, com filesystem somente leitura quando possível e capabilities mínimas.

---

## 17. LGPD e privacidade

O projeto deve considerar a LGPD desde o desenho.

- Definir controlador, operador e responsabilidades contratuais.
- Coletar apenas dados necessários.
- Definir finalidade e base legal por tratamento.
- Separar consentimento de marketing de consentimentos necessários ao serviço.
- Permitir correção e atendimento aos direitos dos titulares.
- Definir retenção e descarte seguro.
- Não armazenar dados pessoais sensíveis em claims JWT sem necessidade.
- Não utilizar logs como banco de dados de informações pessoais.
- Restringir acesso interno a dados pessoais.
- Registrar acesso administrativo a dados sensíveis.
- Planejar exportação e exclusão conforme obrigações legais e retenção aplicável.
- Não apagar registros de auditoria ou documentos que precisem ser retidos por obrigação legal sem avaliação apropriada.
- Avaliar transferência internacional e contratos com fornecedores.

A aplicação não deve presumir que todos os segmentos comerciais tratam os mesmos dados. Dados de saúde animal, por exemplo, exigem classificação e controles próprios, ainda que não sejam automaticamente dados pessoais sensíveis de pessoa natural nos mesmos termos da LGPD.

---

## 18. Testes de segurança obrigatórios

Nenhuma funcionalidade de autenticação, autorização, membership, plano ou tenant deve ser considerada pronta sem testes.

### 18.1 Testes de autenticação

- Token expirado é rejeitado.
- Token com assinatura inválida é rejeitado.
- Token com issuer incorreto é rejeitado.
- Token com audience incorreta é rejeitado.
- Token de outro ambiente é rejeitado.
- ID Token não é aceito como access token.
- Token sem claims obrigatórias é rejeitado.
- Algoritmo não permitido é rejeitado.
- Chave rotacionada continua funcionando no período de sobreposição.
- Logout/revogação segue o SLA definido.

### 18.2 Testes B2B e multi-tenant

- Usuário da Organização A não acessa dados da Organização B.
- Usuário da Filial A não acessa dados da Filial B sem permissão.
- Trocar `organization_id` no body/header não concede acesso.
- Trocar `tenant_id` não concede acesso.
- ID de recurso de outro tenant retorna negação sem revelar dados.
- Remover membership revoga acesso.
- Suspender organização bloqueia operações conforme política.
- Usuário pode pertencer a várias organizações sem compartilhar roles.
- Usuário B2C não recebe acesso B2B automaticamente.
- Cache não mistura dados entre tenants.
- Jobs e consumidores de fila respeitam o tenant.

### 18.3 Testes de plano e assentos

- Organização no limite não pode convidar novo membro.
- Organização abaixo do limite pode convidar.
- Convite pendente reserva assento conforme regra definida.
- Convite expirado libera reserva.
- Aceitar convite consome o assento reservado sem dupla contagem.
- Duas requisições concorrentes não ultrapassam o limite.
- Usuário em várias filiais da mesma organização conta uma vez.
- Mesmo usuário em organizações distintas conta uma vez em cada organização.
- Upgrade atualiza o limite.
- Downgrade com excesso segue a política sem remover usuários silenciosamente.
- Suspensão da assinatura bloqueia recursos pagos conforme política.
- Role administrativa não ignora entitlement.
- Evento de billing duplicado não duplica efeito.

### 18.4 Testes de abuso e web

- Brute force é limitado.
- Recuperação não permite enumeração de usuários.
- Convite não pode ser reutilizado.
- Redirect URI arbitrária é rejeitada.
- CORS de origem não autorizada é rejeitado.
- CSRF é bloqueado em fluxos por cookie.
- XSS não deve conseguir ler tokens protegidos por HttpOnly.
- Rate limit funciona em múltiplas instâncias.
- Dados sensíveis não aparecem em logs.

### 18.5 Testes de concorrência

Utilizar Testcontainers e testes concorrentes para:

- Reserva de assentos.
- Aceitação simultânea de convite.
- Alteração de plano.
- Revogação de membership.
- Atualização de roles.
- Invalidação de cache.

---

## 19. Estratégia de implementação por fases

### Fase 1 — Fundação de identidade

- Subir Keycloak com banco próprio.
- Configurar realm, clientes, OIDC e JWKS.
- Configurar Authorization Code + PKCE.
- Configurar MFA para contas privilegiadas.
- Integrar Spring Security Resource Server.
- Validar issuer, audience, assinatura e expiração.
- Criar `users` e `identity_links`.
- Criar testes de token inválido e válido.

**Critério de aceite:** APIs rejeitam tokens inválidos e aceitam somente tokens emitidos pelo IdP correto e destinados à API.

### Fase 2 — B2B, organizações e memberships

- Criar organizações e matriz.
- Criar filiais e tenants.
- Criar memberships.
- Implementar convites.
- Implementar seleção de organização.
- Implementar roles e permissões por membership.
- Integrar Organizations do Keycloak quando apropriado.
- Criar auditoria.

**Critério de aceite:** uma identidade pode participar de várias organizações com roles e escopos independentes.

### Fase 3 — Planos e limite de usuários

- Criar catálogo de planos e versões.
- Criar assinaturas.
- Criar entitlements.
- Implementar reserva transacional de assentos.
- Implementar upgrade, downgrade, suspensão e período de tolerância.
- Criar testes concorrentes.
- Integrar billing por eventos idempotentes.

**Critério de aceite:** nenhum fluxo permite ultrapassar o limite contratado por concorrência ou manipulação do cliente.

### Fase 4 — B2C e whitelabel

- Implementar perfil B2C.
- Implementar login social, se necessário.
- Implementar associação segura de identidades.
- Configurar temas e identidade visual por organização.
- Configurar domínio customizado com validação de propriedade.
- Implementar SSO corporativo como recurso contratado.
- Garantir isolamento de configurações e branding.

**Critério de aceite:** identidade B2C e B2B coexistem sem duplicação ou concessão indevida de privilégios.

### Fase 5 — Hardening e produção

- Revisão OWASP ASVS.
- Testes de isolamento multi-tenant.
- Testes de invasão autorizados.
- Rate limiting distribuído.
- Observabilidade e alertas.
- Gestão/rotação de chaves e secrets.
- Backup e restauração.
- Runbooks de incidente.
- Revisão LGPD.
- Pipeline de segurança e atualização de dependências.

**Critério de aceite:** checklist de produção aprovado, sem vulnerabilidades críticas/altas não tratadas e com procedimentos de resposta testados.

---

## 20. Regras específicas para o agente de desenvolvimento

O agente que implementar ou alterar o projeto deve obedecer às instruções abaixo em toda tarefa.

### 20.1 Antes de alterar código

1. Inspecionar a estrutura existente do projeto.
2. Identificar versão real do Java, Spring Boot, Spring Security e Keycloak.
3. Ler configurações de segurança atuais.
4. Identificar entidades e migrations existentes.
5. Identificar os fluxos B2B, B2C, tenant, matriz, filial e plano já implementados.
6. Não substituir arquitetura existente sem explicar a necessidade.
7. Não presumir que uma feature do Keycloak esteja habilitada apenas por existir na documentação.

### 20.2 Durante a implementação

- Preferir soluções nativas e mantidas do Spring Security e Keycloak.
- Não criar criptografia ou protocolo próprio.
- Não criar endpoints de login que recebam senha se o Keycloak for o IdP.
- Não armazenar senha, access token ou refresh token no banco de aplicação.
- Não confiar em claims, headers ou parâmetros sem validação.
- Não misturar plano, role, permissão, organização e tenant.
- Não criar role por plano.
- Não permitir que o frontend determine seu próprio limite de usuários.
- Não executar consulta tenant-scoped sem filtro de escopo.
- Não reutilizar cache entre tenants.
- Não criar acesso administrativo global para resolver problemas de autorização.
- Não adicionar dependência sem justificar manutenção, risco e necessidade.
- Não registrar segredos ou tokens.
- Não desabilitar CSRF/CORS/validações para fazer testes passarem.
- Não implementar fallback que transforme falha de autorização em acesso permitido.
- Utilizar transações e controle de concorrência para limite de assentos.
- Utilizar migrations Liquibase reversíveis quando possível e compatíveis com deploy gradual.
- Manter compatibilidade de API e versionamento de eventos.
- Escrever testes positivos e negativos.

### 20.3 Ao concluir uma tarefa

O agente deve informar:

1. O que foi implementado.
2. Quais componentes e arquivos foram alterados.
3. Quais decisões de segurança foram aplicadas.
4. Quais testes foram executados e seus resultados.
5. Quais riscos ou pendências permanecem.
6. Se houve mudança de schema, quais migrations foram criadas.
7. Se a alteração afeta Keycloak, quais configurações devem ser aplicadas por ambiente.
8. Se a mudança afeta planos, assentos ou memberships, como foi preservada a consistência transacional.

### 20.4 Condições para interromper e pedir confirmação

O agente deve parar e solicitar decisão humana quando:

- A tarefa exigir reduzir uma proteção de segurança.
- Houver conflito entre requisitos de negócio e isolamento de tenant.
- Uma mudança puder excluir identidades, memberships ou dados de clientes.
- Um downgrade puder bloquear ou remover usuários existentes.
- Houver necessidade de alterar fluxo OAuth, chaves de assinatura ou política MFA em produção.
- Não estiver claro quem é a fonte de verdade de organização, plano ou identidade.
- A implementação exigir armazenar credenciais ou segredos.
- A versão ou capacidade do Keycloak não estiver confirmada.
- A mudança tiver impacto regulatório ou de retenção de dados.

---

## 21. Checklist de revisão de Pull Request

Antes de aprovar qualquer PR relacionado à identidade, autenticação, autorização ou multi-tenancy, verificar:

- [ ] A identidade é independente da organização?
- [ ] Membership é validada no contexto correto?
- [ ] A role é específica da organização?
- [ ] O tenant/filial é validado no backend?
- [ ] O plano é consultado como entitlement, não como role?
- [ ] O limite de usuários é verificado de forma concorrente e transacional?
- [ ] Convites possuem expiração, uso único e token armazenado como hash?
- [ ] Tokens têm issuer, audience, assinatura e expiração validados?
- [ ] A API rejeita token destinado a outro serviço?
- [ ] Não há segredo no frontend, Git, logs ou resposta HTTP?
- [ ] Não há token em URL ou armazenamento inseguro?
- [ ] CORS e CSRF foram configurados de acordo com o mecanismo de sessão?
- [ ] Consultas e caches são tenant-aware?
- [ ] A operação gera auditoria sem dados sensíveis?
- [ ] Existem testes de acesso negado e isolamento cruzado?
- [ ] As dependências estão suportadas e sem CVEs críticas/altas conhecidas?
- [ ] A documentação e migrations foram atualizadas?

---

## 22. Decisões arquiteturais finais

Para este produto, adotar como padrão:

1. **Keycloak** como provedor central de identidade.
2. **Spring Boot + Spring Security Resource Server** nas APIs de negócio.
3. **OAuth 2.0 + OIDC**, Authorization Code + PKCE para usuários.
4. **Client Credentials** para comunicação serviço a serviço, com escopos mínimos.
5. **PostgreSQL** como fonte de verdade de organizações, memberships, planos e entitlements.
6. **Redis** para rate limiting e cache invalidável, nunca como fonte única de autorização.
7. **Uma identidade global por pessoa**, associada a múltiplas memberships.
8. **Assinatura vinculada à organização raiz/matriz**, com filiais herdando entitlements por padrão.
9. **Limite de usuários como entitlement**, aplicado por transação e controle de concorrência.
10. **RBAC + ABAC**, com permissões por membership e escopo de tenant/filial.
11. **JWT curto e audience-restricted**, sem excesso de dados ou permissões dinâmicas.
12. **Refresh token gerenciado pelo IdP**, com rotação/replay protection conforme suporte.
13. **Auditoria, MFA, rate limiting, gestão de segredos e testes de isolamento** como requisitos de produção.

### Regra de ouro

> Uma identidade autentica a pessoa. Uma membership determina em qual organização ela atua. O contexto de tenant/filial determina quais dados ela pode alcançar. A role e as permissões determinam quais operações ela pode executar. O plano determina quais recursos a organização contratou e quantos usuários pode manter. Nenhum desses conceitos deve substituir ou presumir os demais.

---

## 23. Referências oficiais

As referências abaixo devem ser consultadas durante implementação e atualização de versões. Sempre verificar a documentação correspondente à versão efetivamente utilizada no projeto.

- [Keycloak Server Administration Guide — Organizations](https://www.keycloak.org/docs/latest/server_admin/)
- [Spring Security — OAuth2 Resource Server JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)
- [Spring Authorization Server](https://docs.spring.io/spring-authorization-server/reference/)
- [RFC 9700 — OAuth 2.0 Security Best Current Practice](https://www.rfc-editor.org/rfc/rfc9700.html)
- [OpenID Connect Core](https://openid.net/specs/openid-connect-core-1_0.html)
- [OWASP Application Security Verification Standard](https://owasp.org/www-project-application-security-verification-standard/)
- [OWASP Multi-Tenant Security Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Multi_Tenant_Security_Cheat_Sheet.html)
- [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [OWASP Authentication Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html)
- [PostgreSQL Row Security Policies](https://www.postgresql.org/docs/current/ddl-rowsecurity.html)

---

**Fim do documento.**
