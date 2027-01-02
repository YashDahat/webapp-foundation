package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.api.SupportAuthor;
import io.github.yashdahat.foundation.support.api.SupportDesk;
import io.github.yashdahat.foundation.support.api.SupportPolicy;
import io.github.yashdahat.foundation.support.api.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.api.event.SupportRepliedEvent;
import io.github.yashdahat.foundation.support.model.SupportCase;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

class DefaultSupportDesk implements SupportDesk {

    private final SupportCaseStore store;
    private final SupportPolicy policy;
    private final ApplicationEventPublisher events;

    DefaultSupportDesk(SupportCaseStore store, SupportPolicy policy, ApplicationEventPublisher events) {
        this.store = store;
        this.policy = policy;
        this.events = events;
    }

    @Override
    public List<SupportCaseDto> cases() {
        return store.all();
    }

    @Override
    public SupportThreadDto thread(Long caseId) {
        return store.toThread(store.find(caseId));
    }

    @Override
    @Transactional
    public SupportThreadDto reply(Long caseId, AdminReplyRequest request) {
        SupportCase c = store.find(caseId);
        String message = SupportCaseStore.required(request == null ? null : request.getBody(), "Reply body is required.");
        store.addMessage(c, SupportAuthor.STAFF, message, request.getAttachments(),
                policy.statusAfterStaffReply(c.getStatus(), request.getStatus()));
        events.publishEvent(new SupportRepliedEvent(this, caseId, c.getUserId(), c.getSubject(), message, c.getStatus()));
        return store.toThread(c);
    }
}
