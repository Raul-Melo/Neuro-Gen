# API — Notifications (Central e Canais) — EPIC-03

| Ambiente | Base URL |
|----------|----------|
| Dev local | `http://localhost:8080/api/v1/notifications` |
| Produção | `https://neuro-gen-api-9m0v.onrender.com/api/v1/notifications` |

Todos os endpoints exigem `Authorization: Bearer <accessToken>`.

---

## Sumário de endpoints

| Método | Path | Descrição |
|--------|------|-----------|
| GET | `/notifications` | Central in-app — notificações dos últimos 30 dias (RF-03.7) |
| POST | `/notifications/{id}/confirm` | Confirma leitura com origem (RF-03.4) |
| GET | `/notifications/channels` | Lista os canais do usuário |
| PUT | `/notifications/channels` | Cria/atualiza canal + janela de silêncio (RF-03.8) |

---

## Arquitetura do módulo

O **disparo** dos lembretes não é feito por endpoint — é executado por um **motor agendado**
(`ReminderDispatchService`, `@Scheduled`), que a cada ciclo (padrão 60s, configurável em
`neurogen.notifications.dispatch-interval-ms`):

1. Busca lembretes vencidos da agenda (`nextFireAt <= now`, status `SCHEDULED`/`SENT`).
2. Resolve o canal ativo do dono do evento/tarefa (ou cai para `IN_APP`).
3. Respeita a **janela de silêncio** para itens não críticos (RF-03.8): se silenciado, registra a
   notificação como `SUPPRESSED` e não entrega pelo transporte.
4. Registra cada notificação na central in-app (`ng_core.ng_notification_logs`).
5. Avança o lembrete: nudge persistente reagenda o próximo disparo (RF-03.2); lembrete simples sai
   da fila; limite de repetições atingido vira `UNCONFIRMED_LIMIT_REACHED`.

Em desenvolvimento o transporte real (push FCM/APNs, e-mail) é substituído por
`LoggingNotificationSender`, que apenas registra a entrega no log (sem conteúdo sensível, RNF-OBS.1).

---

## Regras de negócio

- Um canal por **tipo** (`IN_APP`, `PUSH`, `EMAIL`, `SMS`) por usuário (índice único).
- A janela de silêncio aceita intervalos que cruzam a meia-noite (ex.: `22:00`–`07:00`).
- Itens **críticos** (ex.: lembrete de medicação) ignoram a janela de silêncio.
- A central in-app retorna apenas os últimos **30 dias**, mais recentes primeiro.
- Confirmar a leitura encerra o ciclo de nudge do lembrete associado.

---

## Esquema NotificationResult

```json
{
  "id": "notification-uuid",
  "reminderId": "reminder-uuid-ou-null",
  "channelType": "IN_APP",
  "title": "Tomar remédio",
  "status": "SENT",
  "sentAt": "2026-12-01T03:00:00Z",
  "confirmedAt": null,
  "confirmedOrigin": null
}
```

| Campo | Descrição |
|-------|-----------|
| `status` | `SENT` · `DELIVERED` · `CONFIRMED` · `SUPPRESSED` · `FAILED` |
| `confirmedOrigin` | Dispositivo que confirmou a leitura (RF-03.4) |

---

## GET /notifications

Retorna a central in-app (últimos 30 dias).

```bash
curl http://localhost:8080/api/v1/notifications \
  -H "Authorization: Bearer $TOKEN"
```

---

## POST /notifications/{id}/confirm

Confirma a leitura de uma notificação. Corpo opcional com a origem.

```bash
curl -X POST http://localhost:8080/api/v1/notifications/$ID/confirm \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"origin":"android-pixel-7"}'
```

Respostas: `200` confirmada · `403` não pertence ao usuário · `404` inexistente.

---

## GET /notifications/channels

Lista os canais configurados do usuário.

---

## PUT /notifications/channels

Cria ou atualiza o canal do tipo informado, incluindo a janela de silêncio.

```bash
curl -X PUT http://localhost:8080/api/v1/notifications/channels \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "channelType": "PUSH",
    "endpoint": "fcm-token-abc123",
    "silenceStart": "22:00",
    "silenceEnd": "07:00"
  }'
```

| Campo | Obrigatório | Observação |
|-------|-------------|------------|
| `channelType` | sim | `IN_APP` · `PUSH` · `EMAIL` · `SMS` |
| `endpoint` | sim | token/endereço de entrega |
| `silenceStart` / `silenceEnd` | não | `HH:mm`; ambos ou nenhum |

Respostas: `200` criado/atualizado · `400` dados inválidos (ex.: só um limite da janela).
