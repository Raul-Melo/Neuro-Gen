# Neuro-Gen — Manual de Integração e Operação

> **Versão:** v3  |  **Stack:** Spring Boot 3.3.5 · Java 21 · PostgreSQL 16
>
> **Backend em produção:** `https://neuro-gen-api-9m0v.onrender.com`  
> **Health:** `https://neuro-gen-api-9m0v.onrender.com/actuator/health`

---

## Sumário

1. [URLs de produção e frontend](#urls-de-produção-e-frontend)
2. [Pré-requisitos](#pré-requisitos)
3. [Iniciar com Docker (modo dev)](#iniciar-com-docker-modo-dev)
4. [Iniciar com Docker (modo completo)](#iniciar-com-docker-modo-completo)
5. [Iniciar localmente (sem Docker)](#iniciar-localmente-sem-docker)
6. [Executar os testes](#executar-os-testes)
7. [Variáveis de ambiente](#variáveis-de-ambiente)
8. [CORS — integração com frontend](#cors--integração-com-frontend)
9. [Endpoints por módulo](#endpoints-por-módulo)
10. [Fluxo de autenticação](#fluxo-de-autenticação)
11. [Auditoria](#auditoria)

---

## URLs de produção e frontend

| Ambiente | URL |
|----------|-----|
| **Backend (Render)** | `https://neuro-gen-api-9m0v.onrender.com` |
| **Health check** | `https://neuro-gen-api-9m0v.onrender.com/actuator/health` |
| **JWKS (OAuth2)** | `https://neuro-gen-api-9m0v.onrender.com/oauth2/jwks` |
| **Swagger UI** | Desabilitado em produção (retorna 404) |
| **Frontend (Vercel)** | a definir — configure após o deploy na Vercel |

> **Cold start:** o plano gratuito do Render hiberna após 15 min sem tráfego. A primeira requisição pode levar até 60 s. Acesse o health check antes de demonstrar.

### Configurar o frontend na Vercel

1. No projeto frontend, adicione a variável de ambiente:
   ```
   VITE_API_URL=https://neuro-gen-api-9m0v.onrender.com
   ```
   (ou `NEXT_PUBLIC_API_URL` se usar Next.js)

2. No painel do Render, atualize `NEUROGEN_CORS_ALLOWED_ORIGINS` com a URL atribuída pela Vercel:
   ```
   https://<seu-projeto>.vercel.app
   ```
   Múltiplos domínios: separar por vírgula sem espaços.

3. O Render reinicia automaticamente após salvar a variável — aguarde ~30 s.

### Verificar o CORS

```bash
curl -I -X OPTIONS https://neuro-gen-api-9m0v.onrender.com/api/v1/auth/login \
  -H "Origin: https://<seu-projeto>.vercel.app" \
  -H "Access-Control-Request-Method: POST"
# Esperado: Access-Control-Allow-Origin: https://<seu-projeto>.vercel.app
```

---

## Pré-requisitos

| Ferramenta | Versão mínima | Observação |
|---|---|---|
| Docker Desktop | 4.x | Deve estar rodando antes de qualquer `docker compose` |
| Java (JDK) | 21 | Só necessário para rodar sem Docker |
| Maven | 3.9 (wrapper incluído) | Use `.\mvnw` (Windows) ou `./mvnw` (Linux/Mac) |

> **Conflito de porta no Windows:** se você tiver o PostgreSQL instalado localmente (serviço `postgresql-x64-*`), ele já ocupa a porta 5432. O Docker do Neuro-Gen usa a porta **5433** justamente para evitar esse conflito.

---

## Iniciar com Docker (modo dev)

Este modo sobe **apenas o banco** (PostgreSQL + pgAdmin). A aplicação roda na sua máquina com `.\mvnw spring-boot:run`, o que permite hot-reload e debug.

```powershell
# 1. Sobe o postgres e o pgAdmin
docker compose up -d

# 2. Verifica o status (aguarda "healthy")
docker compose ps

# 3. Roda a aplicação localmente (Flyway aplica as migrations automaticamente)
.\mvnw spring-boot:run
```

Serviços disponíveis após a inicialização:

| Serviço | URL | Observação |
|---|---|---|
| API | http://localhost:8080 | Backend Spring Boot |
| Swagger UI | http://localhost:8080/swagger-ui.html | Documentação interativa |
| pgAdmin | http://localhost:5050 | Interface do banco |
| PostgreSQL | localhost:**5433** | Porta 5433 (5432 pode estar ocupada) |

**Login pgAdmin:** `admin@admin.com` / valor de `PGADMIN_PASSWORD` (padrão `admin` em dev)

**Conexão no pgAdmin (adicionar servidor):**
- Host: `postgres` (dentro da rede Docker) ou `localhost` (da máquina host)
- Porta: `5432` (dentro do Docker) / `5433` (da máquina host)
- Banco: `neurogen`
- Usuário: `neurogen`
- Senha: `secret`

---

## Iniciar com Docker (modo completo)

Este modo constrói a imagem Docker da aplicação e sobe tudo junto. Ideal para validar o build de produção localmente.

```powershell
# 1. Copie e preencha o .env
cp .env.example .env
# Edite .env e defina SENSITIVE_DATA_KEY com 64 chars hex

# 2. Sobe tudo (build + postgres + pgadmin + app)
docker compose -f docker-compose.full.yml --env-file .env up --build -d

# 3. Acompanhe os logs da aplicação
docker compose -f docker-compose.full.yml logs -f app

# 4. Para parar tudo
docker compose -f docker-compose.full.yml down
```

> **SENSITIVE_DATA_KEY** é obrigatória no modo completo. Gere uma com:
> ```powershell
> # Windows PowerShell:
> -join ((1..32) | ForEach-Object { '{0:x2}' -f (Get-Random -Max 256) })
> # Linux/Mac:
> openssl rand -hex 32
> ```

---

## Iniciar localmente (sem Docker)

Requer PostgreSQL 16 rodando localmente com as credenciais do `application.yml` (`neurogen`/`secret`/`neurogen`) na porta `5433`.

```powershell
# Compilar sem testes
.\mvnw clean package -DskipTests

# Rodar
.\mvnw spring-boot:run
```

---

## Executar os testes

### Suite completa

```powershell
.\mvnw test
```

Resultado esperado: **125 testes, 0 falhas, 0 erros** em 28 classes de teste.

### Por classe

```powershell
.\mvnw test -Dtest=AuthControllerTest
.\mvnw test -Dtest=AuthenticationUseCaseTest
.\mvnw test -Dtest=RegistrationUseCaseTest
.\mvnw test -Dtest=TaskUseCaseTest
.\mvnw test -Dtest=NeuroGenIntegrationTest
```

### Por método

```powershell
.\mvnw test -Dtest=AuthControllerTest#loginInvalidCredentialsReturns401
```

### Cobertura por módulo

| Classe | Tipo | Testes |
|---|---|---|
| `EmailTest` | Domínio — shared | 3 |
| `AesGcmCipherTest` | Segurança — shared | 10 |
| `GlobalExceptionHandlerTest` | API — shared | 7 |
| `PasswordTest` | Domínio — identity | 3 |
| `UserTest` | Domínio — identity | 4 |
| `RegistrationUseCaseTest` | Aplicação — identity | 2 |
| `AuthenticationUseCaseTest` | Aplicação — identity | 4 |
| `AuthControllerTest` | API — identity | 3 |
| `SupportLinkTest` | Domínio — link | 6 |
| `TimeRangeTest` | Domínio — agenda | 2 |
| `EventTest` | Domínio — agenda | 8 |
| `TaskTest` (Criacao + Transicoes) | Domínio — agenda | 16 |
| `TaskUseCaseTest` | Aplicação — agenda | 9 |
| `FocusSessionTest` | Domínio — focus | 4 |
| `MoodScoreTest` | Domínio — emotional | 2 |
| `EncryptedPayloadTest` | Domínio — vault | 3 |
| `MasterKeyMetaTest` | Domínio — vault | 2 |
| `NotificationChannelTest` | Domínio — notification | 6 |
| `ReminderDispatchServiceTest` | Aplicação — notification | 5 |
| `NotificationUseCaseTest` | Aplicação — notification | 5 |
| `SearchUseCaseTest` | Aplicação — agenda | 4 |
| `FocusMetricsTest` | Aplicação — focus | 2 |
| `EmotionalExportTest` | Aplicação — emotional | 3 |
| `RateLimiterTest` | Segurança — shared | 4 |
| `AuthorizationServerConfigTest` | Config — shared | 3 |
| `SecurityConfigCorsTest` | Config — shared | 2 |
| `DevControllerProfileTest` | API — identity | 1 |
| `NeuroGenIntegrationTest` | Integração (Testcontainers) | 2 |
| **Total** | | **125** |

> **Teste de integração:** o `NeuroGenIntegrationTest` usa **Testcontainers** — sobe um PostgreSQL 16 real, aplica todas as migrations Flyway e valida que contas `APOIO` recebem 403 no Cofre e a tentativa é registrada na auditoria. Requer Docker rodando.

### Testes manuais com curl

Ver os arquivos de integração de cada módulo nesta pasta:

- [api-identity.md](api-identity.md) — Autenticação e perfil
- [api-link.md](api-link.md) — Vínculo Titular/Apoio
- [api-vault.md](api-vault.md) — Cofre zero-knowledge
- [api-agenda.md](api-agenda.md) — Eventos e Tarefas
- [api-focus.md](api-focus.md) — Sessões de foco
- [api-emotional.md](api-emotional.md) — Regulação emocional
- [api-notifications.md](api-notifications.md) — Central de notificações e canais (EPIC-03)
- [api-audit.md](api-audit.md) — Auditoria imutável (consulta e referência)

### Swagger UI

Com a aplicação no ar: http://localhost:8080/swagger-ui.html

Clique em **Authorize** (canto superior direito) e informe o access token no formato `Bearer <token>` para testar endpoints protegidos diretamente pelo browser.

---

## Variáveis de ambiente

| Variável | Padrão (dev) | Descrição |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | Carrega `application-dev.yml`. Use `prod` em produção |
| `DB_HOST` | `localhost` | Host do PostgreSQL |
| `DB_PORT` | `5432` | Porta interna Docker (5433 na máquina host) |
| `DB_NAME` | `neurogen` | Nome do banco |
| `DB_USERNAME` | `neurogen` | Usuário do banco |
| `DB_PASSWORD` | `secret` | Senha do banco |
| `DB_POOL_SIZE` | `5` (prod) / `10` (dev) | Tamanho do pool Hikari core |
| `VAULT_DB_URL` | _(mesmo banco)_ | URL do banco do Vault (isolamento físico em prod) |
| `VAULT_DB_USERNAME` | _(mesmo usuário)_ | Usuário Vault |
| `VAULT_DB_PASSWORD` | _(mesma senha)_ | Senha Vault |
| `VAULT_DB_POOL_SIZE` | `2` (prod) / `5` (dev) | Tamanho pool Vault |
| `SENSITIVE_DATA_KEY` | _(somente dev)_ | Chave AES-256 hex 64 chars — **OBRIGATÓRIA em prod** (gerado pelo Render via `generateValue`) |
| `JWT_PRIVATE_KEY` | _(em `application-dev.yml`)_ | Chave RSA privada PKCS8 Base64 — **OBRIGATÓRIA em prod** (preencher no painel do Render) |
| `JWT_PUBLIC_KEY` | _(em `application-dev.yml`)_ | Chave RSA pública X.509 Base64 — **OBRIGATÓRIA em prod** (preencher no painel do Render) |
| `NEUROGEN_CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origens do frontend (CSV). **OBRIGATÓRIA em prod** — preencher com a URL da Vercel |
| `PORT` | `8080` | Porta HTTP (Render injeta automaticamente) |

---

## CORS — integração com frontend

| Ambiente | Como configurar |
|----------|----------------|
| **Dev local** | `application.yml` → `neurogen.cors.allowed-origins` (lista YAML) |
| **Produção (Render)** | Variável `NEUROGEN_CORS_ALLOWED_ORIGINS` no painel do Render (CSV, sem espaços) |

Origens permitidas em desenvolvimento (padrão):
```
http://localhost:3000   # Next.js / Create React App
http://localhost:5173   # Vite
```

Headers permitidos nas requisições: `Authorization`, `Content-Type`, `X-Requested-With`, `X-Vault-Session`.  
Headers expostos nas respostas: `Authorization`, `X-Vault-Session`.

Para adicionar origens em dev, edite `application.yml`:

```yaml
neurogen:
  cors:
    allowed-origins:
      - http://localhost:3000
      - http://localhost:5173
      - https://preview.vercel.app
```

Em produção, `NEUROGEN_CORS_ALLOWED_ORIGINS` aceita CSV de origens. Exemplo com frontend na Vercel:
```
NEUROGEN_CORS_ALLOWED_ORIGINS=https://neuro-gen-app.vercel.app
```

> **Sem wildcard em prod:** a ausência da variável impede a aplicação de subir (fail-fast). Sempre preencha com a URL exata da Vercel, incluindo `https://`.

> **Frontend via Docker (nginx proxy):** quando o frontend roda em container Docker e usa nginx como proxy reverso para o backend, as requisições partem de dentro do container. Use `host.docker.internal` (macOS/Windows Docker Desktop) ou o IP de gateway como destino do proxy (`192.168.65.254` no Docker Desktop padrão). `localhost` dentro do container aponta para o próprio container, não para o host.

> **Importante:** se o login retornar `401 INVALID_CREDENTIALS` ao usar o frontend pela primeira vez, o banco pode estar vazio. Registre um usuário primeiro via `POST /api/v1/auth/register` antes de tentar o login.

---

## Endpoints por módulo

| Módulo | Base URL | Autenticação | Referência |
|--------|----------|--------------|------------|
| Utilitários Dev | `/api/v1/dev` | Pública **apenas em perfil `dev`** — retorna 401/404 em prod | [api-identity.md](api-identity.md) |
| Autenticação | `/api/v1/auth` | Pública (exceto logout) | [api-identity.md](api-identity.md) |
| Perfil + 2FA | `/api/v1/users` | JWT Bearer | [api-identity.md](api-identity.md) |
| Vínculo Titular/Apoio | `/api/v1/links` | JWT Bearer | [api-link.md](api-link.md) |
| Agenda — Eventos | `/api/v1/events` | JWT Bearer | [api-agenda.md](api-agenda.md) |
| Agenda — Tarefas | `/api/v1/tasks` | JWT Bearer | [api-agenda.md](api-agenda.md) |
| Sessões de Foco | `/api/v1/focus` | JWT Bearer | [api-focus.md](api-focus.md) |
| Busca global | `/api/v1/search` | JWT Bearer | [api-agenda.md](api-agenda.md) |
| Regulação Emocional | `/api/v1/emotional` | JWT Bearer | [api-emotional.md](api-emotional.md) |
| Notificações | `/api/v1/notifications` | JWT Bearer | [api-notifications.md](api-notifications.md) |
| Cofre Zero-Knowledge | `/api/v1/vault` | JWT Bearer (somente TITULAR) | [api-vault.md](api-vault.md) |
| Auditoria | `ng_audit.*` (banco) | Consulta direta | [api-audit.md](api-audit.md) |

> **Rate limiting (RNF-SEC.6):** os grupos `/api/v1/auth/*` e `/api/v1/vault/*` são limitados a **5 requisições/min por IP**, com bloqueio progressivo (dobra a cada violação, até 15 min). Excedido o limite, a resposta é `429 Too Many Requests` com header `Retry-After` e a tentativa é auditada (`RATE_LIMIT_EXCEEDED`). Configurável via `neurogen.security.rate-limit.*`.

### Cobertura CRUD por módulo

| Módulo | Create | Read by ID | List | Update | Delete | Observação |
|--------|--------|-----------|------|--------|--------|-----------|
| identity | ✅ POST /auth/register | ✅ GET /users/me | — | ✅ PUT /users/me | — | 2FA: fluxo enable→setup(1x)→confirm |
| link | ✅ POST /links | ✅ GET /links/{id} | ✅ GET /links | ✅ PATCH /links/{id}/permissions | ✅ DELETE (revogação lógica) | |
| events | ✅ POST /events | ✅ GET /events/{id} | ✅ GET /events | ✅ PUT /events/{id} | ✅ DELETE /events/{id} | + lembretes: POST/DELETE /{id}/reminders |
| tasks | ✅ POST /tasks | ✅ GET /tasks/{id} | ✅ GET /tasks | ✅ PUT /tasks/{id} | ✅ DELETE (soft) | + subtarefas e lembretes |
| focus | ✅ POST /sessions | ✅ GET /sessions/{id} | ✅ GET /sessions | ✅ POST /*/pause/resume/complete | ✅ DELETE /sessions/{id} | máquina de estados |
| emotional (checkins) | ✅ POST /checkins | ✅ GET /checkins/{id} | ✅ GET /checkins | — (imutável) | ✅ DELETE /checkins/{id} | máx. 1/dia; AES-256-GCM |
| emotional (journal) | ✅ POST /journal | ✅ GET /journal/{id} | ✅ GET /journal | ✅ PUT /journal/{id} | ✅ DELETE /journal/{id} | cifrado em repouso |
| vault | ✅ POST /entries | ✅ GET /entries/{id} | ✅ GET /entries | ✅ PUT /entries/{id} | ✅ DELETE /entries/{id} | zero-knowledge; apenas TITULAR |
| notifications | ✅ PUT /channels (upsert) | — | ✅ GET / (central 30d) + GET /channels | ✅ POST /{id}/confirm | — | disparo por motor agendado; janela de silêncio |

> **Endpoints adicionais (RF Should):** `GET /api/v1/focus/metrics` (tempo de foco efetivo — RF-04.7), `GET /api/v1/emotional/checkins/export` (CSV — RF-05.8), `GET /api/v1/search` (busca global — RF-06.4), `POST /api/v1/tasks/{id}/archive` (arquivamento — RF-06.7).

---

## Fluxo de autenticação

```
POST /api/v1/auth/register      →  cria conta com e-mail, senha, CPF e data de nascimento
                                    (status: PENDING_VERIFICATION)
POST /api/v1/auth/verify-email  →  ativa conta (status: ACTIVE)
POST /api/v1/auth/login         →  retorna { accessToken, refreshToken, expiresIn }
```

> **Dev local:** obtenha o token de verificação via `GET /api/v1/dev/verification-token?email=<email>` — sem precisar verificar o console. **Em produção esse endpoint não existe** (`@Profile("dev")`) — o token aparece nos logs do Render (linha `[DEV] Verificação de e-mail`).

> Contas com status `PENDING_VERIFICATION` conseguem fazer login — a verificação de e-mail não é pré-requisito obrigatório para autenticação.

Se TOTP estiver habilitado (`totpEnabled: true`), o login retorna `403 TotpRequired`; reenvie com o campo `totpCode` preenchido:

```json
{ "email": "...", "password": "...", "totpCode": "123456" }
```

### Fluxo do 2FA (TOTP)

```
POST /api/v1/users/me/totp         →  gera segredo (hasPendingTotpSetup: true)
GET  /api/v1/users/me/totp/setup   →  retorna otpauthUri + secret — UMA ÚNICA VEZ
                                       (escaneie o QR com Google Authenticator / Authy)
POST /api/v1/users/me/totp/confirm →  valida primeiro código → ativa 2FA (totpEnabled: true)
DELETE /api/v1/users/me/totp       →  desativa 2FA (exige código atual)
```

```
POST /api/v1/auth/refresh    →  renova tokens (sem reautenticar)
POST /api/v1/auth/logout     →  revoga o refreshToken
```

O `accessToken` tem validade de **15 min**. Inclua-o em todas as chamadas protegidas:

```
Authorization: Bearer <accessToken>
```

---

## Chave JWT

### Em produção (Render)

As variáveis `JWT_PRIVATE_KEY` e `JWT_PUBLIC_KEY` são **obrigatórias** em prod. A ausência causa `IllegalStateException` na inicialização (fail-fast). Elas são preenchidas manualmente no painel do Render (`sync: false`).

Para gerar o par:

```powershell
# PowerShell (.NET) — Windows
$rsa = [System.Security.Cryptography.RSA]::Create(2048)
$priv = [Convert]::ToBase64String($rsa.ExportPkcs8PrivateKey())
$pub  = [Convert]::ToBase64String($rsa.ExportSubjectPublicKeyInfo())
"JWT_PRIVATE_KEY=$priv" | Out-File jwt-keys.txt -Encoding utf8
"JWT_PUBLIC_KEY=$pub"   | Add-Content jwt-keys.txt -Encoding utf8
$rsa.Dispose()
# jwt-keys.txt está no .gitignore — apague após configurar no Render
```

> **Nunca rotacione as chaves com sessões ativas** — tokens existentes tornam-se inválidos e todos os usuários precisarão fazer login novamente.

### Em desenvolvimento (local)

Sem `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`, o backend gera um par efêmero por sessão — tokens invalidados a cada restart. Para evitar isso, crie `src/main/resources/application-dev.yml` (arquivo no `.gitignore`):

```yaml
neurogen:
  security:
    jwt-private-key: "<base64-pkcs8>"
    jwt-public-key: "<base64-x509>"
```

---

## Auditoria

Toda operação crítica fica registrada automaticamente em dois lugares:

| Tabela | Alimentada por | O que registra |
|---|---|---|
| `ng_audit.ng_db_audit` | Triggers PostgreSQL (síncrono) | INSERT/UPDATE/DELETE nas tabelas críticas — colunas sensíveis são omitidas automaticamente |
| `ng_audit.ng_system_logs` | `AuditService` Java (`@Async`) | Eventos de domínio, login/logout, erros HTTP |

Ambas as tabelas são **imutáveis**: UPDATE e DELETE lançam exceção no banco (`SQLSTATE 55000`).

Para consultar via pgAdmin ou psql:

```sql
-- Últimas 50 operações de banco
SELECT occurred_at, operation, table_name, record_id, app_user_id
FROM ng_audit.ng_db_audit
ORDER BY occurred_at DESC
LIMIT 50;

-- Últimas falhas de segurança
SELECT logged_at, action, user_id, ip_address, metadata
FROM ng_audit.ng_system_logs
WHERE level = 'WARN' AND action IS NOT NULL
ORDER BY logged_at DESC
LIMIT 50;

-- Tentativas de acesso ao Vault por contas APOIO
SELECT occurred_at, record_id, app_user_id, operation
FROM ng_audit.ng_db_audit
WHERE table_name = 'ng_vault_auth_logs'
ORDER BY occurred_at DESC;
```
