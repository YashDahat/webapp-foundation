package io.github.yashdahat.foundation.support.web;

import io.github.yashdahat.foundation.support.dto.CreateSupportCaseRequest;
import io.github.yashdahat.foundation.support.dto.PostMessageRequest;
import io.github.yashdahat.foundation.support.dto.SupportCaseDto;
import io.github.yashdahat.foundation.support.dto.SupportThreadDto;
import io.github.yashdahat.foundation.core.CurrentUser;
import io.github.yashdahat.foundation.core.ImageUploader;
import io.github.yashdahat.foundation.core.UploadedImage;
import io.github.yashdahat.foundation.support.SupportService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Customer-facing support: open a case, list your own cases, read a thread, and reply. Requires a
 * logged-in user ({@code /api/v1/support} is permitAll at the filter level, so the current user is
 * enforced here via {@code @CurrentUser}).
 */
@RestController
@RequestMapping("/api/v1/support")
public class SupportController {

    private final SupportService supportService;
    private final ObjectProvider<ImageUploader> imageUploader;

    public SupportController(SupportService supportService, ObjectProvider<ImageUploader> imageUploader) {
        this.supportService = supportService;
        this.imageUploader = imageUploader;
    }

    @PostMapping
    public ResponseEntity<SupportCaseDto> open(@CurrentUser Integer userId,
                                               @RequestBody CreateSupportCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supportService.open(requireUser(userId), request));
    }

    /**
     * Upload an image attachment for a support message. Unlike /api/v1/admin/media this is open to any
     * logged-in user (customers included) so they can attach images to a ticket; it stores into the same
     * media library and returns the asset (use its {@code url} in the message's {@code attachments}).
     */
    @PostMapping(value = "/attachments", consumes = "multipart/form-data")
    public ResponseEntity<UploadedImage> uploadAttachment(@CurrentUser Integer userId,
                                                          @RequestParam("file") MultipartFile file) {
        requireUser(userId);
        ImageUploader uploader = imageUploader.getIfAvailable();
        if (uploader == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This site does not accept attachments.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(uploader.upload(file, "support attachment"));
    }

    @GetMapping
    public List<SupportCaseDto> myCases(@CurrentUser Integer userId) {
        return supportService.myCases(requireUser(userId));
    }

    @GetMapping("/{id}")
    public SupportThreadDto thread(@CurrentUser Integer userId, @PathVariable Long id) {
        return supportService.thread(requireUser(userId), id);
    }

    @PostMapping("/{id}/messages")
    public SupportCaseDto reply(@CurrentUser Integer userId, @PathVariable Long id,
                                @RequestBody PostMessageRequest request) {
        return supportService.reply(requireUser(userId), id, request);
    }

    private Integer requireUser(Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to use support.");
        }
        return userId;
    }
}
