package io.github.yashdahat.foundation.core;

/** Supplied by the site. Must not throw when mail is down; returns whether the email was handed over. */
@ExtensionPoint
public interface EmailSender {
    boolean sendHtml(String to, String subject, String html);
}
