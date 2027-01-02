package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.api.SupportCustomerNotifier;
import io.github.yashdahat.foundation.support.api.SupportStaffNotifier;
import io.github.yashdahat.foundation.support.api.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.api.event.SupportRepliedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Passes saved messages on to the notifiers, off the request thread and only after commit. */
public class SupportNotificationDispatcher {

    private final SupportStaffNotifier staff;
    private final SupportCustomerNotifier customers;

    public SupportNotificationDispatcher(SupportStaffNotifier staff, SupportCustomerNotifier customers) {
        this.staff = staff;
        this.customers = customers;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCustomerMessage(SupportCustomerMessageEvent event) {
        staff.customerWrote(event);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onReplied(SupportRepliedEvent event) {
        customers.staffReplied(event);
    }
}
