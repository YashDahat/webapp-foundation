package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.api.SupportStaffNotifier;
import io.github.yashdahat.foundation.support.api.event.SupportCustomerMessageEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static io.github.yashdahat.foundation.support.SupportEmail.safe;

class StaffEmailNotifier implements SupportStaffNotifier {

    private static final Logger log = LoggerFactory.getLogger(StaffEmailNotifier.class);

    private final EmailSender emailSender;
    private final UserDirectory users;
    private final String staffEmail;

    StaffEmailNotifier(EmailSender emailSender, UserDirectory users, String staffEmail) {
        this.emailSender = emailSender;
        this.users = users;
        this.staffEmail = staffEmail;
    }

    @Override
    public void customerWrote(SupportCustomerMessageEvent event) {
        if (staffEmail == null || staffEmail.isBlank()) {
            log.warn("No foundation.support.staff-email or admin.email configured — skipping support alert for case #{}", event.getCaseId());
            return;
        }
        UserContact customer = event.getUserId() == null ? null : users.findById(event.getUserId()).orElse(null);
        boolean named = customer != null && customer.displayName() != null && !customer.displayName().isBlank();
        boolean hasEmail = customer != null && customer.email() != null && !customer.email().isBlank();
        String from = (named ? safe(customer.displayName()) : "A customer")
                + (hasEmail ? " (" + safe(customer.email()) + ")" : "");
        String body = "<p><strong>Case:</strong> #" + event.getCaseId() + " — " + safe(event.getSubject())
                + "<br><strong>From:</strong> " + from + "</p>"
                + "<p><strong>Message:</strong><br>" + safe(event.getMessageBody()) + "</p>";
        emailSender.sendHtml(staffEmail,
                (event.isNewCase() ? "New support request" : "New reply") + " #" + event.getCaseId() + ": " + event.getSubject(),
                SupportEmail.page(event.isNewCase() ? "New support request" : "New customer reply", body,
                        "Reply from the admin helpdesk at /admin/support."));
    }
}
