package io.github.yashdahat.foundation.support.api.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * A customer opened a case ({@code newCase=true}) or wrote in an existing one. Published before the
 * change is committed: listen with {@code @TransactionalEventListener}.
 */
@Getter
public class SupportCustomerMessageEvent extends ApplicationEvent {

    private final Long caseId;
    private final Integer userId;
    private final String subject;
    private final String messageBody;
    private final boolean newCase;

    public SupportCustomerMessageEvent(Object source, Long caseId, Integer userId, String subject,
                                       String messageBody, boolean newCase) {
        super(source);
        this.caseId = caseId;
        this.userId = userId;
        this.subject = subject;
        this.messageBody = messageBody;
        this.newCase = newCase;
    }
}
