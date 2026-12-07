# Implantação em Nuvem — Neuro-Gen

Decisão registrada no **ADR-007** (`docs/defContexto/05-adrs.md`). Resumo: imagem Docker publicada no
**Render** (plano gratuito) com **PostgreSQL 16 gerenciado**, infraestrutura descrita em `render.yaml` e
deploy liberado **somente quando o CI passa**.

```mermaid
flowchart LR
    dev["git push / merge na main"] --> ci["GitHub Actions<br/>./mvnw verify<br/>unitários + API + integração"]
    ci -- "falhou" --> stop["deploy bloqueado"]
    ci -- "passou" --> render["Render<br/>autoDeployTrigger: checksPass"]
    render --> build["docker build<br/>Dockerfile multi-stage"]
    build --> app["Web Service<br/>Spring Boot · perfil prod"]
    app -- "DB_HOST/DB_NAME/...<br/>(fromDatabase)" --> db[("PostgreSQL 16<br/>ng_identity · ng_core<br/>ng_sensitive · ng_vault")]
    users["Clientes (Vercel/app)"] -- "HTTPS" --> app
```

## Arquivos envolvidos

| Arquivo | Papel |
|---------|-------|
| `Dockerfile` | Build multi-stage (Maven + JDK 21 → JRE 21 Alpine), usuário sem root, JVM ajustada para 512 MB |
| `render.yaml` | Blueprint: cria o PostgreSQL e o serviço web e injeta as credenciais do banco |
| `src/main/resources/application-prod.yml` | Perfil `prod`: tudo vem de variáveis de ambiente, porta `$PORT`, HTTPS atrás do proxy, fail-fast sem JWT keys |
| `.github/workflows/ci.yml` | Pipeline de testes que funciona como portão do deploy |
| `.env.example` | Modelo de variáveis de ambiente (nunca commite o `.env` real) |

## Variáveis de ambiente (perfil `prod`)

| Variável | Obrigatória | Origem no Render | Descrição |
|----------|-------------|------------------|-----------|
| `SPRING_PROFILES_ACTIVE` | sim | `render.yaml` | `prod` (também é o padrão da imagem) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | sim | `fromDatabase` | Conexão do datasource Core |
| `DB_POOL_SIZE` | não | `render.yaml` (default: 5) | Pool do datasource Core |
| `VAULT_DB_POOL_SIZE` | não | `render.yaml` (default: 2) | Pool do datasource Vault |
| `SENSITIVE_DATA_KEY` | sim | `generateValue` | Chave AES-256 (hex 64 chars) das colunas sensíveis. **NÃO TROQUE** depois de ter dados — o conteúdo cifrado se tornará ilegível |
| `JWT_PRIVATE_KEY` | **sim em prod** | painel Render (`sync: false`) | Chave privada RSA 2048, PKCS8, Base64 (ver seção abaixo) |
| `JWT_PUBLIC_KEY` | **sim em prod** | painel Render (`sync: false`) | Chave pública RSA, X.509, Base64 |
| `NEUROGEN_CORS_ALLOWED_ORIGINS` | **sim em prod** | painel Render (`sync: false`) | URL(s) do frontend na Vercel, separadas por vírgula |
| `VAULT_DB_URL`, `VAULT_DB_USERNAME`, `VAULT_DB_PASSWORD` | não | painel Render (`sync: false`) | Isolamento físico do Cofre em outra instância (ADR-005) |
| `PORT` | automática | plataforma | Porta HTTP |

## Passo a passo (primeira implantação, ~15 min)

### 1. Gerar as chaves JWT (uma vez, na sua máquina local)

```bash
# Gera par RSA 2048 bits
openssl genrsa 2048 | openssl pkcs8 -topk8 -nocrypt -out private.pem
openssl rsa -in private.pem -pubout -out public.pem

# Extrai Base64 sem cabeçalho PEM (valor para as variáveis)
JWT_PRIVATE_KEY=$(grep -v -- "-----" private.pem | tr -d '\n')
JWT_PUBLIC_KEY=$(grep -v -- "-----" public.pem | tr -d '\n')

echo "JWT_PRIVATE_KEY=$JWT_PRIVATE_KEY"
echo "JWT_PUBLIC_KEY=$JWT_PUBLIC_KEY"

# IMPORTANTE: apague os arquivos .pem após copiar os valores
rm private.pem public.pem
```

Guarde esses valores com segurança (password manager). Você precisará deles uma vez, ao configurar o Render.

### 2. Levar o código para a `main`

No GitHub, abra um Pull Request `chore/render-deploy → main` (ou `develop → main`) e faça merge **depois que o check "CI" ficar verde**. O Blueprint observa a branch `main`.

### 3. Criar o serviço no Render via Blueprint

1. Acesse [render.com](https://render.com) → **Sign in with GitHub** → autorize o repositório `Neuro-Gen`.
2. No painel: **New → Blueprint**, selecione o repositório. O Render lê o `render.yaml` e mostra o que será criado (`neurogen-db` e `neuro-gen-api`). Clique em **Apply**.

### 4. Preencher variáveis manuais (marcadas `sync: false` no render.yaml)

No painel do Render, acesse **neuro-gen-api → Environment** e adicione:

| Variável | Valor |
|----------|-------|
| `JWT_PRIVATE_KEY` | valor gerado no passo 1 |
| `JWT_PUBLIC_KEY` | valor gerado no passo 1 |
| `NEUROGEN_CORS_ALLOWED_ORIGINS` | URL do seu app na Vercel (ex.: `https://neuro-gen-app.vercel.app`) |

As demais variáveis com `sync: false` (`VAULT_DB_URL`, `VAULT_DB_USERNAME`, `VAULT_DB_PASSWORD`) são opcionais — configure apenas se quiser isolamento físico do Cofre em outro banco.

### 5. Aguardar o deploy inicial

O primeiro build leva 5–10 min (download das dependências Maven + compilação). Acompanhe em **neuro-gen-api → Logs**. O deploy termina quando aparecer `Started NeuroGenApplication`.

### 6. Verificar

```
https://neuro-gen-api.onrender.com/actuator/health
# Resposta esperada: {"status":"UP"}
```

> Se o nome `neuro-gen-api` já estiver em uso, o Render adiciona um sufixo aleatório. Ajuste a URL.

### 7. Configurar a Vercel

No projeto frontend na Vercel, adicione a variável de ambiente:

```
VITE_API_URL=https://neuro-gen-api.onrender.com
```

E garanta que `NEUROGEN_CORS_ALLOWED_ORIGINS` no Render aponta para a URL da Vercel.

---

## Roteiro de demonstração ao vivo (via cliente HTTP ou curl)

> O plano gratuito hiberna após 15 min sem acesso. **Acesse a URL ~5 minutos antes** de apresentar.

1. `POST /api/v1/auth/register` com `{"email":"demo@neurogen.dev","password":"senhaForte123","role":"TITULAR"}` → **201**.
2. O token de verificação de e-mail aparece nos **Logs** do serviço (linha `[DEV] Verificação de e-mail`), pois o envio real de e-mail é simulado.
3. `POST /api/v1/auth/login` com as mesmas credenciais → copie o `accessToken`.
4. Use o token no header `Authorization: Bearer <token>` para as demais rotas.
5. Teste de segurança do Cofre: registre usuário `APOIO`, faça login e chame `GET /api/v1/vault/entries` → **403**, com a tentativa auditada em `ng_vault_auth_logs`.

---

## Testar a imagem localmente (opcional)

```bash
docker compose up -d                                   # PostgreSQL local (compose.yaml)

# Gere uma chave de dados sensíveis temporária
SKEY=$(openssl rand -hex 32)

docker build -t neuro-gen .
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST=host.docker.internal \
  -e DB_PORT=5433 \
  -e DB_NAME=neurogen \
  -e DB_USERNAME=neurogen \
  -e DB_PASSWORD=secret \
  -e SENSITIVE_DATA_KEY="$SKEY" \
  -e JWT_PRIVATE_KEY="$(grep -v -- '-----' /tmp/private.pem | tr -d '\n')" \
  -e JWT_PUBLIC_KEY="$(grep -v -- '-----' /tmp/public.pem | tr -d '\n')" \
  -e NEUROGEN_CORS_ALLOWED_ORIGINS="http://localhost:3000" \
  neuro-gen

# Linux: acrescente --add-host=host.docker.internal:host-gateway
# Health check: curl http://localhost:8080/actuator/health
# Dev endpoints devem retornar 404: curl http://localhost:8080/api/v1/dev/verification-token
```

---

## Divergência JWT resolvida (ADR-007 atualizado)

A documentação anterior descrevia o par RSA como "gerado em memória — tokens invalidados no restart".
**Isso foi corrigido**: em perfil `prod`, as variáveis `JWT_PRIVATE_KEY` e `JWT_PUBLIC_KEY` são
**obrigatórias** — a aplicação recusa a inicialização com `IllegalStateException` se estiverem ausentes
(*fail-fast*). Em perfis `dev`/`test`, o comportamento efêmero é mantido para facilitar o desenvolvimento.
O `render.yaml` declara as duas variáveis com `sync: false` para preenchimento manual no painel.

---

## Limitações do plano Free e riscos residuais

| Limitação | Impacto | Mitigação |
|-----------|---------|-----------|
| Hibernação após 15 min sem tráfego | Cold start de ~30–60s | Avise o usuário; use keep-alive externo se necessário |
| PostgreSQL gratuito expira em **30 dias** | Banco deletado, dados perdidos | Faça upgrade antes de 30 dias OU use banco externo (Neon/Supabase) via `VAULT_DB_*` |
| 512 MB RAM | OOM em picos | Pools conservadores (5+2 conexões); Serial GC configurado |
| Filesystem efêmero | Logs não persistem | Use integração de log do Render (Papertrail/LogDNA) se precisar de histórico |
| SMTP bloqueado (portas 25/465/587) | E-mails não são enviados | `LoggingEmailSender` loga tokens; em prod real, use SendGrid via HTTPS API |
| Cofre no mesmo servidor PostgreSQL | Isolamento lógico apenas | Configure `VAULT_DB_*` para instância separada quando necessário |

## Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---------|----------------|-------------|
| Deploy não dispara após merge | CI falhou ou ainda está rodando (`checksPass`) | Veja a aba *Actions* no GitHub; corrija e faça novo push |
| Primeira requisição demora minutos | Serviço estava hibernando | Normal no plano gratuito; aguarde ou acesse antes |
| `401` com token que funcionava | `JWT_PRIVATE_KEY` ausente → chave efêmera → restart invalida tokens | Configure `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY` no painel do Render |
| App não sobe: `IllegalStateException: JWT_PRIVATE_KEY...` | Variáveis JWT ausentes em prod | Configure no painel do Render (ver passo 4) |
| App não sobe: `SENSITIVE_DATA_KEY` | Variável ausente | Confira *Environment* do serviço no Render |
| CORS bloqueado | `NEUROGEN_CORS_ALLOWED_ORIGINS` aponta para URL errada | Atualize no painel do Render com a URL exata da Vercel |
| Banco indisponível após ~30 dias | PostgreSQL gratuito expirou | Recrie o banco pelo Blueprint (dados perdidos) ou faça upgrade |
| `OutOfMemoryError` nos logs | 512 MB no limite | Reduza `DB_POOL_SIZE`/`VAULT_DB_POOL_SIZE` ou use o plano Starter |
