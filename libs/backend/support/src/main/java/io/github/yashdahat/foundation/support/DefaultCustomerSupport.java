package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.support.api.CustomerSupport;
import io.github.yashdahat.foundation.support.api.SupportAuthor;
import io.github.yashdahat.foundation.support.api.SupportPolicy;
import io.github.yashdahat.foundation.support.api.SupportStatus;
import io.github.yashdahat.foundation.support.api.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.api.dto.PostMessageRequest;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.api.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.model.SupportCase;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

class DefaultCustomerSupport implements CustomerSupport {

    private final SupportCaseStore store;
    private final SupportPolicy policy;
    private final ApplicationEventPublisher events;

    DefaultCustomerSupport(SupportCaseStore store, SupportPolicy policy, ApplicationEventPublisher events) {
        this.store = store;
        this.policy = policy;
        this.events = events;
    }

    @Override
    @Transactional
    public SupportCaseDto open(Integer userId, CreateSupportCaseRequest request) {
        String subject = SupportCaseStore.required(request == null ? null : request.getSubject(), "Subject is required.");
        String message = SupportCaseStore.required(request == null ? null : request.getMessage(), "Message is required.");
        policy.checkNewCase(userId, request);
        SupportCase created = store.create(userId, subject);
        store.addMessage(created, SupportAuthor.CUSTOMER, message, request.getAttachments(), SupportStatus.OPEN);
        events.publishEvent(new SupportCustomerMessageEvent(this, created.getId(), userId, subject, message, true));
        return store.toDto(created);
    }

    @Override
    @Transactional
    public SupportCaseDto reply(Integer userId, Long caseId, PostMessageRequest request) {
        SupportCase c = store.owned(userId, caseId);
        String message = SupportCaseStore.required(request == null ? null : request.getBody(), "Message is required.");
        store.addMessage(c, SupportAuthor.CUSTOMER, message, request.getAttachments(),
                policy.statusAfterCustomerReply(c.getStatus()));
        events.publishEvent(new SupportCustomerMessageEvent(this, caseId, userId, c.getSubject(), message, false));
        return store.toDto(c);
    }

    @Override
    public List<SupportCaseDto> cases(Integer userId) {
        return store.ofUser(userId);
    }

    @Override
    public SupportThreadDto thread(Integer userId, Long caseId) {
        return store.toThread(store.owned(userId, caseId));
    }
}
