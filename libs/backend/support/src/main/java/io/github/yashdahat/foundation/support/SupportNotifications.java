package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.event.SupportRepliedEvent;

/** Tells people about new support messages. A site can provide its own bean, e.g. to use WhatsApp. Called in the background, after the message is saved. */
public interface SupportNotifications {
    void onSupportCustomerMessage(SupportCustomerMessageEvent event);

    void onSupportReplied(SupportRepliedEvent event);
}
