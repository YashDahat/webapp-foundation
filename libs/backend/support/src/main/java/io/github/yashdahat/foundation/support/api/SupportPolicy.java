package io.github.yashdahat.foundation.support.api;

import io.github.yashdahat.foundation.core.ExtensionPoint;
import io.github.yashdahat.foundation.support.api.dto.CreateSupportCaseRequest;

/** The business rules of support. A site changes one by providing its own bean and overriding that method. */
@ExtensionPoint
public interface SupportPolicy {

    /** Reject a new case by throwing a {@code ResponseStatusException}. Subject and message are already present. */
    default void checkNewCase(Integer userId, CreateSupportCaseRequest request) {
    }

    /** A customer reply reopens a resolved or closed case. */
    default SupportStatus statusAfterCustomerReply(SupportStatus current) {
        return current == SupportStatus.RESOLVED || current == SupportStatus.CLOSED ? SupportStatus.OPEN : current;
    }

    /** Staff may set a status with the reply ({@code requested} may be null); otherwise a first reply starts work. */
    default SupportStatus statusAfterStaffReply(SupportStatus current, SupportStatus requested) {
        if (requested != null) {
            return requested;
        }
        return current == SupportStatus.OPEN ? SupportStatus.IN_PROGRESS : current;
    }
}
