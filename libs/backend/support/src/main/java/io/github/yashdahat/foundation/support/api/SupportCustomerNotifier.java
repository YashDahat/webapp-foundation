package io.github.yashdahat.foundation.support.api;

import io.github.yashdahat.foundation.core.ExtensionPoint;
import io.github.yashdahat.foundation.support.api.event.SupportRepliedEvent;

/** Tells the customer that staff replied. Called in the background, after the reply is saved. Default: email. */
@ExtensionPoint
public interface SupportCustomerNotifier {
    void staffReplied(SupportRepliedEvent event);
}
