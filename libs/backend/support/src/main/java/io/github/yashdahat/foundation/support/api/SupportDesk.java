package io.github.yashdahat.foundation.support.api;

import io.github.yashdahat.foundation.support.api.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;

import java.util.List;

/** What staff can do, across all customers. The caller must already have checked that the user is staff. */
public interface SupportDesk {
    /** Most recently active first. */
    List<SupportCaseDto> cases();

    SupportThreadDto thread(Long caseId);

    /** Adds a staff message and, if the request has one, sets a new status. */
    SupportThreadDto reply(Long caseId, AdminReplyRequest request);
}
