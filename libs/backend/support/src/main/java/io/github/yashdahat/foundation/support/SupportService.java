package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.dto.PostMessageRequest;
import io.github.yashdahat.foundation.support.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.dto.SupportMessageDto;
import io.github.yashdahat.foundation.support.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.event.SupportCustomerMessageEvent;
import io.github.yashdahat.foundation.support.event.SupportRepliedEvent;
import io.github.yashdahat.foundation.support.model.SupportAuthor;
import io.github.yashdahat.foundation.support.model.SupportCase;
import io.github.yashdahat.foundation.support.model.SupportMessage;
import io.github.yashdahat.foundation.support.model.SupportStatus;
import io.github.yashdahat.foundation.support.repository.SupportCaseRepository;
import io.github.yashdahat.foundation.support.repository.SupportMessageRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Threaded customer support. A customer opens a case (subject + first message), both sides exchange
 * messages, and each STAFF reply publishes a {@link SupportRepliedEvent} so the customer is emailed.
 * What happens to a case's status is decided by {@link SupportPolicy}, which a site can replace.
 * User-owned reads/writes are scoped and ownership-checked by {@code Integer userId} (= User.id).
 */
public class SupportService {

    private final SupportCaseRepository caseRepository;
    private final SupportMessageRepository messageRepository;
    private final UserDirectory users;
    private final SupportPolicy policy;
    private final ApplicationEventPublisher events;

    public SupportService(SupportCaseRepository caseRepository, SupportMessageRepository messageRepository,
                          UserDirectory users, SupportPolicy policy, ApplicationEventPublisher events) {
        this.caseRepository = caseRepository;
        this.messageRepository = messageRepository;
        this.users = users;
        this.policy = policy;
        this.events = events;
    }

    // ── Customer ──────────────────────────────────────────────────────────────

    /** Customer opens a new case with a subject and the first CUSTOMER message. */
    @Transactional
    public SupportCaseDto open(Integer userId, CreateSupportCaseRequest req) {
        String subject = req == null ? null : req.getSubject();
        String message = req == null ? null : req.getMessage();
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject is required.");
        }
        if (message == null || message.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is required.");
        }
        policy.checkNewCase(userId, req);
        Instant now = Instant.now();
        SupportCase saved = caseRepository.save(SupportCase.builder()
                .userId(userId)
                .subject(subject.trim())
                .status(SupportStatus.OPEN)
                .createdAt(now)
                .updatedAt(now)
                .build());
        addMessage(saved.getId(), SupportAuthor.CUSTOMER, message.trim(), now, req.getAttachments());
        // Alert the admin (emailed after commit by SupportNotifications).
        events.publishEvent(new SupportCustomerMessageEvent(this, saved.getId(), userId,
                saved.getSubject(), message.trim(), true));
        return toCaseDto(saved);
    }

    /** Customer adds a message to their own case. */
    @Transactional
    public SupportCaseDto reply(Integer userId, Long caseId, PostMessageRequest req) {
        SupportCase c = ownedCase(userId, caseId);
        String body = req == null ? null : req.getBody();
        if (body == null || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is required.");
        }
        Instant now = Instant.now();
        addMessage(c.getId(), SupportAuthor.CUSTOMER, body.trim(), now, req.getAttachments());
        c.setUpdatedAt(now);
        c.setStatus(policy.statusAfterCustomerReply(c.getStatus()));
        SupportCase saved = caseRepository.save(c);
        // Alert the admin of the new customer reply (emailed after commit by SupportNotifications).
        events.publishEvent(new SupportCustomerMessageEvent(this, saved.getId(), userId,
                saved.getSubject(), body.trim(), false));
        return toCaseDto(saved);
    }

    /** The current customer's cases, most-recently-active first. */
    public List<SupportCaseDto> myCases(Integer userId) {
        return caseRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream().map(this::toCaseDto).toList();
    }

    /** The current customer's own case thread (ownership-checked). */
    public SupportThreadDto thread(Integer userId, Long caseId) {
        return toThreadDto(ownedCase(userId, caseId));
    }

    // ── Admin helpdesk ──────────────────────────────────────────────────────────

    /** All cases, most-recently-active first. */
    public List<SupportCaseDto> all() {
        return caseRepository.findAllByOrderByUpdatedAtDesc().stream().map(this::toCaseDto).toList();
    }

    /** Any case's thread. */
    public SupportThreadDto adminThread(Long caseId) {
        return toThreadDto(findCase(caseId));
    }

    /** Admin adds a STAFF reply (optionally changing status) and notifies the customer by email. */
    @Transactional
    public SupportThreadDto adminReply(Long caseId, AdminReplyRequest req) {
        SupportCase c = findCase(caseId);
        String body = req == null ? null : req.getBody();
        if (body == null || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply body is required.");
        }
        Instant now = Instant.now();
        addMessage(c.getId(), SupportAuthor.STAFF, body.trim(), now, req.getAttachments());
        c.setStatus(policy.statusAfterStaffReply(c.getStatus(), req.getStatus()));
        c.setUpdatedAt(now);
        SupportCase saved = caseRepository.save(c);
        // Emailed after commit by SupportNotifications.
        events.publishEvent(new SupportRepliedEvent(this, saved.getId(), saved.getUserId(),
                saved.getSubject(), body.trim(), saved.getStatus()));
        return toThreadDto(saved);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    /** Attachments are shown as links and images, so accept only site-relative or https addresses. */
    private static List<String> checkedAttachments(List<String> urls) {
        if (urls == null) {
            return new ArrayList<>();
        }
        for (String url : urls) {
            boolean relative = url != null && url.startsWith("/") && !url.startsWith("//");
            if (!relative && (url == null || !url.startsWith("https://"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid attachment address.");
            }
        }
        return new ArrayList<>(urls);
    }

    private void addMessage(Long caseId, SupportAuthor author, String body, Instant when, List<String> attachments) {
        messageRepository.save(SupportMessage.builder()
                .caseId(caseId)
                .author(author)
                .body(body)
                .attachments(checkedAttachments(attachments))
                .createdAt(when)
                .build());
    }

    private SupportCase findCase(Long caseId) {
        return caseRepository.findById(caseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support case not found: " + caseId));
    }

    private SupportCase ownedCase(Integer userId, Long caseId) {
        SupportCase c = findCase(caseId);
        if (userId == null || !userId.equals(c.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Support case not found: " + caseId);
        }
        return c;
    }

    private SupportCaseDto toCaseDto(SupportCase c) {
        UserContact customer = c.getUserId() == null ? null : users.findById(c.getUserId()).orElse(null);
        return SupportCaseDto.builder()
                .id(c.getId())
                .userId(c.getUserId())
                .customerName(customer == null ? null : customer.displayName())
                .customerEmail(customer == null ? null : customer.email())
                .subject(c.getSubject())
                .status(c.getStatus())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private SupportThreadDto toThreadDto(SupportCase c) {
        List<SupportMessageDto> messages = messageRepository.findByCaseIdOrderByCreatedAtAsc(c.getId())
                .stream()
                .map(m -> SupportMessageDto.builder()
                        .id(m.getId())
                        .caseId(m.getCaseId())
                        .author(m.getAuthor())
                        .body(m.getBody())
                        .attachments(m.getAttachments() == null ? new ArrayList<>() : new ArrayList<>(m.getAttachments()))
                        .createdAt(m.getCreatedAt())
                        .build())
                .toList();
        return SupportThreadDto.builder()
                .supportCase(toCaseDto(c))
                .messages(messages)
                .build();
    }
}
