package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.event.SupportRepliedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Passes saved messages on to {@link SupportNotifications}, off the request thread and only after commit. */
public class SupportNotificationDispatcher {

    private final SupportNotifications notifications;

    public SupportNotificationDispatcher(SupportNotifications notifications) {
        this.notifications = notifications;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCustomerMessage(SupportCustomerMessageEvent event) {
        notifications.onSupportCustomerMessage(event);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onReplied(SupportRepliedEvent event) {
        notifications.onSupportReplied(event);
    }
}
