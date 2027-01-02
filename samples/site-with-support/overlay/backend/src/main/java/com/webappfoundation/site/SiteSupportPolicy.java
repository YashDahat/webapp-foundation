package com.webappfoundation.site;

import io.github.yashdahat.foundation.support.api.SupportPolicy;
import io.github.yashdahat.foundation.support.api.dto.CreateSupportCaseRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** This site asks customers for a little detail. Every other support rule stays the library's. */
@Component
public class SiteSupportPolicy implements SupportPolicy {
    @Override
    public void checkNewCase(Integer userId, CreateSupportCaseRequest request) {
        if (request.getMessage().trim().length() < 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please describe the problem in a few more words.");
        }
    }
}
