package io.github.yashdahat.foundation.support.api;

import io.github.yashdahat.foundation.support.api.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.api.dto.PostMessageRequest;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;

import java.util.List;

/** What a customer can do. Every call is limited to the given user's own cases; others are "not found". */
public interface CustomerSupport {
    SupportCaseDto open(Integer userId, CreateSupportCaseRequest request);

    SupportCaseDto reply(Integer userId, Long caseId, PostMessageRequest request);

    /** Most recently active first. */
    List<SupportCaseDto> cases(Integer userId);

    SupportThreadDto thread(Integer userId, Long caseId);
}
