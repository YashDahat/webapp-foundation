package io.github.yashdahat.foundation.support.web;

import io.github.yashdahat.foundation.support.api.dto.AdminReplyRequest;
import io.github.yashdahat.foundation.support.api.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.api.dto.SupportThreadDto;
import io.github.yashdahat.foundation.support.api.SupportDesk;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin helpdesk: list all support cases, read a thread, and reply (adds a STAFF message, may change
 * status, and emails the customer). ADMIN-gated by the module's own access rules.
 */
@RestController
@RequestMapping("/api/v1/admin/support")
public class AdminSupportController {

    private final SupportDesk desk;

    public AdminSupportController(SupportDesk desk) {
        this.desk = desk;
    }

    @GetMapping
    public List<SupportCaseDto> all() {
        return desk.cases();
    }

    @GetMapping("/{id}")
    public SupportThreadDto thread(@PathVariable Long id) {
        return desk.thread(id);
    }

    @PostMapping("/{id}/reply")
    public SupportThreadDto reply(@PathVariable Long id, @RequestBody AdminReplyRequest request) {
        return desk.reply(id, request);
    }
}
