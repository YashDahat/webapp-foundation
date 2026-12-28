package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.event.SupportRepliedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.util.HtmlUtils;

/**
 * Default {@link SupportNotifications}: emails staff about customer messages and customers about staff
 * replies. All text people typed is escaped before it goes into the HTML.
 */
public class SupportEmailNotifications implements SupportNotifications {

    private static final Logger log = LoggerFactory.getLogger(SupportEmailNotifications.class);

    private final EmailSender emailSender;
    private final UserDirectory users;
    private final String staffEmail;

    public SupportEmailNotifications(EmailSender emailSender, UserDirectory users, String staffEmail) {
        this.emailSender = emailSender;
        this.users = users;
        this.staffEmail = staffEmail;
    }

    // ── Support reply → the customer who owns the case ───────────────────────────
    @Override
    public void onSupportReplied(SupportRepliedEvent event) {
        if (event.getUserId() == null) {
            return;
        }
        String to = users.findById(event.getUserId()).map(UserContact::email).orElse(null);
        if (to == null || to.isBlank()) {
            log.warn("Support case #{} has no customer email — skipping reply notification", event.getCaseId());
            return;
        }
        emailSender.sendHtml(to,
                "Update on your support request: " + event.getSubject(),
                supportReplyHtml(event));
    }

    // ── Customer message (new case or reply) → the admin ─────────────────────────
    @Override
    public void onSupportCustomerMessage(SupportCustomerMessageEvent event) {
        if (staffEmail == null || staffEmail.isBlank()) {
            log.warn("No foundation.support.staff-email or admin.email configured — skipping support alert for case #{}", event.getCaseId());
            return;
        }
        UserContact customer = event.getUserId() == null ? null
                : users.findById(event.getUserId()).orElse(null);
        String name = customer == null || customer.displayName() == null || customer.displayName().isBlank()
                ? "A customer" : customer.displayName();
        String customerEmail = customer == null ? null : customer.email();
        String subject = (event.isNewCase() ? "New support request" : "New reply")
                + " #" + event.getCaseId() + ": " + event.getSubject();
        emailSender.sendHtml(staffEmail, subject, customerMessageHtml(event, name, customerEmail));
    }

    private String customerMessageHtml(SupportCustomerMessageEvent e, String name, String customerEmail) {
        String from = safe(name) + (customerEmail == null || customerEmail.isBlank() ? "" : " (" + safe(customerEmail) + ")");
        return "<div style='font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#212121'>"
                + "<h2 style='color:#1A3A6D'>" + (e.isNewCase() ? "New support request" : "New customer reply") + "</h2>"
                + "<p><strong>Case:</strong> #" + e.getCaseId() + " — " + safe(e.getSubject()) + "<br>"
                + "<strong>From:</strong> " + from + "</p>"
                + "<p><strong>Message:</strong><br>" + safe(e.getMessageBody()) + "</p>"
                + "<hr style='border:none;border-top:1px solid #eee'>"
                + "<p style='color:#888;font-size:12px'>Reply from the admin helpdesk at /admin/support.</p>"
                + "</div>";
    }

    private String supportReplyHtml(SupportRepliedEvent e) {
        String reply = (e.getReplyBody() == null || e.getReplyBody().isBlank())
                ? "" : "<p><strong>Our reply:</strong><br>" + safe(e.getReplyBody()) + "</p>";
        return "<div style='font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#212121'>"
                + "<h2 style='color:#1A3A6D'>Support request update</h2>"
                + "<p>Your request <strong>#" + e.getCaseId() + " — " + safe(e.getSubject()) + "</strong> is now <strong>"
                + e.getStatus() + "</strong>.</p>"
                + reply
                + "<hr style='border:none;border-top:1px solid #eee'>"
                + "<p style='color:#888;font-size:12px'>You're receiving this because you opened a support request with us.</p>"
                + "</div>";
    }

    private static String safe(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}
