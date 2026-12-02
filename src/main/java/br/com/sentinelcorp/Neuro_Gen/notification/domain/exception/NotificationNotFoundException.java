package br.com.sentinelcorp.Neuro_Gen.notification.domain.exception;

import br.com.sentinelcorp.Neuro_Gen.shared.domain.exception.NotFoundException;

/** HTTP 404 — notificação inexistente ou de outro usuário. */
public class NotificationNotFoundException extends NotFoundException {

    public NotificationNotFoundException(String id) {
        super("Notificação", id);
    }
}
