package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.api.SupportCustomerNotifier;
import io.github.yashdahat.foundation.support.api.event.SupportRepliedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.github.yashdahat.foundation.support.SupportEmail.safe;

class CustomerEmailNotifier implements SupportCustomerNotifier {

    private static final Logger log = LoggerFactory.getLogger(CustomerEmailNotifier.class);

    private final EmailSender emailSender;
    private final UserDirectory users;

    CustomerEmailNotifier(EmailSender emailSender, UserDirectory users) {
        this.emailSender = emailSender;
        this.users = users;
    }

    @Override
    public void staffReplied(SupportRepliedEvent event) {
        if (event.getUserId() == null) {
            return;
        }
        String to = users.findById(event.getUserId()).map(UserContact::email).orElse(null);
        if (to == null || to.isBlank()) {
            log.warn("Support case #{} has no customer email — skipping reply notification", event.getCaseId());
            return;
        }
        String body = "<p>Your request <strong>#" + event.getCaseId() + " — " + safe(event.getSubject())
                + "</strong> is now <strong>" + event.getStatus() + "</strong>.</p>"
                + "<p><strong>Our reply:</strong><br>" + safe(event.getReplyBody()) + "</p>";
        emailSender.sendHtml(to, "Update on your support request: " + event.getSubject(),
                SupportEmail.page("Support request update", body,
                        "You're receiving this because you opened a support request with us."));
    }
}
