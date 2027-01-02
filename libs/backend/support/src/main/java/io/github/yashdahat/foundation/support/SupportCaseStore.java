package io.github.yashdahat.foundation.support;

import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import io.github.yashdahat.foundation.support.api.SupportAuthor;
import io.github.yashdahat.foundation.support.api.SupportStatus;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportMessageDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.model.SupportCase;
import io.github.yashdahat.foundation.support.model.SupportMessage;
import io.github.yashdahat.foundation.support.repository.SupportCaseRepository;
import io.github.yashdahat.foundation.support.repository.SupportMessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes cases and messages. Holds no business rules: who may do what is decided by its callers. */
class SupportCaseStore {

    private final SupportCaseRepository cases;
    private final SupportMessageRepository messages;
    private final UserDirectory users;

    SupportCaseStore(SupportCaseRepository cases, SupportMessageRepository messages, UserDirectory users) {
        this.cases = cases;
        this.messages = messages;
        this.users = users;
    }

    static String required(String text, String messageWhenMissing) {
        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, messageWhenMissing);
        }
        return text.trim();
    }

    SupportCase create(Integer userId, String subject) {
        Instant now = Instant.now();
        return cases.save(SupportCase.builder().userId(userId).subject(subject).status(SupportStatus.OPEN)
                .createdAt(now).updatedAt(now).build());
    }

    /** Saves the message and moves the case to {@code newStatus}. */
    void addMessage(SupportCase c, SupportAuthor author, String body, List<String> attachments, SupportStatus newStatus) {
        Instant now = Instant.now();
        messages.save(SupportMessage.builder().caseId(c.getId()).author(author).body(body)
                .attachments(checkedAttachments(attachments)).createdAt(now).build());
        c.setStatus(newStatus);
        c.setUpdatedAt(now);
        cases.save(c);
    }

    List<SupportCaseDto> ofUser(Integer userId) {
        return cases.findByUserIdOrderByUpdatedAtDesc(userId).stream().map(this::toDto).toList();
    }

    List<SupportCaseDto> all() {
        return cases.findAllByOrderByUpdatedAtDesc().stream().map(this::toDto).toList();
    }

    SupportCase find(Long caseId) {
        return cases.findById(caseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support case not found: " + caseId));
    }

    /** Another user's case looks exactly like one that does not exist. */
    SupportCase owned(Integer userId, Long caseId) {
        SupportCase c = find(caseId);
        if (userId == null || !userId.equals(c.getUserId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Support case not found: " + caseId);
        }
        return c;
    }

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

    SupportCaseDto toDto(SupportCase c) {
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

    SupportThreadDto toThread(SupportCase c) {
        List<SupportMessageDto> thread = messages.findByCaseIdOrderByCreatedAtAsc(c.getId())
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
                .supportCase(toDto(c))
                .messages(thread)
                .build();
    }
}
