package io.github.yashdahat.foundation.support.web;

import io.github.yashdahat.foundation.support.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.SupportService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin helpdesk: list all support cases, read a thread, and reply (adds a STAFF message, may change
 * status, and emails the customer). ADMIN-gated by the module's own access rules.
 */
@RestController
@RequestMapping("/api/v1/admin/support")
public class AdminSupportController {

    private final SupportService supportService;

    public AdminSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public List<SupportCaseDto> all() {
        return supportService.all();
    }

    @GetMapping("/{id}")
    public SupportThreadDto thread(@PathVariable Long id) {
        return supportService.adminThread(id);
    }

    @PostMapping("/{id}/reply")
    public SupportThreadDto reply(@PathVariable Long id, @RequestBody AdminReplyRequest request) {
        return supportService.adminReply(id, request);
    }
}
