package io.github.yashdahat.foundation.support.api.event;

import io.github.yashdahat.foundation.support.api.SupportStatus;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Staff replied to a case. Published before the change is committed: listen with
 * {@code @TransactionalEventListener}.
 */
@Getter
public class SupportRepliedEvent extends ApplicationEvent {

    private final Long caseId;
    private final Integer userId;
    private final String subject;
    private final String replyBody;
    private final SupportStatus status;

    public SupportRepliedEvent(Object source, Long caseId, Integer userId, String subject,
                               String replyBody, SupportStatus status) {
        super(source);
        this.caseId = caseId;
        this.userId = userId;
        this.subject = subject;
        this.replyBody = replyBody;
        this.status = status;
    }
}
