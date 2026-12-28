package com.webappfoundation.config;

import com.webappfoundation.dto.MediaAssetDto;
import com.webappfoundation.model.User;
import com.webappfoundation.repository.UserRepository;
import com.webappfoundation.service.EmailService;
import com.webappfoundation.service.MediaAssetService;
import io.github.yashdahat.foundation.core.CurrentUserProvider;
import io.github.yashdahat.foundation.core.EmailSender;
import io.github.yashdahat.foundation.core.ImageUploader;
import io.github.yashdahat.foundation.core.UploadedImage;
import io.github.yashdahat.foundation.core.UserContact;
import io.github.yashdahat.foundation.core.UserDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Connects library modules to this site's users, email and media library. Modules only know the small
 * interfaces in {@code foundation-core-api}, never this project's classes.
 */
@Configuration
public class FoundationModuleAdapters {

    @Bean
    CurrentUserProvider currentUserProvider() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            return auth != null && auth.getPrincipal() instanceof User user ? user.getId() : null;
        };
    }

    @Bean
    UserDirectory userDirectory(UserRepository users) {
        return userId -> users.findById(userId)
                .map(u -> new UserContact(u.getId(), displayName(u), u.getEmail()));
    }

    @Bean
    EmailSender emailSender(EmailService emailService) {
        return emailService::sendHtml;
    }

    @Bean
    ImageUploader imageUploader(MediaAssetService media) {
        return (file, label) -> {
            MediaAssetDto asset = media.upload(file, label, false, null, null, null, null);
            return new UploadedImage(asset.getId(), asset.getUrl(), asset.getFilename(),
                    asset.getContentType(), asset.getSizeBytes());
        };
    }

    private static String displayName(User user) {
        String first = user.getFirstName() == null ? "" : user.getFirstName();
        String last = user.getLastName() == null ? "" : user.getLastName();
        return (first + " " + last).trim();
    }
}
