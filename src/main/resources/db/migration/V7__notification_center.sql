-- EPIC-03 — Central de notificações in-app (RF-03.7) e origem de confirmação (RF-03.4).
-- As tabelas ng_notification_channels e ng_notification_logs já existem (V2). Aqui apenas
-- denormalizamos o título da notificação e a origem da confirmação para exibição no histórico,
-- e adicionamos índices de consulta do motor de disparo e da central in-app.

ALTER TABLE ng_core.ng_notification_logs
    ADD COLUMN IF NOT EXISTS title            VARCHAR(200),
    ADD COLUMN IF NOT EXISTS confirmed_origin VARCHAR(120);

-- Central in-app: notificações do usuário ordenadas por data (últimos 30 dias — RF-03.7).
CREATE INDEX IF NOT EXISTS idx_notification_logs_user_created
    ON ng_core.ng_notification_logs (user_id, created_at DESC);

-- Motor de disparo: varre lembretes agendados/reenviados cujo horário já chegou.
CREATE INDEX IF NOT EXISTS idx_reminders_dispatch
    ON ng_core.ng_reminders (status, next_fire_at)
    WHERE status IN ('SCHEDULED', 'SENT');

-- Canal único por (usuário, tipo): cada usuário tem no máximo um canal de cada tipo.
CREATE UNIQUE INDEX IF NOT EXISTS uq_notification_channel_user_type
    ON ng_core.ng_notification_channels (user_id, channel_type);
