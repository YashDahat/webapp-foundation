package io.github.yashdahat.foundation.support.api;

import io.github.yashdahat.foundation.core.ExtensionPoint;
import io.github.yashdahat.foundation.support.api.event.SupportCustomerMessageEvent;

/** Tells staff that a customer wrote. Called in the background, after the message is saved. Default: email. */
@ExtensionPoint
public interface SupportStaffNotifier {
    void customerWrote(SupportCustomerMessageEvent event);
}
